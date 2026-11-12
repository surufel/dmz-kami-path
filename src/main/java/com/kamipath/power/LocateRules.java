package com.kamipath.power;

import java.util.Comparator;
import java.util.List;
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
}
