package com.kamipath.quest;

import com.dragonminez.common.quest.QuestObjective;

/** Defeat hostile mobs while blinded, sensing them by ki alone. Progress is driven by KamiObjectiveTracker. */
public final class SenseKiObjective extends QuestObjective {
	public static final String TYPE = "SENSE_KI";
	private final int count;

	public SenseKiObjective(int count) {
		super(TYPE, Math.max(1, count));
		this.count = Math.max(1, count);
	}

	public int getCount() {
		return count;
	}

	@Override
	public boolean checkProgress(Object... params) {
		return false;
	}
}
