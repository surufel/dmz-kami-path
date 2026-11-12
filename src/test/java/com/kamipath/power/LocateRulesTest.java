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

	@Test
	void radarPutsWhatIsAheadAtTheTop() {
		// Yaw 0 faces south (+z): a ball 75 blocks south, on a 150-block radar with a 40px radius.
		assertEquals(new LocateRules.RadarDot(0, -20, true), LocateRules.radarDot(0, 75, 0f, 150, 40));
	}

	@Test
	void radarPutsWhatIsToTheRightOnTheRight() {
		// Facing south, west (-x) is to the right of the player.
		assertEquals(new LocateRules.RadarDot(20, 0, true), LocateRules.radarDot(-75, 0, 0f, 150, 40));
		// Facing west (yaw 90), north (-z) is to the right.
		assertEquals(new LocateRules.RadarDot(20, 0, true), LocateRules.radarDot(0, -75, 90f, 150, 40));
	}

	@Test
	void radarPinsDistantBallsToTheEdge() {
		assertEquals(new LocateRules.RadarDot(0, -40, false), LocateRules.radarDot(0, 9000, 0f, 150, 40));
	}

	@Test
	void rankTimingFallsBackToTheNearestLowerRank() {
		java.util.Map<Integer, LocateRules.RankTiming> timings = java.util.Map.of(
				2, new LocateRules.RankTiming(60, 600), 4, new LocateRules.RankTiming(120, 300));
		assertEquals(new LocateRules.RankTiming(60, 600), LocateRules.timingFor(2, timings));
		assertEquals(new LocateRules.RankTiming(60, 600), LocateRules.timingFor(3, timings));
		assertEquals(new LocateRules.RankTiming(120, 300), LocateRules.timingFor(5, timings));
		assertEquals(new LocateRules.RankTiming(0, 0), LocateRules.timingFor(1, timings));
	}
}
