package com.kamipath.mixin.client;

import com.dragonminez.client.gui.character.util.BaseMenuScreen;
import com.dragonminez.client.gui.character.util.ScaledScreen;
import com.kamipath.client.ClientKamiState;
import com.kamipath.client.KamiMenuScreen;
import com.kamipath.hook.MixinHealth;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds a 7th navigation button to DMZ's in-game menu that opens the Kami tab (rank 2 and above). */
@Mixin(value = BaseMenuScreen.class, remap = false)
public abstract class BaseMenuScreenMixin extends ScaledScreen {
	protected BaseMenuScreenMixin(Component title) {
		super(title);
	}

	@Shadow
	protected abstract void switchMenu(Screen nextScreen);

	@Inject(method = "initNavigationButtons", at = @At("TAIL"), remap = false)
	private void kamipath$addKamiTab(CallbackInfo ci) {
		MixinHealth.markApplied(MixinHealth.MENU_BUTTON);
		if (ClientKamiState.rank() < 2) return;
		int x = getUiWidth() / 2 + 130;
		int y = getUiHeight() - 30;
		this.addRenderableWidget(Button.builder(Component.literal("K"),
						button -> switchMenu(new KamiMenuScreen()))
				.bounds(x, y, 20, 20)
				.tooltip(Tooltip.create(Component.translatable("gui.kamipath.menu.title")))
				.build());
	}
}
