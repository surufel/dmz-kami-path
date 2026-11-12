package com.kamipath.rank;

import com.kamipath.KamiPath;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public final class KamiCapabilityEvents {
	private KamiCapabilityEvents() {
	}

	@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
	public static final class ModBus {
		@SubscribeEvent
		public static void onRegister(RegisterCapabilitiesEvent event) {
			event.register(KamiPlayerData.class);
		}
	}

	@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
	public static final class ForgeBus {
		@SubscribeEvent
		public static void onAttach(AttachCapabilitiesEvent<Entity> event) {
			if (event.getObject() instanceof Player) {
				event.addCapability(KamiCapability.ID, new KamiCapability.Provider());
			}
		}

		@SubscribeEvent
		public static void onClone(PlayerEvent.Clone event) {
			Player original = event.getOriginal();
			original.reviveCaps();
			KamiCapability.get(original).ifPresent(old ->
					KamiCapability.get(event.getEntity()).ifPresent(fresh -> fresh.copyFrom(old)));
			original.invalidateCaps();
		}

		@SubscribeEvent
		public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
			if (event.getEntity() instanceof ServerPlayer player) KamiCapability.sync(player);
		}

		@SubscribeEvent
		public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
			if (event.getEntity() instanceof ServerPlayer player) KamiCapability.sync(player);
		}

		@SubscribeEvent
		public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
			if (event.getEntity() instanceof ServerPlayer player) KamiCapability.sync(player);
		}
	}
}
