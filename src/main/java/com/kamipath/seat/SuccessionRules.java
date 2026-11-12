package com.kamipath.seat;

import com.kamipath.rank.AlignmentRules;
import com.kamipath.rank.RankRules;

/** Who may receive the Kami title from a reigning Kami. Pure logic. */
public final class SuccessionRules {
	public static final int MIN_LEVEL = 5000;

	private SuccessionRules() {
	}

	public static boolean isEligibleTarget(String race, int rank, int level, int alignment) {
		return "namekian".equalsIgnoreCase(race)
				&& rank == RankRules.CANDIDATE
				&& level >= MIN_LEVEL
				&& AlignmentRules.isGood(alignment);
	}

	public static boolean offerStillValid(long offeredAtMs, long nowMs, int validSeconds) {
		return nowMs - offeredAtMs <= validSeconds * 1000L;
	}
}
