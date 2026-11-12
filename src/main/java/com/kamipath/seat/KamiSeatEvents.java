package com.kamipath.seat;

import com.kamipath.KamiPath;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class KamiSeatEvents {
	private static final int REFRESH_INTERVAL_TICKS = 400;

	private KamiSeatEvents() {
	}

	@SubscribeEvent
	public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			KamiSeatService.refresh(player);
			KamiSeatService.sendWorldState(player);
		}
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) {
			KamiSeatService.refresh(player);
			KamiSeatService.decline(player);
		}
	}

	/** DMZ flips its alive flag while handling the death, so re-read state on the next server tick. */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onDeath(LivingDeathEvent event) {
		if (event.getEntity() instanceof ServerPlayer player && !event.isCanceled()) {
			player.server.execute(() -> KamiSeatService.refresh(player));
		}
	}

	@SubscribeEvent
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) KamiSeatService.refresh(player);
	}

	@SubscribeEvent
	public static void onServerTick(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;
		MinecraftServer server = event.getServer();
		if (server.getTickCount() % REFRESH_INTERVAL_TICKS != 0) return;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) KamiSeatService.refresh(player);
		KamiSeatService.evaluateAlignment(server);
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		KamiSeatService.clearOffers();
	}
}
