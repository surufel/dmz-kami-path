package com.kamipath.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Client-only entry points for packets. Only ever called behind DistExecutor. */
@OnlyIn(Dist.CLIENT)
public final class ClientHooks {
	private ClientHooks() {
	}

	public static void openChoicePicker(String kind, List<String> optionIds, List<Component> labels) {
		Minecraft.getInstance().setScreen(new ChoicePickerScreen(kind, optionIds, labels));
	}

	/** Recomputes the name shown above a player after their Kami Path title changed. */
	public static void refreshDisplayName(java.util.UUID playerId) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		net.minecraft.world.entity.player.Player player = mc.level.getPlayerByUUID(playerId);
		if (player != null) player.refreshDisplayName();
	}

	/**
	 * Opens the Kami menu, or tells the player they are not on the path yet.
	 *
	 * @param target the player to select, or {@code null} to use whoever is under the crosshair
	 */
	public static void openKamiMenu(@javax.annotation.Nullable net.minecraft.world.entity.player.Player target) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.screen != null) return;
		if (ClientKamiState.rank() < 1) {
			mc.player.displayClientMessage(Component.translatable("gui.kamipath.menu.not_on_path"), true);
			return;
		}
		mc.setScreen(target != null ? new KamiMenuScreen(target) : new KamiMenuScreen());
	}
}
