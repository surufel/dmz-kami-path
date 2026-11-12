package com.kamipath.mixin;

import com.dragonminez.common.dragonball.DragonDefinition;
import com.kamipath.hook.MixinHealth;
import com.kamipath.seat.KamiWorldFlags;
import com.kamipath.wish.KamiWishGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shenron grants 3 wishes while a living, pure Kami who has earned the third wish holds the seat. */
@Mixin(value = DragonDefinition.class, remap = false)
public abstract class DragonDefinitionMixin {
	@Shadow(remap = false)
	public abstract String getId();

	@Inject(method = "getWishCount", at = @At("RETURN"), cancellable = true, remap = false)
	private void kamipath$wishCount(CallbackInfoReturnable<Integer> cir) {
		MixinHealth.markApplied(MixinHealth.WISH_COUNT);
		int base = cir.getReturnValue();
		int upgraded = KamiWishGate.wishCount(getId(), base, KamiWorldFlags.kamiWishCount());
		if (upgraded != base) cir.setReturnValue(upgraded);
	}
}
