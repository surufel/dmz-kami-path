package com.kamipath.wish;

/**
 * Rules for Shenron's Kami upgrade. Kami wishes are appended to the END of Shenron's list, so every index
 * at or above {@link #kamiStartIndex()} is a Kami wish and DMZ's own indices never shift.
 */
public final class KamiWishGate {
	public static final String SHENRON = "shenron";
	public static final int KAMI_WISH_COUNT = 3;
	/** Unlock key of the side quest that raises Shenron to three wishes. */
	public static final String THREE_WISHES = "three_wishes";

	private static volatile int kamiStartIndex = -1;

	private KamiWishGate() {
	}

	public static int wishCount(String dragonId, int base, boolean threeWishesUnlocked) {
		return threeWishesUnlocked && SHENRON.equals(dragonId) ? Math.max(base, KAMI_WISH_COUNT) : base;
	}

	/** A wish with no unlock key is always available; otherwise its key must be in force. */
	public static boolean isUnlocked(String unlockKey, java.util.Set<String> activeUnlocks) {
		return unlockKey == null || unlockKey.isBlank() || activeUnlocks.contains(unlockKey);
	}

	/** A wish with a level requirement of 0 (or less) is open to every level. */
	public static boolean meetsLevel(int levelRequirement, int playerLevel) {
		return levelRequirement <= 0 || playerLevel >= levelRequirement;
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
