package com.kamipath.rank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RankRulesTest {
	@Test
	void advancesOneAtATime() {
		assertTrue(RankRules.canAdvanceTo(0, 1));
		assertTrue(RankRules.canAdvanceTo(4, 5));
		assertFalse(RankRules.canAdvanceTo(0, 2));
		assertFalse(RankRules.canAdvanceTo(5, 6));
		assertFalse(RankRules.canAdvanceTo(2, 2));
		assertFalse(RankRules.canAdvanceTo(3, 2));
	}

	@Test
	void titleLossFloorsAtCandidate() {
		assertEquals(4, RankRules.rankAfterTitleLoss(5));
		assertEquals(3, RankRules.rankAfterTitleLoss(3));
		assertEquals(0, RankRules.rankAfterTitleLoss(0));
	}

	@Test
	void clampKeepsRankInRange() {
		assertEquals(0, RankRules.clamp(-3));
		assertEquals(5, RankRules.clamp(9));
		assertEquals(2, RankRules.clamp(2));
	}

	@Test
	void titleShowsKamiOnlyForTheSeatedKami() {
		assertEquals(5, RankRules.titleRank(5, true));
		assertEquals(4, RankRules.titleRank(5, false));
		assertEquals(2, RankRules.titleRank(2, false));
		assertEquals(0, RankRules.titleRank(0, false));
	}

	@Test
	void kamiTitleIsDragonBallYellowAndOtherTitlesAreLightGreen() {
		assertEquals(0xFF9D00, RankRules.titleColor(5));
		assertEquals(0x55FF55, RankRules.titleColor(4));
		assertEquals(0x55FF55, RankRules.titleColor(1));
		assertEquals(0x55FF55, RankRules.NAME_COLOR);
	}

	@Test
	void theKamisWholeNameIsYellowAndOtherTitledNamesAreLightGreen() {
		assertEquals(0xFF9D00, RankRules.nameColor(5));
		assertEquals(0x55FF55, RankRules.nameColor(4));
		assertEquals(0x55FF55, RankRules.nameColor(1));
	}

	@Test
	void onlyNamekiansStayOnThePath() {
		assertEquals(5, RankRules.rankForRace(5, true));
		assertEquals(0, RankRules.rankForRace(5, false));
		assertEquals(0, RankRules.rankForRace(2, false));
		assertEquals(0, RankRules.rankForRace(0, false));
	}
}
