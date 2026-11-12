package com.kamipath.power;

import java.util.Map;

/** Limits for the Create Weights power. Pure logic. */
public final class WeightRules {
	private WeightRules() {
	}

	/** Heaviest weight a rank may create: a share of DMZ's max requestable weight. 0 means "not allowed". */
	public static int maxFor(int rank, double cap, Map<Integer, Double> shares) {
		Double share = shares.get(rank);
		if (share == null || cap <= 0) return 0;
		return (int) Math.floor(cap * share);
	}

	public static int clamp(int requested, int max) {
		return Math.max(1, Math.min(requested, max));
	}

	/** Fraction of max ki the creation costs: 5% base plus up to 25% more for the heaviest weight. */
	public static double kiCostFraction(int value, int cap) {
		if (cap <= 0) return 0.05;
		double ratio = Math.max(0.0, Math.min(1.0, (double) value / cap));
		return 0.05 + 0.25 * ratio;
	}
}
