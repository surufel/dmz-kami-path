package com.kamipath.wish;

import com.dragonminez.common.init.block.custom.DragonBallBlock;
import com.kamipath.KamiPath;
import com.kamipath.hook.MixinHealth;
import com.kamipath.power.KiLocatePower;
import com.kamipath.seat.KamiSeatService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * While every Kami is dead, Earth's Dragon Balls are inert: using them does nothing (so no summon).
 * Done with a Forge event instead of a mixin, so it survives DMZ refactors of the block class.
 */
@Mod.EventBusSubscriber(modid = KamiPath.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class InertBallsHandler {
	private InertBallsHandler() {
	}

	@SubscribeEvent
	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || !MixinHealth.isEnabled(MixinHealth.INERT_BALLS)) return;
		try {
			if (!(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof DragonBallBlock ball)) return;
			MixinHealth.markApplied(MixinHealth.INERT_BALLS);
			if (!KiLocatePower.EARTH_SET.equals(ball.getBallSetId()) || !KamiSeatService.ballsInert(player.server)) return;
			event.setUseBlock(Event.Result.DENY);
			player.displayClientMessage(Component.translatable("message.kamipath.balls_inert").withStyle(ChatFormatting.GRAY), true);
		} catch (Throwable t) {
			MixinHealth.markFailed(MixinHealth.INERT_BALLS, t);
		}
	}
}
