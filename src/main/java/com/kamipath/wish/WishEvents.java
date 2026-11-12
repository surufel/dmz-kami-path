package com.kamipath.wish;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.dragonminez.common.events.DMZEvent;
import com.dragonminez.server.storage.StorageManager;
import com.dragonminez.server.util.BabaReviveService;
import com.kamipath.KamiPath;
import com.kamipath.config.KamiConfig;
import com.kamipath.dmz.DmzStats;
import com.kamipath.init.KamiEffects;
import com.kamipath.rank.AlignmentRules;
import com.kamipath.seat.KamiSeatData;
import com.kamipath.seat.KamiSeatService;
import com.kamipath.seat.KamiWorldFlags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server events behind the wishes: the Divine Boon TP bonus and revives queued for offline players. */
@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WishEvents {
	/** Players who logged in with a queued revive, waiting for DMZ to finish loading their data. */
	private static final Map<UUID, Integer> AWAITING_REVIVE = new ConcurrentHashMap<>();
	private static final int MAX_WAIT_TICKS = 20 * 60;

	private WishEvents() {
	}

	@SubscribeEvent
	public static void onTpGain(DMZEvent.TPGainEvent event) {
		if (event.isPreBoosted() || event.getTpGain() <= 0) return;
		if (!(event.getPlayer() instanceof ServerPlayer player) || !player.hasEffect(KamiEffects.DIVINE_BOON.get())) return;
		long boosted = (long) Math.floor(event.getTpGain() * KamiConfig.get().getDivineBoonTpMultiplier());
		event.setTpGain((int) Math.min(Integer.MAX_VALUE, boosted));
	}

	@SubscribeEvent
	public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) return;
		if (KamiSeatData.get(player.server).pendingRevives().contains(player.getUUID())) {
			AWAITING_REVIVE.put(player.getUUID(), 0);
		}
	}

	@SubscribeEvent
	public static void onServerTick(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || AWAITING_REVIVE.isEmpty()) return;
		MinecraftServer server = event.getServer();
		for (UUID uuid : AWAITING_REVIVE.keySet()) {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			int waited = AWAITING_REVIVE.merge(uuid, 1, Integer::sum);
			if (player == null || waited > MAX_WAIT_TICKS) {
				AWAITING_REVIVE.remove(uuid);
				continue;
			}
			if (StorageManager.isLoadPending(player)) continue;
			AWAITING_REVIVE.remove(uuid);
			String group = KamiSeatData.get(server).takePendingRevive(uuid);
			if (group != null && AlignmentRules.inGroup(group, DmzStats.alignment(player))) reviveIfDead(player, true);
		}
	}

	/** @return true if the player was dead and has been brought back. */
	public static boolean reviveIfDead(ServerPlayer player, boolean announce) {
		var data = DmzStats.get(player).orElse(null);
		if (data == null || data.getStatus().isAlive()) return false;
		BabaReviveService.reviveFully(player, data);
		DmzStats.sync(player);
		KamiSeatService.refresh(player);
		if (announce) {
			player.sendSystemMessage(Component.translatable("wish.kamipath.revived_by_wish").withStyle(ChatFormatting.GOLD));
		}
		return true;
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		AWAITING_REVIVE.remove(event.getEntity().getUUID());
		PendingChoices.clear(event.getEntity().getUUID());
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		AWAITING_REVIVE.clear();
		KamiWishLoader.reset();
		KamiWorldFlags.reset();
	}
}
