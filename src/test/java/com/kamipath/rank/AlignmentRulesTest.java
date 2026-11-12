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

	@Test
	void evilIsFortyAndBelow() {
		assertTrue(AlignmentRules.isEvil(40));
		assertTrue(AlignmentRules.isEvil(0));
		assertFalse(AlignmentRules.isEvil(41));
	}

	@Test
	void groupsSplitPlayersIntoGoodOrNeutralAndEvil() {
		assertTrue(AlignmentRules.inGroup("good_neutral", 41));
		assertTrue(AlignmentRules.inGroup("good_neutral", 100));
		assertFalse(AlignmentRules.inGroup("good_neutral", 40));
		assertTrue(AlignmentRules.inGroup("evil", 40));
		assertFalse(AlignmentRules.inGroup("evil", 41));
	}

	@Test
	void unknownGroupMatchesEveryone() {
		assertTrue(AlignmentRules.inGroup(null, 0));
		assertTrue(AlignmentRules.inGroup("all", 100));
		assertTrue(AlignmentRules.inGroup("typo", 50));
	}
}
