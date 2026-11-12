package com.kamipath.mixin.client;

import java.util.ArrayList;
import java.util.List;

import com.dragonminez.client.gui.WishesScreen;
import com.dragonminez.common.wish.Wish;
import com.kamipath.client.ClientKamiWorld;
import com.kamipath.hook.MixinHealth;
import com.kamipath.wish.KamiWishGate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the Kami wishes from Shenron's wish screen while no living, pure Kami holds the seat.
 * They sit at the end of the list, so dropping the tail keeps every remaining index valid.
 * (The server refuses them anyway; this only keeps the menu honest.)
 */
@Mixin(value = WishesScreen.class, remap = false)
public abstract class WishesScreenMixin {
	@Shadow(remap = false)
	@Final
	@Mutable
	private List<Wish> availableWishes;

	@Inject(method = "<init>", at = @At("TAIL"), remap = false)
	private void kamipath$hideKamiWishes(int dragonEntityId, String dragonType, int wishCount, CallbackInfo ci) {
		MixinHealth.markApplied(MixinHealth.WISH_GATE);
		int start = ClientKamiWorld.kamiStartIndex();
		if (!KamiWishGate.SHENRON.equals(dragonType) || start < 0 || ClientKamiWorld.upgradeActive()) return;
		if (availableWishes != null && availableWishes.size() > start) {
			availableWishes = new ArrayList<>(availableWishes.subList(0, start));
		}
	}
}
