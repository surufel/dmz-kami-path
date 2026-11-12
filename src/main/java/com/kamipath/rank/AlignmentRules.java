package com.kamipath.rank;

/** Mirrors DMZ's AlignmentBand: GOOD is any alignment above 60. */
public final class AlignmentRules {
	public static final int GOOD_MIN = 61;

	private AlignmentRules() {
	}

	public static boolean isGood(int alignment) {
		return alignment >= GOOD_MIN;
	}
}
