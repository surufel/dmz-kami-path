package com.kamipath.wish;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class PendingChoicesTest {
	private final UUID player = UUID.randomUUID();

	@Test
	void singleUse() {
		PendingChoices.issue(player, "race", 0L);
		assertTrue(PendingChoices.consume(player, "race", 1000L));
	}

	@Test
	void replayRejected() {
		PendingChoices.issue(player, "race", 0L);
		assertTrue(PendingChoices.consume(player, "race", 1000L));
		assertFalse(PendingChoices.consume(player, "race", 1001L));
	}

	@Test
	void expiresAfter15Minutes() {
		PendingChoices.issue(player, "race", 0L);
		assertFalse(PendingChoices.consume(player, "race", 900001L));
	}

	@Test
	void validAtExactly15Minutes() {
		PendingChoices.issue(player, "race", 0L);
		assertTrue(PendingChoices.consume(player, "race", 900000L));
	}

	@Test
	void kindsIndependent() {
		PendingChoices.issue(player, "race", 0L);
		assertFalse(PendingChoices.consume(player, "revive", 10L));
		assertTrue(PendingChoices.consume(player, "race", 10L));
	}

	@Test
	void neverIssuedRejected() {
		assertFalse(PendingChoices.consume(UUID.randomUUID(), "race", 10L));
	}
}
