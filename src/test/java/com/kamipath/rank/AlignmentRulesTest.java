package com.kamipath.rank;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AlignmentRulesTest {
	@Test
	void goodIsAboveSixty() {
		assertTrue(AlignmentRules.isGood(61));
		assertTrue(AlignmentRules.isGood(100));
		assertFalse(AlignmentRules.isGood(60));
		assertFalse(AlignmentRules.isGood(0));
	}
}
