package com.kamipath.client;

import com.kamipath.KamiPath;
import com.kamipath.config.KamiClientConfig;
import com.kamipath.power.LocateRules;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Client wiring: the menu and right-click toggle keybinds, the Ki Locate HUD, and the staff-on-back render layer. */
public final class KamiClientEvents {
	public static final KeyMapping OPEN_MENU = new KeyMapping("key.kamipath.quick_menu",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.kamipath");

	/** Switches the right-click ways of opening the menu on and off, so right click can be used to block. */
	public static final KeyMapping TOGGLE_CLICK_MENU = new KeyMapping("key.kamipath.toggle_click_menu",
			InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_PERIOD, "key.categories.kamipath");

	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

	private KamiClientEvents() {
	}

	@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
	public static final class ModBus {
		@SubscribeEvent
		public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
			event.register(OPEN_MENU);
			event.register(TOGGLE_CLICK_MENU);
		}

		/**
		 * Development aid: with {@code -Dkamipath.probeClientHooks=true}, load the DMZ screens the addon
		 * patches so a broken client hook shows up in the log at startup instead of when a menu is opened.
		 */
		@SubscribeEvent
		public static void onClientSetup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) {
			if (!Boolean.getBoolean("kamipath.probeClientHooks")) return;
			for (String target : new String[]{"com.dragonminez.client.gui.character.util.BaseMenuScreen",
					"com.dragonminez.client.gui.WishesScreen",
						"com.dragonminez.client.gui.character.QuestTreeScreen"}) {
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
				ClientHooks.openKamiMenu(null);
			}
			while (TOGGLE_CLICK_MENU.consumeClick()) {
				ClientHooks.toggleRightClickMenu();
			}
		}

		/** Right-clicking a player with an empty hand selects them and opens the menu. */
		@SubscribeEvent
		public static void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
			if (!event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
			if (!(event.getTarget() instanceof Player target) || !event.getItemStack().isEmpty()) return;
			if (event.getEntity() != Minecraft.getInstance().player || ClientKamiState.rank() < 1) return;
			if (!KamiClientConfig.RIGHT_CLICK_OPENS_MENU.get()) return;
			ClientHooks.openKamiMenu(target);
		}

		/** Optional: right-clicking the air with an empty hand opens the menu too. */
		@SubscribeEvent
		public static void onRightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
			if (event.getHand() != InteractionHand.MAIN_HAND || !KamiClientConfig.EMPTY_HAND_OPENS_MENU.get()) return;
			if (ClientKamiState.rank() < 1 || !KamiClientConfig.RIGHT_CLICK_OPENS_MENU.get()) return;
			ClientHooks.openKamiMenu(null);
		}

		@SubscribeEvent
		public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
			ClientKamiState.set(0, false, false, 0, java.util.Map.of());
			ClientKamiWorld.set(false, false, false, -1, 60, java.util.List.of());
			ClientKiLocate.clear();
			ClientSuccession.clear();
			com.kamipath.rank.KamiTitles.clearClientTitles();
		}
	}

	private static final int RADAR_SIZE = 82;
	private static final int RADAR_RADIUS = 36;
	private static final int RADAR_GRID_STEP = 10;

	private static final IGuiOverlay KI_LOCATE = (gui, graphics, partialTick, screenWidth, screenHeight) -> {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		long now = System.currentTimeMillis();
		if (player == null || mc.options.hideGui || !ClientKiLocate.active(now)) return;
		if (ClientKiLocate.radarOn(now)) {
			renderRadar(graphics, mc, player, screenWidth);
			return;
		}
		if (ClientKiLocate.balls().isEmpty()) return;
		int[] ball = ClientKiLocate.balls().get(0);
		double dx = ball[0] + 0.5 - player.getX();
		double dy = ball[1] + 0.5 - player.getY();
		double dz = ball[2] + 0.5 - player.getZ();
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

	/** The Kami radar: a dark box with a grey grid in the upper right corner, turning with the player. */
	private static void renderRadar(GuiGraphics graphics, Minecraft mc, LocalPlayer player, int screenWidth) {
		int left = screenWidth - RADAR_SIZE - KamiClientConfig.RADAR_MARGIN_X.get();
		int top = KamiClientConfig.RADAR_MARGIN_Y.get();
		int right = left + RADAR_SIZE;
		int bottom = top + RADAR_SIZE;
		int centerX = left + RADAR_SIZE / 2;
		int centerY = top + RADAR_SIZE / 2;

		graphics.fill(left, top, right, bottom, 0xD0101412);
		for (int offset = RADAR_GRID_STEP; offset <= RADAR_SIZE / 2; offset += RADAR_GRID_STEP) {
			graphics.fill(centerX - offset, top + 1, centerX - offset + 1, bottom - 1, 0xFF30363A);
			graphics.fill(centerX + offset, top + 1, centerX + offset + 1, bottom - 1, 0xFF30363A);
			graphics.fill(left + 1, centerY - offset, right - 1, centerY - offset + 1, 0xFF30363A);
			graphics.fill(left + 1, centerY + offset, right - 1, centerY + offset + 1, 0xFF30363A);
		}
		graphics.fill(centerX, top + 1, centerX + 1, bottom - 1, 0xFF4A5258);
		graphics.fill(left + 1, centerY, right - 1, centerY + 1, 0xFF4A5258);
		graphics.renderOutline(left, top, RADAR_SIZE, RADAR_SIZE, 0xFF5A6268);

		double nearest = Double.MAX_VALUE;
		for (int[] ball : ClientKiLocate.balls()) {
			double dx = ball[0] + 0.5 - player.getX();
			double dz = ball[2] + 0.5 - player.getZ();
			nearest = Math.min(nearest, Math.sqrt(dx * dx + dz * dz));
			LocateRules.RadarDot dot = LocateRules.radarDot(dx, dz, player.getYRot(), ClientKiLocate.radarRange(), RADAR_RADIUS);
			int x = centerX + dot.x();
			int y = centerY + dot.y();
			if (dot.inRange()) {
				graphics.fill(x - 2, y - 2, x + 3, y + 3, 0xFF7A4A00);
				graphics.fill(x - 1, y - 1, x + 2, y + 2, 0xFFFFB020);
			} else {
				graphics.fill(x - 1, y - 1, x + 2, y + 2, 0xFFB07A30);
			}
		}
		// The Kami, at the centre.
		graphics.fill(centerX - 1, centerY - 2, centerX + 2, centerY + 2, 0xFF7CFC7C);

		Component label = nearest == Double.MAX_VALUE
				? Component.translatable("gui.kamipath.radar.none")
				: Component.translatable("gui.kamipath.radar.nearest", (int) Math.round(nearest));
		graphics.pose().pushPose();
		graphics.pose().translate(centerX, bottom + 3, 0);
		graphics.pose().scale(0.75f, 0.75f, 1f);
		graphics.drawCenteredString(mc.font, label, 0, 0, 0xFFE680);
		graphics.pose().popPose();
	}
}
