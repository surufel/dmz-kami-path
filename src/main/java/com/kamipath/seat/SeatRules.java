package com.kamipath.seat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import com.kamipath.config.SeatMode;

/** Every decision about the Kami seat. Pure logic: no Minecraft classes. */
public final class SeatRules {
	private SeatRules() {
	}

	public static boolean canAscend(SeatMode mode, List<KamiRecord> kamis, UUID candidate) {
		if (mode == SeatMode.UNLIMITED) {
			return kamis.stream().noneMatch(k -> k.uuid().equals(candidate));
		}
		return kamis.isEmpty();
	}

	/** Shenron's 3 wishes and the Kami wishes need a living, pure, unsuspended Kami. */
	public static boolean upgradeActive(List<KamiRecord> kamis) {
		return kamis.stream().anyMatch(k -> k.alive() && k.good() && !k.suspended());
	}

	/** Earth's Dragon Balls go inert only when Kamis exist and none of them is alive. */
	public static boolean ballsInert(List<KamiRecord> kamis, boolean inertEnabled) {
		return inertEnabled && !kamis.isEmpty() && kamis.stream().noneMatch(KamiRecord::alive);
	}

	public static GraceOutcome evaluateAlignment(KamiRecord record, boolean goodNow, long gameTime, long graceTicks) {
		if (!record.suspended()) {
			return goodNow ? GraceOutcome.NONE : GraceOutcome.SUSPEND;
		}
		if (goodNow) return GraceOutcome.RESTORE;
		return gameTime - record.suspendedAtGameTime() >= graceTicks ? GraceOutcome.STRIP : GraceOutcome.NONE;
	}

	/**
	 * The wish unlocks in force for the world: everything earned by a living, pure, unsuspended Kami.
	 * A Kami who is dead or suspended lends nothing, so with no such Kami the result is empty.
	 */
	public static Set<String> activeUnlocks(List<KamiRecord> kamis, Map<UUID, Set<String>> unlocksByPlayer) {
		Set<String> active = new TreeSet<>();
		for (KamiRecord kami : kamis) {
			if (kami.alive() && kami.good() && !kami.suspended()) {
				active.addAll(unlocksByPlayer.getOrDefault(kami.uuid(), Set.of()));
			}
		}
		return active;
	}
}
