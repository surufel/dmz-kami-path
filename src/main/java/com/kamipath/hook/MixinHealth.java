package com.kamipath.hook;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.kamipath.KamiPath;

/**
 * Tracks which DMZ-internal hooks are working. Every mixin is {@code required: false}; when a hook is
 * missing or throws, the dependent feature is disabled and logged instead of crashing the game.
 */
public final class MixinHealth {
	public static final String WISH_TYPES = "wish_types";
	public static final String WISH_LIST = "wish_list";
	public static final String WISH_COUNT = "wish_count";
	public static final String WISH_GATE = "wish_gate";
	public static final String INERT_BALLS = "inert_balls";
	public static final String QUEST_PROGRESS = "quest_progress";
	public static final String BALL_PLACEMENT = "ball_placement";
	public static final String MENU_BUTTON = "menu_button";
	public static final String QUEST_TREE = "quest_tree";

	public static final List<String> SERVER_FEATURES =
			List.of(WISH_TYPES, WISH_LIST, WISH_COUNT, WISH_GATE, INERT_BALLS, QUEST_PROGRESS, BALL_PLACEMENT);

	private static final Set<String> APPLIED = ConcurrentHashMap.newKeySet();
	private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

	private MixinHealth() {
	}

	public static void markApplied(String feature) {
		APPLIED.add(feature);
	}

	/** Disables a feature after a runtime failure; logs once. */
	public static void markFailed(String feature, Throwable cause) {
		if (FAILED.add(feature)) {
			KamiPath.LOGGER.error("Kami Path feature '{}' disabled: its DragonMineZ hook failed", feature, cause);
		}
	}

	public static boolean isApplied(String feature) {
		return APPLIED.contains(feature) && !FAILED.contains(feature);
	}

	/** A feature is usable unless it has failed. Use {@link #isApplied} when proof of the hook is required. */
	public static boolean isEnabled(String feature) {
		return !FAILED.contains(feature);
	}

	public static void report() {
		for (String feature : SERVER_FEATURES) {
			if (isApplied(feature)) {
				KamiPath.LOGGER.info("Kami Path hook '{}': enabled", feature);
			} else {
				KamiPath.LOGGER.error("Kami Path hook '{}': NOT applied - the dependent feature is disabled "
						+ "(DragonMineZ internals may have changed)", feature);
			}
		}
	}
}
