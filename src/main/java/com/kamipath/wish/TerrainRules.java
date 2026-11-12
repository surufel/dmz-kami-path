package com.kamipath.wish;

/** Decides which blocks the Restore the Earth wish puts back in one column. Pure logic. */
public final class TerrainRules {
	/** How far below its original height a sampled column must be before its chunk is rebuilt for comparison. */
	private static final int DAMAGE_THRESHOLD = 2;

	private TerrainRules() {
	}

	/**
	 * The blocks to put back in a column, as {from, to} (inclusive), or {@code null} for none.
	 * Only the gap between the present ground and the original surface is filled, so whatever stands
	 * at or above the original surface (buildings, trees) is never touched and closed caves stay open.
	 *
	 * @param firstFreeY     the first free block above the present ground
	 * @param originalTopY   the highest block of the land as the world generator made it
	 */
	public static int[] fillSpan(int firstFreeY, int originalTopY) {
		return firstFreeY > originalTopY ? null : new int[]{firstFreeY, originalTopY};
	}

	/** Whether a sampled column is far enough below its original height to be worth rebuilding its chunk. */
	public static boolean looksDamaged(int firstFreeY, int originalTopY) {
		return originalTopY - firstFreeY + 1 >= DAMAGE_THRESHOLD + 1;
	}
}
