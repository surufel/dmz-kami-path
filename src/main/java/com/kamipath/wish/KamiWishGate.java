package com.kamipath.wish;

/**
 * Rules for Shenron's Kami upgrade. Kami wishes are appended to the END of Shenron's list, so every index
 * at or above {@link #kamiStartIndex()} is a Kami wish and DMZ's own indices never shift.
 */
public final class KamiWishGate {
	public static final String SHENRON = "shenron";
	/** Unlock key of the side quest (after the Frieza Saga) that raises Shenron to two wishes. */
	public static final String TWO_WISHES = "two_wishes";
	/** Unlock key of the side quest (after the Buu Saga) that raises Shenron to three wishes. */
	public static final String THREE_WISHES = "three_wishes";

	private static volatile int kamiStartIndex = -1;

	private KamiWishGate() {
	}

	/** How many wishes the Kami has taught Shenron to grant: 0 (no change), 2 or 3. */
	public static int kamiWishCount(java.util.Set<String> activeUnlocks) {
		if (activeUnlocks.contains(THREE_WISHES)) return 3;
		return activeUnlocks.contains(TWO_WISHES) ? 2 : 0;
	}

	/** Shenron grants the larger of his own count and the Kami's; other dragons are untouched. */
	public static int wishCount(String dragonId, int base, int kamiWishCount) {
		return SHENRON.equals(dragonId) ? Math.max(base, kamiWishCount) : base;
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
