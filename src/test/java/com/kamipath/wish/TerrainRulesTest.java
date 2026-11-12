package com.kamipath.wish;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TerrainRulesTest {
	@Test
	void aCraterIsFilledFromItsFloorUpToTheOriginalSurface() {
		// The world's first free block is y=50; the land used to reach y=63.
		assertArrayEquals(new int[]{50, 63}, TerrainRules.fillSpan(50, 63));
	}

	@Test
	void untouchedGroundNeedsNothing() {
		assertNull(TerrainRules.fillSpan(64, 63));
	}

	@Test
	void anythingBuiltAboveTheOriginalSurfaceIsLeftAlone() {
		assertNull(TerrainRules.fillSpan(80, 63));
	}

	@Test
	void aSingleMissingBlockIsFilled() {
		assertArrayEquals(new int[]{63, 63}, TerrainRules.fillSpan(63, 63));
	}

	@Test
	void aChunkIsOnlyRebuiltWhenASampleShowsMissingGround() {
		assertFalse(TerrainRules.looksDamaged(64, 63));
		// One block of difference is normal: grass paths, farmland, a dug-up sapling.
		assertFalse(TerrainRules.looksDamaged(63, 63));
		assertTrue(TerrainRules.looksDamaged(61, 63));
	}
}
