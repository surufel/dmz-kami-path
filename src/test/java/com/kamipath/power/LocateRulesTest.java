package com.kamipath.power;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class LocateRulesTest {
	@Test
	void nearestPicksClosest() {
		LocateRules.Pos from = new LocateRules.Pos(0, 64, 0);
		LocateRules.Pos near = new LocateRules.Pos(10, 64, -5);
		LocateRules.Pos far = new LocateRules.Pos(-500, 70, 300);
		assertEquals(Optional.of(near), LocateRules.nearest(from, List.of(far, near)));
	}

	@Test
	void emptyGivesEmpty() {
		assertTrue(LocateRules.nearest(new LocateRules.Pos(0, 0, 0), List.of()).isEmpty());
	}

	@Test
	void bandsMatchThresholds() {
		assertEquals("near", LocateRules.band(63));
		assertEquals("close", LocateRules.band(64));
		assertEquals("close", LocateRules.band(255.9));
		assertEquals("far", LocateRules.band(256));
		assertEquals("very_far", LocateRules.band(1024));
	}
}
