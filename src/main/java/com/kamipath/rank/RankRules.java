package com.kamipath.rank;

/** Kami Path ranks: 0 none, 1 Pilgrim, 2 Popo's Apprentice, 3 Kami's Disciple, 4 Guardian Candidate, 5 Kami. */
public final class RankRules {
	public static final int NONE = 0;
	public static final int CANDIDATE = 4;
	public static final int MAX = 5;
	/** Light green: the colour of a titled player's name and title below Kami. */
	public static final int NAME_COLOR = 0x55FF55;
	/** The orange-yellow of Earth's Dragon Balls: the colour of the Kami's whole name and title. */
	public static final int KAMI_TITLE_COLOR = 0xFF9D00;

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

	/** The colour (0xRRGGBB) of the title shown after a name. */
	public static int titleColor(int titleRank) {
		return titleRank >= MAX ? KAMI_TITLE_COLOR : NAME_COLOR;
	}

	/** The colour (0xRRGGBB) of a titled player's name: the Kami's whole name is Dragon Ball yellow. */
	public static int nameColor(int titleRank) {
		return titleRank >= MAX ? KAMI_TITLE_COLOR : NAME_COLOR;
	}

	/** The path belongs to Namekians: any other race is off it entirely, whatever rank was reached. */
	public static int rankForRace(int rank, boolean namekian) {
		return namekian ? clamp(rank) : NONE;
	}
}
