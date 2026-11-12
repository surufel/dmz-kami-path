package com.kamipath.power;

import java.util.Optional;

import com.kamipath.rank.CooldownRules;

/** Decides whether a power may be used. Pure logic; returns the translation key of the refusal, if any. */
public final class PowerValidator {
	private PowerValidator() {
	}

	public static Optional<String> check(int rank, boolean isKami, boolean alive, boolean impure, long readyAtMs,
										 long nowMs, int minRank, boolean requiresTitle) {
		if (rank < minRank) return Optional.of("power.kamipath.locked_rank");
		if (requiresTitle && !isKami) return Optional.of("power.kamipath.not_kami");
		if (!alive) return Optional.of("power.kamipath.dead");
		if (impure) return Optional.of("power.kamipath.impure");
		if (!CooldownRules.isReady(readyAtMs, nowMs)) return Optional.of("power.kamipath.cooldown");
		return Optional.empty();
	}
}
