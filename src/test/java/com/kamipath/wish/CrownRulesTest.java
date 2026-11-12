package com.kamipath.wish;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CrownRulesTest {
	@Test
	void fillsOnlyHolesInsideTheCrown() {
		assertTrue(CrownRules.shouldFill(3));
		assertTrue(CrownRules.shouldFill(6));
	}

	@Test
	void leavesTheAirAroundHealthyTrunksAlone() {
		// Air beside a trunk just under the canopy touches at most the leaf above it (and maybe one beside).
		assertFalse(CrownRules.shouldFill(0));
		assertFalse(CrownRules.shouldFill(1));
		assertFalse(CrownRules.shouldFill(2));
	}
}
