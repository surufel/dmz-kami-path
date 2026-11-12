package com.kamipath.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MeditateRulesTest {
	@Test
	void countsWhileStill() {
		assertEquals(11, MeditateRules.nextProgress(10, true, 0.2, false, true));
	}

	@Test
	void resetsOnMove() {
		assertEquals(0, MeditateRules.nextProgress(10, true, 1.5, false, true));
	}

	@Test
	void resetsOnDamage() {
		assertEquals(0, MeditateRules.nextProgress(10, true, 0.0, true, true));
	}

	@Test
	void pausesOutsideLookout() {
		assertEquals(10, MeditateRules.nextProgress(10, true, 0.0, false, false));
	}

	@Test
	void pausesWhenStanding() {
		assertEquals(10, MeditateRules.nextProgress(10, false, 0.0, false, true));
	}
}
