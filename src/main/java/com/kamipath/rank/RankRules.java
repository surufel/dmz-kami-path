package com.kamipath.rank;

/** Kami Path ranks: 0 none, 1 Pilgrim, 2 Popo's Apprentice, 3 Kami's Disciple, 4 Guardian Candidate, 5 Kami. */
public final class RankRules {
	public static final int NONE = 0;
	public static final int CANDIDATE = 4;
	public static final int MAX = 5;

	private RankRules() {
	}

	/** Ranks are earned one step at a time and never skipped. */
	public static boolean canAdvanceTo(int current, int target) {
		return target == current + 1 && target <= MAX;
	}

	/** Losing the title never drops a player below Guardian Candidate. */
	public static int rankAfterTitleLoss(int current) {
		return Math.min(current, CANDIDATE);
	}

	public static int clamp(int rank) {
		return Math.max(NONE, Math.min(MAX, rank));
	}

	/** The rank shown after a player name: Kami only for a seated Kami, otherwise at most Candidate. */
	public static int titleRank(int rank, boolean isKami) {
		return isKami ? MAX : Math.min(clamp(rank), CANDIDATE);
	}
}
