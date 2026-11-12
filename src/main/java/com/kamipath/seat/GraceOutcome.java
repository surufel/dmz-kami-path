package com.kamipath.seat;

/** What the alignment check decides for a Kami. */
public enum GraceOutcome {
	NONE,
	/** Just left GOOD: lock powers and the Shenron upgrade, start the grace period. */
	SUSPEND,
	/** Back to GOOD within the grace period: title restored. */
	RESTORE,
	/** Grace period ran out: drop to Candidate and free the seat. */
	STRIP
}
