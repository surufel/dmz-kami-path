package com.kamipath.wish;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Single-use, time-limited permission for a follow-up choice after a wish (which race, which player...).
 * The server issues a token when the wish is granted and consumes it when the choice arrives, so a client
 * can never send a choice it was not offered, or send it twice.
 */
public final class PendingChoices {
	public static final long VALID_MS = 15 * 60 * 1000L;

	private record Key(UUID player, String kind) {
	}

	private static final Map<Key, Long> ISSUED = new ConcurrentHashMap<>();

	private PendingChoices() {
	}

	public static void issue(UUID player, String kind, long nowMs) {
		ISSUED.put(new Key(player, kind), nowMs);
	}

	public static boolean consume(UUID player, String kind, long nowMs) {
		Long issuedAt = ISSUED.remove(new Key(player, kind));
		return issuedAt != null && nowMs - issuedAt <= VALID_MS;
	}

	public static void clear(UUID player) {
		ISSUED.keySet().removeIf(key -> key.player().equals(player));
	}
}
