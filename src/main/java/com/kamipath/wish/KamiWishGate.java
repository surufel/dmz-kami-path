package com.kamipath.wish;

/**
 * Rules for Shenron's Kami upgrade. Kami wishes are appended to the END of Shenron's list, so every index
 * at or above {@link #kamiStartIndex()} is a Kami wish and DMZ's own indices never shift.
 */
public final class KamiWishGate {
	public static final String SHENRON = "shenron";
	public static final int KAMI_WISH_COUNT = 3;

	private static volatile int kamiStartIndex = -1;

	private KamiWishGate() {
	}

	public static int wishCount(String dragonId, int base, boolean upgradeActive) {
		return upgradeActive && SHENRON.equals(dragonId) ? Math.max(base, KAMI_WISH_COUNT) : base;
	}

	/** A negative start index means "no Kami wishes loaded": nothing is gated. */
	public static boolean isAllowed(int index, int startIndex, boolean upgradeActive) {
		return startIndex < 0 || index < startIndex || upgradeActive;
	}

	public static int kamiStartIndex() {
		return kamiStartIndex;
	}

	/** Recomputed on every wish (re)load from the size of DMZ's own Shenron list. */
	public static void setKamiStartIndex(int index) {
		kamiStartIndex = index;
	}
}
