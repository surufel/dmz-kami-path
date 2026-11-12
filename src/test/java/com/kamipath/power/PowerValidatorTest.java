package com.kamipath.power;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class PowerValidatorTest {
	// check(rank, isKami, alive, impure, readyAt, now, minRank, requiresTitle)
	@Test
	void rankGate() {
		assertEquals(Optional.of("power.kamipath.locked_rank"),
				PowerValidator.check(2, false, true, false, 0, 100, 3, false));
	}

	@Test
	void titleGate() {
		assertEquals(Optional.of("power.kamipath.not_kami"),
				PowerValidator.check(5, false, true, false, 0, 100, 5, true));
	}

	@Test
	void deadBlocked() {
		assertEquals(Optional.of("power.kamipath.dead"),
				PowerValidator.check(3, false, false, false, 0, 100, 3, false));
	}

	@Test
	void impureBlocked() {
		assertEquals(Optional.of("power.kamipath.impure"),
				PowerValidator.check(3, false, true, true, 0, 100, 3, false));
	}

	@Test
	void cooldownBlocked() {
		assertEquals(Optional.of("power.kamipath.cooldown"),
				PowerValidator.check(3, false, true, false, 101, 100, 3, false));
	}

	@Test
	void allowedWhenAllPass() {
		assertTrue(PowerValidator.check(5, true, true, false, 100, 100, 5, true).isEmpty());
		assertTrue(PowerValidator.check(3, false, true, false, 0, 100, 3, false).isEmpty());
	}
}
