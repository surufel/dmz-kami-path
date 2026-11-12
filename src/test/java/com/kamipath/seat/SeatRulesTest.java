package com.kamipath.seat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import com.kamipath.config.SeatMode;
import org.junit.jupiter.api.Test;

class SeatRulesTest {
	private static final UUID A = UUID.fromString("00000000-0000-0000-0000-00000000000a");
	private static final UUID B = UUID.fromString("00000000-0000-0000-0000-00000000000b");
	private static final long GRACE = 3 * 24000L;

	private static KamiRecord kami(UUID id, boolean alive, boolean good, long suspendedAt) {
		return new KamiRecord(id, "k", 0L, alive, good, suspendedAt);
	}

	@Test
	void uniqueSeatBlocksSecondKami() {
		assertTrue(SeatRules.canAscend(SeatMode.UNIQUE, List.of(), A));
		assertFalse(SeatRules.canAscend(SeatMode.UNIQUE, List.of(kami(A, true, true, -1)), B));
	}

	@Test
	void unlimitedAllowsManyButNotDuplicates() {
		List<KamiRecord> kamis = List.of(kami(A, true, true, -1));
		assertTrue(SeatRules.canAscend(SeatMode.UNLIMITED, kamis, B));
		assertFalse(SeatRules.canAscend(SeatMode.UNLIMITED, kamis, A));
	}

	@Test
	void upgradeNeedsAliveGoodUnsuspended() {
		assertTrue(SeatRules.upgradeActive(List.of(kami(A, true, true, -1))));
		assertFalse(SeatRules.upgradeActive(List.of(kami(A, false, true, -1))));
		assertFalse(SeatRules.upgradeActive(List.of(kami(A, true, false, -1))));
		assertFalse(SeatRules.upgradeActive(List.of(kami(A, true, true, 100))));
		assertFalse(SeatRules.upgradeActive(List.of()));
		assertTrue(SeatRules.upgradeActive(List.of(kami(A, false, true, -1), kami(B, true, true, -1))));
	}

	@Test
	void offlineDeadKamiKeepsBallsInert() {
		assertTrue(SeatRules.ballsInert(List.of(kami(A, false, true, -1)), true));
	}

	@Test
	void livingKamiKeepsBallsWorking() {
		assertFalse(SeatRules.ballsInert(List.of(kami(A, false, true, -1), kami(B, true, false, -1)), true));
	}

	@Test
	void noKamiMeansBallsNormal() {
		assertFalse(SeatRules.ballsInert(List.of(), true));
	}

	@Test
	void inertToggleOff() {
		assertFalse(SeatRules.ballsInert(List.of(kami(A, false, true, -1)), false));
	}

	@Test
	void graceSuspendThenRestore() {
		KamiRecord pure = kami(A, true, true, -1);
		assertEquals(GraceOutcome.NONE, SeatRules.evaluateAlignment(pure, true, 1000, GRACE));
		assertEquals(GraceOutcome.SUSPEND, SeatRules.evaluateAlignment(pure, false, 1000, GRACE));
		KamiRecord suspended = pure.withSuspended(1000);
		assertEquals(GraceOutcome.NONE, SeatRules.evaluateAlignment(suspended, false, 1000 + GRACE - 1, GRACE));
		assertEquals(GraceOutcome.RESTORE, SeatRules.evaluateAlignment(suspended, true, 1000 + GRACE - 1, GRACE));
	}

	@Test
	void graceExpiresStrips() {
		KamiRecord suspended = kami(A, true, false, 1000);
		assertEquals(GraceOutcome.STRIP, SeatRules.evaluateAlignment(suspended, false, 1000 + GRACE, GRACE));
	}

	@Test
	void withStateKeepsIdentityAndSuspension() {
		KamiRecord r = kami(A, true, true, 55).withState(false, false);
		assertEquals(A, r.uuid());
		assertFalse(r.alive());
		assertFalse(r.good());
		assertEquals(55, r.suspendedAtGameTime());
	}

	@Test
	void unlocksCountOnlyWhileTheirKamiIsAliveAndPure() {
		java.util.UUID living = java.util.UUID.randomUUID();
		java.util.UUID dead = java.util.UUID.randomUUID();
		java.util.UUID stranger = java.util.UUID.randomUUID();
		java.util.List<KamiRecord> kamis = java.util.List.of(
				new KamiRecord(living, "Living", 0L, true, true, -1L),
				new KamiRecord(dead, "Dead", 0L, false, true, -1L));
		java.util.Map<java.util.UUID, java.util.Set<String>> unlocks = java.util.Map.of(
				living, java.util.Set.of("life"), dead, java.util.Set.of("land"), stranger, java.util.Set.of("soul"));
		assertEquals(java.util.Set.of("life"), SeatRules.activeUnlocks(kamis, unlocks));
	}

	@Test
	void suspendedKamiLendsNoUnlocks() {
		java.util.UUID id = java.util.UUID.randomUUID();
		java.util.List<KamiRecord> kamis = java.util.List.of(new KamiRecord(id, "K", 0L, true, true, 500L));
		assertTrue(SeatRules.activeUnlocks(kamis, java.util.Map.of(id, java.util.Set.of("life"))).isEmpty());
	}
}
