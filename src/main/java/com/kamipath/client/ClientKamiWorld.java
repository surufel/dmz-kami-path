package com.kamipath.client;

import java.util.List;

/** Client mirror of the world Kami state. Holds plain values only (safe on both sides). */
public final class ClientKamiWorld {
	private static volatile boolean upgradeActive;
	private static volatile int kamiWishCount;
	private static volatile boolean ballsInert;
	private static volatile int kamiStartIndex = -1;
	private static volatile int successionSeconds = 60;
	private static volatile List<String> clothingSets = List.of();

	private ClientKamiWorld() {
	}

	public static void set(boolean upgrade, int wishCount, boolean inert, int startIndex, int successionValidSeconds, List<String> sets) {
		upgradeActive = upgrade;
		kamiWishCount = wishCount;
		ballsInert = inert;
		kamiStartIndex = startIndex;
		successionSeconds = successionValidSeconds;
		clothingSets = List.copyOf(sets);
	}

	public static boolean upgradeActive() {
		return upgradeActive;
	}

	public static int kamiWishCount() {
		return kamiWishCount;
	}

	public static boolean ballsInert() {
		return ballsInert;
	}

	public static int kamiStartIndex() {
		return kamiStartIndex;
	}

	public static int successionSeconds() {
		return successionSeconds;
	}

	public static List<String> clothingSets() {
		return clothingSets;
	}
}
