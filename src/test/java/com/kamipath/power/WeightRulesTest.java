package com.kamipath.power;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;

class WeightRulesTest {
	private static final Map<Integer, Double> SHARES = Map.of(3, 0.25, 4, 0.60, 5, 1.0);

	@Test
	void maxByRank() {
		assertEquals(25000, WeightRules.maxFor(3, 100000, SHARES));
		assertEquals(60000, WeightRules.maxFor(4, 100000, SHARES));
		assertEquals(100000, WeightRules.maxFor(5, 100000, SHARES));
		assertEquals(0, WeightRules.maxFor(2, 100000, SHARES));
	}

	@Test
	void clampBounds() {
		assertEquals(1, WeightRules.clamp(-5, 25000));
		assertEquals(25000, WeightRules.clamp(999999, 25000));
		assertEquals(300, WeightRules.clamp(300, 25000));
	}

	@Test
	void kiCostScales() {
		assertEquals(0.30, WeightRules.kiCostFraction(100000, 100000), 1e-9);
		assertEquals(0.05, WeightRules.kiCostFraction(0, 100000), 1e-9);
		assertEquals(0.05, WeightRules.kiCostFraction(10, 0), 1e-9);
	}
}
