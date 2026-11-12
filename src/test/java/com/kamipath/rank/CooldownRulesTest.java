package com.kamipath.rank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CooldownRulesTest {
	@Test
	void readyAfterDuration() {
		assertEquals(601000L, CooldownRules.readyAt(1000L, 600L));
		assertFalse(CooldownRules.isReady(601000L, 600999L));
		assertTrue(CooldownRules.isReady(601000L, 601000L));
		assertEquals(600L, CooldownRules.remainingSeconds(601000L, 1000L));
	}

	@Test
	void remainingNeverNegativeAndRoundsUp() {
		assertEquals(0L, CooldownRules.remainingSeconds(1000L, 5000L));
		assertEquals(1L, CooldownRules.remainingSeconds(1001L, 1000L));
	}

	@Test
	void neverUsedPowerIsReady() {
		assertTrue(CooldownRules.isReady(0L, 1L));
	}
}
