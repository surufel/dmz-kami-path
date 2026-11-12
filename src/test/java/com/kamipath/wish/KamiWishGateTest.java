package com.kamipath.wish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class KamiWishGateTest {
	@Test
	void countOnlyForShenronWhenActive() {
		assertEquals(3, KamiWishGate.wishCount("shenron", 1, 3));
		assertEquals(2, KamiWishGate.wishCount("shenron", 1, 2));
		assertEquals(1, KamiWishGate.wishCount("shenron", 1, 0));
		assertEquals(3, KamiWishGate.wishCount("porunga", 3, 3));
		assertEquals(1, KamiWishGate.wishCount("porunga", 1, 3));
		assertEquals(5, KamiWishGate.wishCount("shenron", 5, 3));
	}

	@Test
	void theKamiEarnsTwoWishesThenThree() {
		assertEquals(0, KamiWishGate.kamiWishCount(java.util.Set.of()));
		assertEquals(0, KamiWishGate.kamiWishCount(java.util.Set.of("life", "fortune")));
		assertEquals(2, KamiWishGate.kamiWishCount(java.util.Set.of("two_wishes")));
		assertEquals(3, KamiWishGate.kamiWishCount(java.util.Set.of("two_wishes", "three_wishes")));
		// A Kami who earned the third wish under the old single quest keeps it.
		assertEquals(3, KamiWishGate.kamiWishCount(java.util.Set.of("three_wishes")));
	}

	@Test
	void gateBlocksKamiIndicesWhenInactive() {
		assertTrue(KamiWishGate.isAllowed(13, 14, false));
		assertFalse(KamiWishGate.isAllowed(14, 14, false));
		assertTrue(KamiWishGate.isAllowed(14, 14, true));
	}

	@Test
	void indicesRecomputedFromBaseSize() {
		KamiWishGate.setKamiStartIndex(14);
		assertFalse(KamiWishGate.isAllowed(15, KamiWishGate.kamiStartIndex(), false));
		KamiWishGate.setKamiStartIndex(16);
		assertTrue(KamiWishGate.isAllowed(15, KamiWishGate.kamiStartIndex(), false));
		assertFalse(KamiWishGate.isAllowed(16, KamiWishGate.kamiStartIndex(), false));
	}

	@Test
	void unsetStartIndexHidesNothing() {
		KamiWishGate.setKamiStartIndex(-1);
		assertTrue(KamiWishGate.isAllowed(200, KamiWishGate.kamiStartIndex(), false));
	}

	@Test
	void wishWithoutAKeyIsAlwaysUnlocked() {
		assertTrue(KamiWishGate.isUnlocked(null, java.util.Set.of()));
		assertTrue(KamiWishGate.isUnlocked(" ", java.util.Set.of()));
	}

	@Test
	void keyedWishNeedsItsKeyInForce() {
		assertFalse(KamiWishGate.isUnlocked("life", java.util.Set.of("land")));
		assertTrue(KamiWishGate.isUnlocked("life", java.util.Set.of("land", "life")));
	}
}
