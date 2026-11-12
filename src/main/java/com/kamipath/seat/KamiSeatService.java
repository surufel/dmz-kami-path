package com.kamipath.seat;

import com.kamipath.power.KiLocateService;
import com.kamipath.rank.KamiPlayerData;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.kamipath.config.KamiConfig;
import com.kamipath.dmz.DmzStats;
import com.kamipath.network.KamiNetwork;
import com.kamipath.power.CreateClothingPower;
import com.kamipath.network.s2c.KamiWorldStateS2C;
import com.kamipath.network.s2c.SuccessionOfferS2C;
import com.kamipath.rank.KamiCapability;
import com.kamipath.rank.RankRules;
import com.kamipath.wish.KamiWishGate;
import com.kamipath.wish.KamiWishLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Server-side authority over who is Kami. All rule decisions are delegated to {@link SeatRules}. */
public final class KamiSeatService {
	private record Offer(UUID kami, long atMs) {
	}

	/** target uuid -> pending succession offer. */
	private static final Map<UUID, Offer> OFFERS = new ConcurrentHashMap<>();

	private KamiSeatService() {
	}

	public static boolean isKami(MinecraftServer server, UUID uuid) {
		return KamiSeatData.get(server).find(uuid).isPresent();
	}

	public static boolean isSuspended(MinecraftServer server, UUID uuid) {
		return KamiSeatData.get(server).find(uuid).map(r -> r.suspendedAtGameTime() >= 0).orElse(false);
	}

	public static boolean upgradeActive(MinecraftServer server) {
		return SeatRules.upgradeActive(KamiSeatData.get(server).kamis());
	}

	public static boolean ballsInert(MinecraftServer server) {
		return SeatRules.ballsInert(KamiSeatData.get(server).kamis(), KamiConfig.get().getInertBallsWhenKamiDead());
	}

	/** Ascension through the questline: needs a free seat. Returns false (rank unchanged) if the seat is taken. */
	public static boolean tryAscend(ServerPlayer player) {
		MinecraftServer server = player.server;
		KamiSeatData data = KamiSeatData.get(server);
		if (!SeatRules.canAscend(KamiConfig.get().getSeatMode(), data.kamis(), player.getUUID())) return false;
		crown(player, data);
		return true;
	}

	/** Admin override: in UNIQUE mode the current Kami is stripped first. */
	public static void forceAscend(ServerPlayer player) {
		MinecraftServer server = player.server;
		KamiSeatData data = KamiSeatData.get(server);
		if (data.find(player.getUUID()).isPresent()) return;
		if (!SeatRules.canAscend(KamiConfig.get().getSeatMode(), data.kamis(), player.getUUID())) {
			for (KamiRecord record : data.kamis()) strip(server, record.uuid(), "message.kamipath.stripped.admin");
		}
		crown(player, data);
	}

	private static void crown(ServerPlayer player, KamiSeatData data) {
		data.put(new KamiRecord(player.getUUID(), player.getGameProfile().getName(), System.currentTimeMillis(),
				DmzStats.isAlive(player), DmzStats.isGood(player), -1L));
		KamiCapability.get(player).ifPresent(d -> d.setRank(RankRules.MAX));
		KamiCapability.sync(player);
		player.server.getPlayerList().broadcastSystemMessage(
				Component.translatable("message.kamipath.new_kami", player.getDisplayName()).withStyle(ChatFormatting.GOLD), false);
		broadcastWorldState(player.server);
	}

	/** Removes the title. Online players drop to Candidate now; offline players are reconciled on login. */
	public static void strip(MinecraftServer server, UUID uuid, String reasonKey) {
		KamiSeatData data = KamiSeatData.get(server);
		if (!data.remove(uuid)) return;
		OFFERS.values().removeIf(offer -> offer.kami().equals(uuid));
		ServerPlayer online = server.getPlayerList().getPlayer(uuid);
		if (online != null) {
			demote(online);
			online.sendSystemMessage(Component.translatable(reasonKey).withStyle(ChatFormatting.RED));
		}
		broadcastWorldState(server);
	}

	/**
	 * A player who is no longer Namekian loses everything the path gave: the seat and title, the rank and
	 * its powers, the wishes they taught Shenron, and a running Ki Locate.
	 *
	 * @return true if there was anything to take away
	 */
	public static boolean leavePathIfNotNamekian(ServerPlayer player) {
		if (!DmzStats.isReady(player)) return false;
		int rank = KamiCapability.rank(player);
		MinecraftServer server = player.server;
		KamiSeatData data = KamiSeatData.get(server);
		boolean onPath = rank > RankRules.NONE || data.find(player.getUUID()).isPresent() || !data.unlocksOf(player.getUUID()).isEmpty();
		if (!onPath || RankRules.rankForRace(Math.max(rank, 1), DmzStats.isNamekian(player)) != RankRules.NONE) return false;
		if (data.remove(player.getUUID())) OFFERS.values().removeIf(offer -> offer.kami().equals(player.getUUID()));
		OFFERS.remove(player.getUUID());
		for (String key : List.copyOf(data.unlocksOf(player.getUUID()))) data.removeUnlock(player.getUUID(), key);
		KamiCapability.get(player).ifPresent(KamiPlayerData::reset);
		KiLocateService.stop(player);
		KamiCapability.sync(player);
		player.sendSystemMessage(Component.translatable("message.kamipath.left_path").withStyle(ChatFormatting.RED));
		broadcastWorldState(server);
		return true;
	}

