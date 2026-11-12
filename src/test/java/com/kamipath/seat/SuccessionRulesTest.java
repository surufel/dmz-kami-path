package com.kamipath.seat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SuccessionRulesTest {
	@Test
	void eligibleTarget() {
		assertTrue(SuccessionRules.isEligibleTarget("namekian", 4, 5000, 61));
		assertTrue(SuccessionRules.isEligibleTarget("Namekian", 4, 9000, 100));
	}

	@Test
	void cancelledWhenTargetIneligible() {
		assertFalse(SuccessionRules.isEligibleTarget("namekian", 3, 5000, 61));
		assertFalse(SuccessionRules.isEligibleTarget("namekian", 4, 4999, 61));
		assertFalse(SuccessionRules.isEligibleTarget("namekian", 4, 5000, 60));
		assertFalse(SuccessionRules.isEligibleTarget("human", 4, 5000, 61));
		assertFalse(SuccessionRules.isEligibleTarget(null, 4, 5000, 61));
		assertFalse(SuccessionRules.isEligibleTarget("namekian", 5, 5000, 61));
	}

	@Test
	void offerExpires() {
		assertTrue(SuccessionRules.offerStillValid(1000L, 1000L + 60_000L, 60));
		assertFalse(SuccessionRules.offerStillValid(1000L, 1000L + 60_001L, 60));
	}
}
