package com.kamipath.power;

import com.kamipath.config.KamiConfig;
import com.kamipath.config.KamiServerConfig;
import com.kamipath.rank.KamiCapability;
import com.kamipath.seat.KamiSeatService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Senses Earth's Dragon Balls without a radar. The Kami switches it on and off and sees every ball on a
 * radar; lower ranks get a pointer to the nearest ball for a while, then wait out a cooldown.
 */
public final class KiLocatePower implements KamiPower {
	public static final String ID = "ki_locate";
	public static final String EARTH_SET = "earth";

	@Override
	public String id() {
		return ID;
	}

	@Override
	public int minRank() {
		return 2;
	}

	@Override
	public boolean requiresTitle() {
		return false;
	}

	@Override
	public KamiServerConfig.PowerConfig config(KamiServerConfig config) {
		return KamiServerConfig.PowerConfig.none();
	}

	@Override
	public long cooldownSeconds(ServerPlayer user, KamiServerConfig config) {
		KamiServerConfig.KiLocateConfig locate = config.getKiLocate();
		if (KamiSeatService.isKami(user.server, user.getUUID())) return locate.getKamiCooldownSeconds();
		return locate.timingFor(KamiCapability.rank(user)).cooldownSeconds();
	}

	@Override
	public boolean switchOff(ServerPlayer user) {
		if (!KiLocateService.isRadarOn(user.getUUID())) return false;
		KiLocateService.stop(user);
		user.displayClientMessage(Component.translatable("power.kamipath.ki_locate.off").withStyle(ChatFormatting.GRAY), true);
		return true;
	}

	@Override
	public Component use(ServerPlayer user, PowerContext ctx) {
		if (user.level().dimension() != Level.OVERWORLD) {
			return Component.translatable("power.kamipath.wrong_dimension");
		}
		KamiServerConfig.KiLocateConfig locate = KamiConfig.get().getKiLocate();
		if (KamiSeatService.isKami(user.server, user.getUUID())) {
			KiLocateService.start(user, true, Long.MAX_VALUE);
			return null;
		}
		if (KiLocateService.ballsNear(user).isEmpty()) return Component.translatable("power.kamipath.no_balls");
		int seconds = locate.timingFor(KamiCapability.rank(user)).durationSeconds();
		if (seconds <= 0) return Component.translatable("power.kamipath.locked_rank");
		KiLocateService.start(user, false, System.currentTimeMillis() + seconds * 1000L);
		return null;
	}
}
