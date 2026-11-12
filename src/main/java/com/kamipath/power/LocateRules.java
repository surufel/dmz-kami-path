package com.kamipath.power;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Ki Locate maths. Pure logic with its own position type so it can be tested without Minecraft. */
public final class LocateRules {
	public record Pos(int x, int y, int z) {
		public double distanceSq(Pos other) {
			double dx = x - other.x;
			double dy = y - other.y;
			double dz = z - other.z;
			return dx * dx + dy * dy + dz * dz;
		}
	}

	private LocateRules() {
	}

	public static Optional<Pos> nearest(Pos from, List<Pos> candidates) {
		return candidates.stream().min(Comparator.comparingDouble(from::distanceSq));
	}

	/** Coarse distance band shown on the HUD instead of an exact number. */
	public static String band(double distance) {
		if (distance < 64) return "near";
		if (distance < 256) return "close";
		if (distance < 1024) return "far";
		return "very_far";
	}

	/** How long Ki Locate lasts and how long it then recovers, for one rank. */
	public record RankTiming(int durationSeconds, long cooldownSeconds) {
	}

	/** The timing for a rank: its own entry, else the entry of the nearest lower rank, else nothing. */
	public static RankTiming timingFor(int rank, Map<Integer, RankTiming> timings) {
		RankTiming best = new RankTiming(0, 0);
		int bestRank = Integer.MIN_VALUE;
		for (Map.Entry<Integer, RankTiming> entry : timings.entrySet()) {
			if (entry.getKey() <= rank && entry.getKey() > bestRank && entry.getValue() != null) {
				bestRank = entry.getKey();
				best = entry.getValue();
			}
		}
		return best;
	}

	/** A ball on the radar: pixel offset from the centre (up = where the player faces). */
	public record RadarDot(int x, int y, boolean inRange) {
	}

	/**
	 * Places a ball on a radar that turns with the player. Balls beyond the range sit on the edge.
	 *
	 * @param dx         ball x minus player x
	 * @param dz         ball z minus player z
	 * @param yawDegrees the player yaw (0 = south, 90 = west)
	 * @param range      world distance shown at the edge of the radar
	 * @param radius     radar radius in pixels
	 */
	public static RadarDot radarDot(double dx, double dz, float yawDegrees, double range, int radius) {
		double yaw = Math.toRadians(yawDegrees);
		double forward = -dx * Math.sin(yaw) + dz * Math.cos(yaw);
		double right = -dx * Math.cos(yaw) - dz * Math.sin(yaw);
		double distance = Math.sqrt(dx * dx + dz * dz);
		boolean inRange = distance <= range;
		double scale = inRange ? radius / Math.max(1.0, range) : radius / Math.max(1.0, distance);
		return new RadarDot((int) Math.round(right * scale), (int) Math.round(-forward * scale), inRange);
	}
}