	private static void demote(ServerPlayer player) {
		KamiCapability.get(player).ifPresent(d -> d.setRank(RankRules.rankAfterTitleLoss(d.getRank())));
		KamiCapability.sync(player);
	}

	/** Refreshes last-known alive/good for a Kami and reconciles a stale rank 5 with the seat. */
	public static void refresh(ServerPlayer player) {
		MinecraftServer server = player.server;
		KamiSeatData data = KamiSeatData.get(server);
		data.rememberPlayer(player.getUUID(), player.getGameProfile().getName());
		if (leavePathIfNotNamekian(player)) return;
		var record = data.find(player.getUUID());
		if (record.isEmpty()) {
			if (KamiCapability.rank(player) >= RankRules.MAX) demote(player);
			return;
		}
		// Until DMZ has loaded this player's data, keep the last known state.
		if (!DmzStats.isReady(player)) return;
		boolean alive = DmzStats.isAlive(player);
		boolean good = DmzStats.isGood(player);
		KamiRecord current = record.get();
		if (current.alive() != alive || current.good() != good) {
			data.put(current.withState(alive, good));
			broadcastWorldState(server);
		}
	}

	/** Alignment grace: suspend, restore, or strip. Called periodically for every Kami, online or not. */
	public static void evaluateAlignment(MinecraftServer server) {
		KamiSeatData data = KamiSeatData.get(server);
		long gameTime = server.overworld().getGameTime();
		long graceTicks = KamiConfig.get().getAlignmentGraceDays() * 24000L;
		for (KamiRecord record : data.kamis()) {
			ServerPlayer online = server.getPlayerList().getPlayer(record.uuid());
			boolean goodNow = online != null && DmzStats.isReady(online) ? DmzStats.isGood(online) : record.good();
			switch (SeatRules.evaluateAlignment(record, goodNow, gameTime, graceTicks)) {
				case SUSPEND -> {
					data.put(record.withState(record.alive(), false).withSuspended(gameTime));
					if (online != null) online.sendSystemMessage(Component.translatable("message.kamipath.suspended",
							KamiConfig.get().getAlignmentGraceDays()).withStyle(ChatFormatting.RED));
					broadcastWorldState(server);
				}
				case RESTORE -> {
					data.put(record.withState(record.alive(), true).withSuspended(-1L));
					if (online != null) online.sendSystemMessage(
							Component.translatable("message.kamipath.restored").withStyle(ChatFormatting.GREEN));
					broadcastWorldState(server);
				}
				case STRIP -> strip(server, record.uuid(), "message.kamipath.stripped.alignment");
				case NONE -> {
				}
			}
		}
	}

	public static Component offer(ServerPlayer kami, ServerPlayer target) {
		MinecraftServer server = kami.server;
		if (!isKami(server, kami.getUUID())) return Component.translatable("power.kamipath.not_kami");
		if (kami.getUUID().equals(target.getUUID()) || !isEligible(target)) {
			return Component.translatable("message.kamipath.succession.ineligible");
		}
		OFFERS.put(target.getUUID(), new Offer(kami.getUUID(), System.currentTimeMillis()));
		KamiNetwork.sendTo(target, new SuccessionOfferS2C(kami.getGameProfile().getName()));
		target.sendSystemMessage(Component.translatable("message.kamipath.succession.offered", kami.getDisplayName())
				.withStyle(ChatFormatting.GOLD));
		return null;
	}

	public static Component accept(ServerPlayer target) {
		MinecraftServer server = target.server;
		Offer offer = OFFERS.remove(target.getUUID());
		if (offer == null || !SuccessionRules.offerStillValid(offer.atMs(), System.currentTimeMillis(),
				KamiConfig.get().getSuccessionAcceptSeconds())) {
			return Component.translatable("message.kamipath.succession.expired");
		}
		if (!isKami(server, offer.kami()) || !isEligible(target)) {
			return Component.translatable("message.kamipath.succession.ineligible");
		}
		strip(server, offer.kami(), "message.kamipath.stripped.abdicated");
		crown(target, KamiSeatData.get(server));
		return null;
	}

	public static void decline(ServerPlayer target) {
		OFFERS.remove(target.getUUID());
	}

	private static boolean isEligible(ServerPlayer target) {
		return SuccessionRules.isEligibleTarget(DmzStats.race(target), KamiCapability.rank(target),
				DmzStats.level(target), DmzStats.alignment(target));
	}

	public static void broadcastWorldState(MinecraftServer server) {
		KamiWorldFlags.update(server);
		KamiWishLoader.refreshIfUnlocksChanged(server);
		KamiNetwork.sendAll(worldState(server));
		for (ServerPlayer player : server.getPlayerList().getPlayers()) KamiCapability.sync(player);
	}

	public static void sendWorldState(ServerPlayer player) {
		KamiNetwork.sendTo(player, worldState(player.server));
	}

	private static KamiWorldStateS2C worldState(MinecraftServer server) {
		List<KamiRecord> kamis = KamiSeatData.get(server).kamis();
		return new KamiWorldStateS2C(SeatRules.upgradeActive(kamis), KamiWorldFlags.kamiWishCount(),
				SeatRules.ballsInert(kamis, KamiConfig.get().getInertBallsWhenKamiDead()),
				KamiWishGate.kamiStartIndex(), KamiConfig.get().getSuccessionAcceptSeconds(),
				CreateClothingPower.availableSets());
	}

	public static void clearOffers() {
		OFFERS.clear();
	}
}
