package com.kamipath.mixin.client;

import com.dragonminez.client.gui.buttons.CustomTextureButton;
import com.dragonminez.client.gui.character.util.BaseMenuScreen;
import com.dragonminez.client.gui.character.util.ScaledScreen;
import com.dragonminez.common.init.MainSounds;
import com.kamipath.KamiPath;
import com.kamipath.client.ClientKamiState;
import com.kamipath.client.KamiMenuScreen;
import com.kamipath.hook.MixinHealth;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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

	/** A 256x256 sheet like DMZ's menubuttons.png: the button at (0,0), its hovered look at (0,20). */
	private static final ResourceLocation KAMI_BUTTON = KamiPath.id("textures/gui/menu_button.png");

	@Shadow
	protected abstract void switchMenu(Screen nextScreen);

	@Inject(method = "initNavigationButtons", at = @At("TAIL"), remap = false)
	private void kamipath$addKamiTab(CallbackInfo ci) {
		MixinHealth.markApplied(MixinHealth.MENU_BUTTON);
		if (ClientKamiState.rank() < 2) return;
		// The same kind of button as DMZ's six, one step further right, with the Kami Staff on it.
		CustomTextureButton button = new CustomTextureButton.Builder()
				.position(getUiWidth() / 2 + 130, getUiHeight() - 30)
				.size(20, 20)
				.texture(KAMI_BUTTON)
				.textureSize(20, 20)
				.textureCoords(0, 0, 0, 20)
				.onPress(pressed -> switchMenu(new KamiMenuScreen()))
				.sound(MainSounds.UI_MENU_SWITCH.get())
				.build();
		button.setTooltip(Tooltip.create(Component.translatable("gui.kamipath.menu.title")));
		this.addRenderableWidget(button);
	}
}
