package com.kamipath.seat;

import java.util.UUID;

/**
 * One Kami. {@code alive} and {@code good} are the last known state, so an offline Kami still counts.
 * {@code suspendedAtGameTime} is the Overworld game time the title was suspended, or -1 when not suspended.
 */
public record KamiRecord(UUID uuid, String name, long sinceMs, boolean alive, boolean good, long suspendedAtGameTime) {
	public KamiRecord withState(boolean newAlive, boolean newGood) {
		return new KamiRecord(uuid, name, sinceMs, newAlive, newGood, suspendedAtGameTime);
	}

	public KamiRecord withSuspended(long gameTime) {
		return new KamiRecord(uuid, name, sinceMs, alive, good, gameTime);
	}

	public boolean suspended() {
		return suspendedAtGameTime >= 0;
	}
}
