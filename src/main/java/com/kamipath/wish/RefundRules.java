package com.kamipath.wish;

import java.util.List;

/** How many TPs "Restore a Lost Technique" gives back. Pure logic. */
public final class RefundRules {
	private RefundRules() {
	}

	/** The cost of the skill's current level (costs are listed per level, level 1 first). */
	public static int refundFor(List<Integer> costs, int currentLevel) {
		if (costs == null || currentLevel < 1 || currentLevel > costs.size()) return 0;
		Integer cost = costs.get(currentLevel - 1);
		return cost == null ? 0 : Math.max(0, cost);
	}
}
