package com.kamipath.client;

/** Client mirror of the active Ki Locate target. Plain values only (safe on both sides). */
public final class ClientKiLocate {
	private static volatile int x;
	private static volatile int y;
	private static volatile int z;
	private static volatile long expiresAtMs;

	private ClientKiLocate() {
	}

	public static void set(int targetX, int targetY, int targetZ, long expiresAt) {
		x = targetX;
		y = targetY;
		z = targetZ;
		expiresAtMs = expiresAt;
	}

	public static boolean active(long nowMs) {
		return nowMs < expiresAtMs;
	}

	public static int x() {
		return x;
	}

	public static int y() {
		return y;
	}

	public static int z() {
		return z;
	}

	public static long secondsLeft(long nowMs) {
		return Math.max(0L, (expiresAtMs - nowMs + 999L) / 1000L);
	}
}
