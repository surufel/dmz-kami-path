package com.kamipath.wish;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.SyncWishesS2C;
import com.dragonminez.common.util.gson.GsonUtils;
import com.dragonminez.common.util.gson.WishTypeAdapterFactory;
import com.dragonminez.common.wish.DragonWishRegistry;
import com.dragonminez.common.wish.Wish;
import com.google.gson.JsonObject;
import com.kamipath.KamiPath;
import com.kamipath.hook.MixinHealth;
import com.kamipath.seat.KamiSeatService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Appends the Kami wishes to the END of Shenron's wish list after DMZ has loaded its own, and records
 * where they start. Appending (never inserting) keeps every DMZ wish index stable.
 */
public final class KamiWishLoader {
	private static volatile boolean appendedSinceServerStart;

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

	public static void reset() {
		appendedSinceServerStart = false;
		KamiWishGate.setKamiStartIndex(-1);
	}

	private static void append(MinecraftServer server) {
		if (server == null) return;
		try {
			appendedSinceServerStart = true;
			Map<String, List<Wish>> all = new LinkedHashMap<>(DragonWishRegistry.getServerWishes());
			List<Wish> base = new ArrayList<>();
			for (Wish wish : all.getOrDefault(KamiWishGate.SHENRON, List.of())) {
				if (!(wish instanceof KamiWish) && !(wish instanceof GatedWish)) base.add(wish);
			}
			List<Wish> kami = parse(server);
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
		for (JsonObject entry : KamiWishFile.load(server.getWorldPath(LevelResource.ROOT))) {
			String type = entry.get("type").getAsString();
			try {
				Wish parsed = GsonUtils.GSON.fromJson(entry, Wish.class);
				if (parsed == null || parsed.getName() == null || parsed.getDescription() == null) {
					KamiPath.LOGGER.warn("Kami Path: wish of type '{}' skipped: it needs 'name' and 'description'", type);
					continue;
				}
				wishes.add(type.startsWith(KamiWishTypes.PREFIX) ? parsed : new GatedWish(parsed));
			} catch (RuntimeException e) {
				KamiPath.LOGGER.warn("Kami Path: wish of type '{}' in kamipath/wishes/shenron.json skipped: {}", type, e.toString());
			}
		}
		return wishes;
	}
}
