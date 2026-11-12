package com.kamipath.power;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Plans which Dragon Balls the Reunite power takes. Pure logic, generic over the position type. */
public final class ReuniteRules {
	public static final int STARS = 7;

	/**
	 * @param take    star -> the placed ball to take
	 * @param awaken  star -> spots where DragonMineZ still has to place the ball (its chunk was never loaded)
	 * @param missing stars with no ball in the world at all
	 */
	public record ReunitePlan<P>(Map<Integer, P> take, Map<Integer, List<P>> awaken, List<Integer> missing) {
	}

	private ReuniteRules() {
	}

	/**
	 * One ball per star 1..7. A placed ball is taken (the first tracked position). A star whose ball is only
	 * assigned a spot, not placed yet, has to be awakened first. Stars with neither are reported missing.
	 */
	public static <P> ReunitePlan<P> plan(Map<Integer, List<P>> placedByStar, Map<Integer, List<P>> unplacedByStar) {
		Map<Integer, P> take = new LinkedHashMap<>();
		Map<Integer, List<P>> awaken = new LinkedHashMap<>();
		List<Integer> missing = new ArrayList<>();
		for (int star = 1; star <= STARS; star++) {
			List<P> placed = placedByStar.get(star);
			List<P> unplaced = unplacedByStar.get(star);
			if (placed != null && !placed.isEmpty()) {
				take.put(star, placed.get(0));
			} else if (unplaced != null && !unplaced.isEmpty()) {
				awaken.put(star, List.copyOf(unplaced));
			} else {
				missing.add(star);
			}
		}
		return new ReunitePlan<>(take, awaken, missing);
	}

	/** The cooldown is only spent when at least one ball can be reached. */
	public static boolean consumesCooldown(ReunitePlan<?> plan) {
		return !plan.take().isEmpty() || !plan.awaken().isEmpty();
	}

	/** Calling the whole set at once costs the Kami all of their ki; a partial call costs nothing extra. */
	public static boolean drainsKi(int ballsGathered) {
		return ballsGathered >= STARS;
	}
}
