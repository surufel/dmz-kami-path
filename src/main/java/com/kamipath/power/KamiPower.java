package com.kamipath.power;

import com.kamipath.config.KamiServerConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** One Kami power. Gating (rank, title, alive, purity, cooldown, target range) is done by UsePowerC2S. */
public interface KamiPower {
	String id();

	int minRank();

	boolean requiresTitle();

	KamiServerConfig.PowerConfig config(KamiServerConfig config);

	/**
	 * Performs the power.
	 *
	 * @return {@code null} on success (the cooldown then starts), or the reason it did nothing (no cooldown).
	 */
	Component use(ServerPlayer user, PowerContext ctx);
}
