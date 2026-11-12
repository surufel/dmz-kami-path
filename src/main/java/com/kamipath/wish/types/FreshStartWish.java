package com.kamipath.wish.types;

import com.kamipath.config.KamiConfig;
import com.kamipath.dmz.DmzActions;
import com.kamipath.dmz.DmzStats;
import com.kamipath.wish.KamiWish;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Clears DragonMineZ cooldowns and fully restores every living player near the summoning. */
public final class FreshStartWish extends KamiWish {
	public static final String TYPE = "kamipath:fresh_start";

	public FreshStartWish(String name, String description) {
		super(name, description, TYPE);
	}

	@Override
	protected void grantKami(ServerPlayer player) {
		int radius = KamiConfig.get().getFreshStartRadius();
		for (ServerPlayer nearby : player.serverLevel().getEntitiesOfClass(ServerPlayer.class,
				player.getBoundingBox().inflate(radius))) {
			if (!DmzStats.isAlive(nearby)) continue;
			DmzStats.get(nearby).ifPresent(data -> data.getCooldowns().clearCooldowns());
			DmzActions.fullRestore(nearby);
			nearby.sendSystemMessage(Component.translatable("wish.kamipath.fresh_start.received").withStyle(ChatFormatting.GOLD));
		}
	}
}
