package com.kamipath.power;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.init.MainEffects;
import com.kamipath.config.KamiServerConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;

/** The Kami grants DMZ's own Kami Bless effect (TP multiplier) to a targeted player, or to themselves. */
public final class KamiBlessPower implements KamiPower {
	public static final String ID = "kami_bless";

	@Override
	public String id() {
		return ID;
	}

	@Override
	public int minRank() {
		return 5;
	}

	@Override
	public boolean requiresTitle() {
		return true;
	}

	@Override
	public KamiServerConfig.PowerConfig config(KamiServerConfig config) {
		return config.getKamiBless();
	}

	@Override
	public Component use(ServerPlayer user, PowerContext ctx) {
		ServerPlayer target = ctx.targetOr(user);
		int seconds = ConfigManager.getServerConfig().getGameplay().getKamiBlessDurationSeconds();
		target.addEffect(new MobEffectInstance(MainEffects.KAMI_BLESS.get(), seconds * 20, 0, false, true, true));
		if (target != user) {
			target.sendSystemMessage(Component.translatable("power.kamipath.kami_bless.received", user.getDisplayName()));
		}
		return null;
	}
}
