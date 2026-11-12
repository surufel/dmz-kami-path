package com.kamipath.power;

import com.kamipath.config.KamiConfig;
import com.kamipath.config.KamiServerConfig;
import com.kamipath.dmz.DmzActions;
import com.kamipath.dmz.DmzStats;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

/** Fully restores a targeted player, or every living player close to the Kami when no one is targeted. */
public final class HealOthersPower implements KamiPower {
	public static final String ID = "heal_others";

	@Override
	public String id() {
		return ID;
	}

	@Override
	public int minRank() {
		return 3;
	}

	@Override
	public boolean requiresTitle() {
		return false;
	}

	@Override
	public KamiServerConfig.PowerConfig config(KamiServerConfig config) {
		return config.getHealOthers();
	}

	@Override
	public Component use(ServerPlayer user, PowerContext ctx) {
		KamiServerConfig.PowerConfig config = config(KamiConfig.get());
		if (ctx.target() != null && !DmzStats.isAlive(ctx.target())) {
			return Component.translatable("power.kamipath.target_dead");
		}
		if (!DmzActions.spendKi(user, config.getKiCostPercent() / 100.0)) {
			return Component.translatable("power.kamipath.no_ki");
		}
		if (ctx.target() != null) {
			heal(user, ctx.target());
			return null;
		}
		AABB area = user.getBoundingBox().inflate(config.getAreaRadius());
		for (ServerPlayer nearby : user.serverLevel().getEntitiesOfClass(ServerPlayer.class, area)) {
			if (nearby != user && DmzStats.isAlive(nearby)) heal(user, nearby);
		}
		// The Kami pays ki for this, so they only mend their own body, not their ki.
		user.setHealth(user.getMaxHealth());
		return null;
	}

	private static void heal(ServerPlayer user, ServerPlayer target) {
		DmzActions.fullRestore(target);
		target.sendSystemMessage(Component.translatable("power.kamipath.heal_others.received", user.getDisplayName()));
	}
}
