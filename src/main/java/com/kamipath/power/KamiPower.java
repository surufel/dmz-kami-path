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

	/** The cooldown started by a successful use. Powers whose cooldown depends on the user override this. */
	default long cooldownSeconds(ServerPlayer user, KamiServerConfig config) {
		return config(config).getCooldownSeconds();
	}

	/**
	 * Called before any gate. A power that is currently switched on for this player switches itself off
	 * here and returns {@code true}; nothing else happens then (no cooldown, no checks).
	 */
	default boolean switchOff(ServerPlayer user) {
		return false;
	}

	/**
	 * Performs the power.
	 *
	 * @return {@code null} on success (the cooldown then starts), or the reason it did nothing (no cooldown).
	 */
	Component use(ServerPlayer user, PowerContext ctx);
}
