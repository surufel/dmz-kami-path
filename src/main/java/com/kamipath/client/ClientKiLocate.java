package com.kamipath.client;

import java.util.List;

/** Client mirror of the active Ki Locate. Plain values only (safe on both sides). */
public final class ClientKiLocate {
	private static volatile boolean radar;
	private static volatile List<int[]> balls = List.of();
	private static volatile long expiresAtMs;
	private static volatile int radarRange = 150;

	private ClientKiLocate() {
	}

	/** @param newBalls block positions as {@code {x, y, z}} */
	public static void set(boolean isRadar, List<int[]> newBalls, long expiresAt, int range) {
		radar = isRadar;
		balls = List.copyOf(newBalls);
		expiresAtMs = expiresAt;
		radarRange = Math.max(16, range);
	}

	public static void clear() {
		set(false, List.of(), 0L, 150);
	}

	public static boolean active(long nowMs) {
		return nowMs < expiresAtMs;
	}

	/** Whether the Kami radar (rather than the timed pointer) is on. */
	public static boolean radarOn(long nowMs) {
		return radar && active(nowMs);
	}

	public static List<int[]> balls() {
		return balls;
	}

	public static int radarRange() {
		return radarRange;
	}

	public static long secondsLeft(long nowMs) {
		return Math.max(0L, (expiresAtMs - nowMs + 999L) / 1000L);
	}
}
