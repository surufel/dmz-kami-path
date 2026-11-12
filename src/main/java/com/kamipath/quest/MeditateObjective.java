package com.kamipath.quest;

import com.dragonminez.common.quest.QuestObjective;

/** Stay crouched and still inside Kami's Lookout for a number of seconds. Progress is driven by KamiObjectiveTracker. */
public final class MeditateObjective extends QuestObjective {
	public static final String TYPE = "MEDITATE";
	private final int seconds;

	public MeditateObjective(int seconds) {
		super(TYPE, Math.max(1, seconds));
		this.seconds = Math.max(1, seconds);
	}

	public int getSeconds() {
		return seconds;
	}

	@Override
	public boolean checkProgress(Object... params) {
		return false;
	}
}
