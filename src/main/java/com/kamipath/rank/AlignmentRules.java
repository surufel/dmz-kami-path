package com.kamipath.rank;

/** Mirrors DMZ's AlignmentBand: GOOD is above 60, NEUTRAL is 41-60, EVIL is 40 and below. */
public final class AlignmentRules {
	public static final int GOOD_MIN = 61;
	public static final int EVIL_MAX = 40;

	/** Alignment groups a wish can be limited to. Anything else means "everyone". */
	public static final String GROUP_GOOD_NEUTRAL = "good_neutral";
	public static final String GROUP_EVIL = "evil";
	public static final String GROUP_ALL = "all";

	private AlignmentRules() {
	}

	public static boolean isGood(int alignment) {
		return alignment >= GOOD_MIN;
	}

	public static boolean isEvil(int alignment) {
		return alignment <= EVIL_MAX;
	}

	/** Whether an alignment belongs to a group; an unknown or missing group matches everyone. */
	public static boolean inGroup(String group, int alignment) {
		if (GROUP_GOOD_NEUTRAL.equals(group)) return !isEvil(alignment);
		if (GROUP_EVIL.equals(group)) return isEvil(alignment);
		return true;
	}
}
