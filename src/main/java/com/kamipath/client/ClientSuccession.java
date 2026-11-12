package com.kamipath.client;

/** Client mirror of a pending succession offer. Plain values only (safe on both sides). */
public final class ClientSuccession {
	private static volatile String offeredBy = "";
	private static volatile long offeredAtMs;

	private ClientSuccession() {
	}

	public static void offered(String kamiName, long nowMs) {
		offeredBy = kamiName;
		offeredAtMs = nowMs;
	}

	public static void clear() {
		offeredBy = "";
		offeredAtMs = 0L;
	}

	public static String offeredBy() {
		return offeredBy;
	}

	public static boolean hasOffer(long nowMs, int validSeconds) {
		return !offeredBy.isEmpty() && nowMs - offeredAtMs <= validSeconds * 1000L;
	}
}
