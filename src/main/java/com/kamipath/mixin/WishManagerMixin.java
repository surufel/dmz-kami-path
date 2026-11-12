package com.kamipath.mixin;

import com.dragonminez.common.wish.WishManager;
import com.kamipath.wish.KamiWishLoader;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Re-appends the Kami wishes every time DMZ (re)loads its wish files. */
@Mixin(value = WishManager.class, remap = false)
public abstract class WishManagerMixin {
	@Inject(method = "loadWishes", at = @At("TAIL"), remap = false)
	private static void kamipath$afterLoadWishes(MinecraftServer server, CallbackInfo ci) {
		KamiWishLoader.onDmzWishesLoaded(server);
	}
}
