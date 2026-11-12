package com.kamipath.power;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Plans which Dragon Balls the Reunite power takes. Pure logic, generic over the position type. */
public final class ReuniteRules {
	public static final int STARS = 7;

	public record ReunitePlan<P>(Map<Integer, P> take, List<Integer> missing) {
	}

	private ReuniteRules() {
	}

	/** One ball per star 1..7: the first tracked position. Stars with no tracked ball are reported missing. */
	public static <P> ReunitePlan<P> plan(Map<Integer, List<P>> activeByStar) {
		Map<Integer, P> take = new LinkedHashMap<>();
		List<Integer> missing = new ArrayList<>();
		for (int star = 1; star <= STARS; star++) {
			List<P> positions = activeByStar.get(star);
			if (positions == null || positions.isEmpty()) {
				missing.add(star);
			} else {
				take.put(star, positions.get(0));
			}
		}
		return new ReunitePlan<>(take, missing);
	}

	/** The week-long cooldown is only spent when at least one ball was actually found. */
	public static boolean consumesCooldown(ReunitePlan<?> plan) {
		return !plan.take().isEmpty();
	}
}
