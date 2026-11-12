package com.kamipath.wish;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.SyncWishesS2C;
import com.dragonminez.common.util.gson.GsonUtils;
import com.dragonminez.common.util.gson.WishTypeAdapterFactory;
import com.dragonminez.common.wish.DragonWishRegistry;
import com.dragonminez.common.wish.Wish;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.kamipath.KamiPath;
import com.kamipath.config.KamiConfig;
import com.kamipath.hook.MixinHealth;
import com.kamipath.seat.KamiSeatService;
import com.kamipath.seat.KamiWorldFlags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Appends the Kami wishes to the END of Shenron's wish list after DMZ has loaded its own, and records
 * where they start. Appending (never inserting) keeps every DMZ wish index stable.
 */
public final class KamiWishLoader {
	private static volatile boolean appendedSinceServerStart;
	private static volatile Set<String> appliedUnlocks = Set.of();
	private static volatile boolean worldFileNoted;
	private static final String SENZU = "dragonminez:senzu_bean";
	/** The unlock that makes Shenron's own Senzu wish more generous. */
	private static final String SENZU_UNLOCK = "fortune";
	/** Improved wish -> the DragonMineZ wish it stands in for, so the original comes back when the unlock ends. */
	private static final Map<Wish, Wish> ORIGINALS = java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());

	private KamiWishLoader() {
	}

	/** Called by the mixin at the tail of DMZ's WishManager.loadWishes (server start and every reload). */
	public static void onDmzWishesLoaded(MinecraftServer server) {
		MixinHealth.markApplied(MixinHealth.WISH_LIST);
		append(server);
	}

	/** Fallback for when the loadWishes hook is missing: append once after the server has started. */
	public static void ensureLoaded(MinecraftServer server) {
		if (!appendedSinceServerStart) append(server);
	}

	/** Rebuilds Shenron's list when the wish unlocks in force changed (a quest reward, a Kami dying...). */
	public static void refreshIfUnlocksChanged(MinecraftServer server) {
		if (!appendedSinceServerStart || appliedUnlocks.equals(KamiWorldFlags.activeUnlocks())) return;
		append(server);
	}

	public static void reset() {
		appendedSinceServerStart = false;
		appliedUnlocks = Set.of();
		ORIGINALS.clear();
		KamiWishGate.setKamiStartIndex(-1);
	}

	private static void append(MinecraftServer server) {
		if (server == null) return;
		try {
			appendedSinceServerStart = true;
			KamiWorldFlags.update(server);
			Set<String> unlocks = KamiWorldFlags.activeUnlocks();
			appliedUnlocks = unlocks;
			Map<String, List<Wish>> all = new LinkedHashMap<>(DragonWishRegistry.getServerWishes());
			List<Wish> base = new ArrayList<>();
			boolean moreSenzu = unlocks.contains(SENZU_UNLOCK) && MixinHealth.isEnabled(MixinHealth.WISH_TYPES);
			Map<Wish, Wish> originals = new java.util.IdentityHashMap<>();
			for (Wish listed : all.getOrDefault(KamiWishGate.SHENRON, List.of())) {
				if (listed instanceof KamiWish || listed instanceof GatedWish) continue;
				// Replaced in place, never added or removed, so every DMZ wish keeps its position.
				Wish original = ORIGINALS.getOrDefault(listed, listed);
				Wish improved = moreSenzu ? withMoreSenzu(original) : null;
				if (improved != null) originals.put(improved, original);
				base.add(improved != null ? improved : original);
			}
			ORIGINALS.clear();
			ORIGINALS.putAll(originals);
			// Only the wishes the Kami has earned are listed, so list positions always match on both sides.
			List<Wish> kami = new ArrayList<>();
			for (Wish wish : parse(server)) {
				if (KamiWishGate.isUnlocked(unlockOf(wish), unlocks)) kami.add(wish);
			}
			KamiWishGate.setKamiStartIndex(kami.isEmpty() ? -1 : base.size());
			List<Wish> merged = new ArrayList<>(base);
			merged.addAll(kami);
			all.put(KamiWishGate.SHENRON, List.copyOf(merged));
			DragonWishRegistry.setServerWishes(all);
			KamiPath.LOGGER.info("Kami Path: appended {} Kami wish(es) to Shenron (start index {})", kami.size(),
					KamiWishGate.kamiStartIndex());
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				NetworkHandler.sendToPlayer(new SyncWishesS2C(DragonWishRegistry.getServerWishes()), player);
			}
			KamiSeatService.broadcastWorldState(server);
		} catch (Throwable t) {
			KamiWishGate.setKamiStartIndex(-1);
			MixinHealth.markFailed(MixinHealth.WISH_LIST, t);
		}
	}

	/** DMZ's Senzu wish with the configured, larger amount; null when this wish is not it (or gives enough). */
	private static Wish withMoreSenzu(Wish wish) {
		int count = KamiConfig.get().getSenzuWishCount();
		if (count <= 0) return null;
		try {
			JsonElement json = GsonUtils.GSON.toJsonTree(wish, Wish.class);
			if (!json.isJsonObject()) return null;
			JsonObject raised = WishUpgradeRules.raiseItemCount(json.getAsJsonObject(), SENZU, count);
			return raised == null ? null : GsonUtils.GSON.fromJson(raised, Wish.class);
		} catch (RuntimeException e) {
			KamiPath.LOGGER.warn("Kami Path: could not improve Shenron's Senzu wish: {}", e.toString());
			return null;
		}
	}

	private static String unlockOf(Wish wish) {
		if (wish instanceof KamiWish kamiWish) return kamiWish.getUnlock();
		if (wish instanceof GatedWish gated) return gated.getUnlock();
		return null;
	}

	/** Re-reads kamipath-wishes.json and rebuilds Shenron's list (the reload command). */
	public static void reload(MinecraftServer server) {
		append(server);
	}

	/** Up to 1.13 the list lived in the world folder. That file is no longer read; say so once, and leave it. */
	private static void noteUnusedWorldFile(MinecraftServer server) {
		if (worldFileNoted) return;
		worldFileNoted = true;
		if (java.nio.file.Files.exists(server.getWorldPath(LevelResource.ROOT).resolve("kamipath").resolve("wishes").resolve("shenron.json"))) {
			KamiPath.LOGGER.info("Kami Path: <world>/kamipath/wishes/shenron.json is no longer read. "
					+ "The Kami wishes are now in config/kamipath/kamipath-wishes.json; copy any changes over by hand.");
		}
	}

	private static List<Wish> parse(MinecraftServer server) {
		List<Wish> wishes = new ArrayList<>();
		// Addon wish types only work when DMZ's type lookup hook is in place (needed for client sync too).
		boolean addonTypes = WishTypeAdapterFactory.classForType(GatedWish.TYPE) == GatedWish.class;
		if (addonTypes) {
			MixinHealth.markApplied(MixinHealth.WISH_TYPES);
		} else {
			KamiPath.LOGGER.error("Kami Path: DMZ wish type hook is missing; Kami wishes are disabled");
			return wishes;
		}
		noteUnusedWorldFile(server);
		for (JsonObject entry : KamiWishFile.load(FMLPaths.CONFIGDIR.get().resolve("kamipath"))) {
			String type = entry.get("type").getAsString();
			try {
				boolean addon = type.startsWith(KamiWishTypes.PREFIX);
				// Addon types read "unlock" and "levelRequirement" themselves; for DMZ's own types they are
				// taken off before parsing and kept by the wrapper.
				String unlock = null;
				int levelRequirement = 0;
				if (!addon) {
					JsonElement key = entry.remove("unlock");
					if (key != null && key.isJsonPrimitive()) unlock = key.getAsString();
					JsonElement level = entry.remove("levelRequirement");
					if (level != null && level.isJsonPrimitive()) levelRequirement = level.getAsInt();
				}
				Wish parsed = GsonUtils.GSON.fromJson(entry, Wish.class);
				if (parsed == null || parsed.getName() == null || parsed.getDescription() == null) {
					KamiPath.LOGGER.warn("Kami Path: wish of type '{}' in kamipath-wishes.json skipped: it needs a name", type);
					continue;
				}
				wishes.add(addon ? parsed : new GatedWish(parsed, unlock, levelRequirement));
			} catch (RuntimeException e) {
				KamiPath.LOGGER.warn("Kami Path: wish of type '{}' in kamipath-wishes.json skipped: {}", type, e.toString());
			}
		}
		return wishes;
	}
}
