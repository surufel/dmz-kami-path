package com.kamipath.mixin;

import com.dragonminez.common.util.gson.WishTypeAdapterFactory;
import com.dragonminez.common.wish.Wish;
import com.kamipath.wish.KamiWishTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets DMZ resolve {@code kamipath:*} wish types (on both sides, so wish sync works). */
@Mixin(value = WishTypeAdapterFactory.class, remap = false)
public abstract class WishTypeAdapterFactoryMixin {
	@Inject(method = "classForType", at = @At("HEAD"), cancellable = true, remap = false)
	private static void kamipath$classForType(String type, CallbackInfoReturnable<Class<? extends Wish>> cir) {
		Class<? extends Wish> addonType = KamiWishTypes.classFor(type);
		if (addonType != null) cir.setReturnValue(addonType);
	}
}
