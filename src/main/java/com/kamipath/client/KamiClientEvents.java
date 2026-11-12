package com.kamipath.client;

import com.kamipath.KamiPath;
import com.kamipath.config.KamiClientConfig;
import com.kamipath.power.LocateRules;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Client wiring: the quick-menu keybind, the Ki Locate HUD, and the staff-on-back render layer. */
public final class KamiClientEvents {
	public static final KeyMapping OPEN_MENU = new KeyMapping("key.kamipath.quick_menu",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.kamipath");

	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

	private KamiClientEvents() {
	}

	@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
	public static final class ModBus {
		@SubscribeEvent
		public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
			event.register(OPEN_MENU);
		}

		/**
		 * Development aid: with {@code -Dkamipath.probeClientHooks=true}, load the two DMZ screens the addon
		 * patches so a broken client hook shows up in the log at startup instead of when a menu is opened.
		 */
		@SubscribeEvent
		public static void onClientSetup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) {
			if (!Boolean.getBoolean("kamipath.probeClientHooks")) return;
			for (String target : new String[]{"com.dragonminez.client.gui.character.util.BaseMenuScreen",
					"com.dragonminez.client.gui.WishesScreen"}) {
				try {
					Class.forName(target, false, KamiClientEvents.class.getClassLoader());
					KamiPath.LOGGER.info("Kami Path client hook target loaded: {}", target);
				} catch (Throwable t) {
					KamiPath.LOGGER.error("Kami Path client hook target FAILED to load: {}", target, t);
				}
			}
		}

		@SubscribeEvent
		public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
			event.registerAboveAll("ki_locate", KI_LOCATE);
		}

		@SubscribeEvent
		public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
			for (String skin : event.getSkins()) {
				if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
					renderer.addLayer(new KamiStaffRenderer(renderer, event.getContext().getItemRenderer()));
				}
			}
		}
	}

	@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
	public static final class ForgeBus {
		@SubscribeEvent
		public static void onClientTick(TickEvent.ClientTickEvent event) {
			if (event.phase != TickEvent.Phase.END) return;
			Minecraft mc = Minecraft.getInstance();
			while (OPEN_MENU.consumeClick()) {
				if (mc.player == null || mc.screen != null) continue;
				if (ClientKamiState.rank() >= 1) {
					mc.setScreen(new KamiMenuScreen());
				} else {
					mc.player.displayClientMessage(Component.translatable("gui.kamipath.menu.not_on_path"), true);
				}
			}
		}

		@SubscribeEvent
		public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
			ClientKamiState.set(0, false, false, 0, java.util.Map.of());
			ClientKamiWorld.set(false, false, -1, 60, java.util.List.of());
			ClientKiLocate.set(0, 0, 0, 0L);
			ClientSuccession.clear();
		}
	}

	private static final IGuiOverlay KI_LOCATE = (gui, graphics, partialTick, screenWidth, screenHeight) -> {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		long now = System.currentTimeMillis();
		if (player == null || mc.options.hideGui || !ClientKiLocate.active(now)) return;
		double dx = ClientKiLocate.x() + 0.5 - player.getX();
		double dy = ClientKiLocate.y() + 0.5 - player.getY();
		double dz = ClientKiLocate.z() + 0.5 - player.getZ();
		double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
		float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float relative = Mth.wrapDegrees(targetYaw - player.getYRot());
		String arrow = ARROWS[Math.floorMod(Math.round(relative / 45f), 8)];
		Component text = Component.translatable("gui.kamipath.ki_locate", arrow,
				Component.translatable("gui.kamipath.ki_locate.band." + LocateRules.band(distance)),
				ClientKiLocate.secondsLeft(now));
		int x = screenWidth / 2 + KamiClientConfig.HUD_X.get();
		int y = KamiClientConfig.HUD_Y.get();
		graphics.drawCenteredString(mc.font, text, x, y, 0xFFE680);
	};
}
