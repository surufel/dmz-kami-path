package com.kamipath.power;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ReuniteRulesTest {
	@Test
	void takesOnePerStar() {
		Map<Integer, List<String>> active = new HashMap<>();
		for (int star = 1; star <= 7; star++) active.put(star, List.of("p" + star + "a", "p" + star + "b"));
		ReuniteRules.ReunitePlan<String> plan = ReuniteRules.plan(active, Map.of());
		assertEquals(7, plan.take().size());
		assertEquals("p4a", plan.take().get(4));
		assertTrue(plan.missing().isEmpty());
		assertTrue(ReuniteRules.consumesCooldown(plan));
	}

	@Test
	void missingStarsReported() {
		Map<Integer, List<String>> active = new HashMap<>();
		for (int star : new int[]{1, 2, 4, 5, 7}) active.put(star, List.of("p" + star));
		active.put(6, List.of());
		ReuniteRules.ReunitePlan<String> plan = ReuniteRules.plan(active, Map.of());
		assertEquals(List.of(3, 6), plan.missing());
		assertEquals(5, plan.take().size());
	}

	@Test
	void noBallsNoCooldown() {
		ReuniteRules.ReunitePlan<String> plan = ReuniteRules.plan(Map.of(), Map.of());
		assertTrue(plan.take().isEmpty());
		assertEquals(List.of(1, 2, 3, 4, 5, 6, 7), plan.missing());
		assertFalse(ReuniteRules.consumesCooldown(plan));
	}

	@Test
	void ignoresStarsOutsideOneToSeven() {
		ReuniteRules.ReunitePlan<String> plan = ReuniteRules.plan(Map.of(8, List.of("x"), 0, List.of("y")), Map.of(9, List.of("z")));
		assertTrue(plan.take().isEmpty());
	}

	@Test
	void ballsNotYetPlacedInTheWorldAreAwakened() {
		Map<Integer, List<String>> active = Map.of(1, List.of("a1"), 2, List.of("a2"));
		Map<Integer, List<String>> pending = Map.of(2, List.of("ignored"), 3, List.of("p3a", "p3b"), 5, List.of("p5"));
		ReuniteRules.ReunitePlan<String> plan = ReuniteRules.plan(active, pending);
		assertEquals(Map.of(1, "a1", 2, "a2"), plan.take());
		assertEquals(Map.of(3, List.of("p3a", "p3b"), 5, List.of("p5")), plan.awaken());
		assertEquals(List.of(4, 6, 7), plan.missing());
	}

	@Test
	void onlyAwakenedBallsStillCountAsFound() {
		ReuniteRules.ReunitePlan<String> plan = ReuniteRules.plan(Map.of(), Map.of(1, List.of("p1")));
		assertTrue(ReuniteRules.consumesCooldown(plan));
	}

	@Test
	void gatheringAllSevenDrainsTheKamisKi() {
		assertTrue(ReuniteRules.drainsKi(7));
		assertFalse(ReuniteRules.drainsKi(6));
		assertFalse(ReuniteRules.drainsKi(0));
	}
}
