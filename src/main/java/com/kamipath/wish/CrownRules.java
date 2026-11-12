package com.kamipath.wish;

/** When "Restore the Earth" may put a leaf block into an air block of a tree crown. Pure logic. */
public final class CrownRules {
	/** Of the 6 face-adjacent blocks, how many must already be leaves for the air block to count as a hole. */
	public static final int MIN_LEAF_NEIGHBOURS = 3;

	private CrownRules() {
	}

	/**
	 * Only holes inside an existing crown are filled. Open air next to a healthy trunk touches one or two
	 * leaves at most, so it is left alone (no leaf collars around tree trunks).
	 */
	public static boolean shouldFill(int leafNeighbours) {
		return leafNeighbours >= MIN_LEAF_NEIGHBOURS;
	}
}
