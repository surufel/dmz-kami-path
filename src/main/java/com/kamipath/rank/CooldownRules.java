package com.kamipath.rank;

/** Power cooldowns are real-time timestamps (epoch millis), so they keep running while a player is offline. */
public final class CooldownRules {
	private CooldownRules() {
	}

	public static boolean isReady(long readyAtMs, long nowMs) {
		return nowMs >= readyAtMs;
	}

	public static long readyAt(long nowMs, long seconds) {
		return nowMs + Math.max(0L, seconds) * 1000L;
	}

	/** Whole seconds left, rounded up; never negative. */
	public static long remainingSeconds(long readyAtMs, long nowMs) {
		long remainingMs = readyAtMs - nowMs;
		return remainingMs <= 0 ? 0L : (remainingMs + 999L) / 1000L;
	}
}
