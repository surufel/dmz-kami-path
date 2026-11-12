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
}
