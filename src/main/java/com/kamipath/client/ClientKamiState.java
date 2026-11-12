package com.kamipath.client;

import java.util.Map;

/** Client mirror of the local player's Kami Path data. Holds plain values only (safe on both sides). */
public final class ClientKamiState {
	private static volatile int rank;
	private static volatile boolean kami;
	private static volatile boolean suspended;
	private static volatile int maxWeight;
	private static volatile Map<String, Long> readyAt = Map.of();

	private ClientKamiState() {
	}

	public static void set(int newRank, boolean isKami, boolean isSuspended, int newMaxWeight, Map<String, Long> newReadyAt) {
		rank = newRank;
		kami = isKami;
		suspended = isSuspended;
		maxWeight = newMaxWeight;
		readyAt = Map.copyOf(newReadyAt);
	}

	public static int rank() {
		return rank;
	}

	public static boolean isKami() {
		return kami;
	}

	public static boolean suspended() {
		return suspended;
	}

	public static int maxWeight() {
		return maxWeight;
	}

	public static long readyAt(String powerId) {
		return readyAt.getOrDefault(powerId, 0L);
	}
}
