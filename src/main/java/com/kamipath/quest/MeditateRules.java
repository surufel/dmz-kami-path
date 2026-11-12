package com.kamipath.quest;

/** Progress rule for the MEDITATE objective, evaluated once per second. Pure logic. */
public final class MeditateRules {
	public static final double MAX_DRIFT_BLOCKS = 1.0;

	private MeditateRules() {
	}

	public static int nextProgress(int progressSeconds, boolean crouching, double movedBlocks, boolean tookDamage,
								   boolean inLookout) {
		if (tookDamage || movedBlocks > MAX_DRIFT_BLOCKS) return 0;
		if (crouching && inLookout) return progressSeconds + 1;
		return progressSeconds;
	}
}
