package com.kamipath.power;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.dragonminez.server.world.data.DragonBallSavedData;
import com.kamipath.KamiPath;
import com.kamipath.config.KamiConfig;
import com.kamipath.dmz.DmzStats;
import com.kamipath.network.KamiNetwork;
import com.kamipath.network.s2c.KiLocateS2C;
import com.kamipath.seat.KamiSeatService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Keeps Ki Locate running for the players who switched it on: refreshes the ball positions the client
 * draws, and ends it when the time is up or the player may no longer use it.
 */
@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KiLocateService {
	private static final int REFRESH_TICKS = 40;

	/** @param radar {@code true} for the Kami radar (all balls), {@code false} for the timed pointer. */
	private record Session(boolean radar, long expiresAtMs) {
	}

	private static final Map<UUID, Session> ACTIVE = new ConcurrentHashMap<>();

	private KiLocateService() {
	}

	public static boolean isRadarOn(UUID player) {
		Session session = ACTIVE.get(player);
		return session != null && session.radar();
	}

	public static void start(ServerPlayer player, boolean radar, long expiresAtMs) {
		Session session = new Session(radar, expiresAtMs);
		ACTIVE.put(player.getUUID(), session);
		send(player, session);
	}

	public static void stop(ServerPlayer player) {
		if (ACTIVE.remove(player.getUUID()) != null) KamiNetwork.sendTo(player, KiLocateS2C.off());
	}

	/** Earth Dragon Balls the player can sense from where they stand; empty outside the Overworld. */
	public static List<BlockPos> ballsNear(ServerPlayer player) {
		if (player.level().dimension() != Level.OVERWORLD) return List.of();
		return DragonBallSavedData.get(player.server.overworld()).getAllKnownPositionsForRadar(KiLocatePower.EARTH_SET);
	}

	private static void send(ServerPlayer player, Session session) {
		List<BlockPos> balls = ballsNear(player);
		if (!session.radar() && !balls.isEmpty()) {
			BlockPos here = player.blockPosition();
			List<LocateRules.Pos> known = balls.stream().map(p -> new LocateRules.Pos(p.getX(), p.getY(), p.getZ())).toList();
			Optional<LocateRules.Pos> nearest = LocateRules.nearest(new LocateRules.Pos(here.getX(), here.getY(), here.getZ()), known);
			balls = nearest.map(p -> List.of(new BlockPos(p.x(), p.y(), p.z()))).orElse(List.of());
		}
		KamiNetwork.sendTo(player, new KiLocateS2C(session.radar(), balls, session.expiresAtMs(),
				KamiConfig.get().getKiLocate().getRadarRange()));
	}

	@SubscribeEvent
	public static void onServerTick(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
		MinecraftServer server = event.getServer();
		if (server.getTickCount() % REFRESH_TICKS != 0) return;
		long now = System.currentTimeMillis();
		Iterator<Map.Entry<UUID, Session>> it = ACTIVE.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Session> entry = it.next();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			Session session = entry.getValue();
			if (player == null) {
				it.remove();
				continue;
			}
			boolean allowed = DmzStats.isAlive(player) && DmzStats.isGood(player)
					&& !KamiSeatService.isSuspended(server, player.getUUID())
					&& (!session.radar() || KamiSeatService.isKami(server, player.getUUID()));
			if (now >= session.expiresAtMs() || !allowed) {
				it.remove();
				KamiNetwork.sendTo(player, KiLocateS2C.off());
				continue;
			}
			send(player, session);
		}
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		ACTIVE.remove(event.getEntity().getUUID());
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		ACTIVE.clear();
	}
}
