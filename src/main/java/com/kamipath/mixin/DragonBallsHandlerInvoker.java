package com.kamipath.mixin;

import com.dragonminez.common.dragonball.DragonBallSetDefinition;
import com.dragonminez.server.events.DragonBallsHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes DMZ's own routine that places a Dragon Ball at the spot it was assigned. DMZ only runs it once
 * the ball's chunk loads, so far-away balls exist as a spot on the radar but not as a block yet.
 */
@Mixin(value = DragonBallsHandler.class, remap = false)
public interface DragonBallsHandlerInvoker {
	@Invoker(value = "generateBallSafely", remap = false)
	static void kamipath$generateBallSafely(ServerLevel level, DragonBallSetDefinition definition, int star, BlockPos targetXZ) {
		throw new AssertionError("mixin not applied");
	}
}
