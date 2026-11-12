package com.kamipath;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SmokeTest {
	@Test
	void modIdIsKamipath() {
		assertEquals("kamipath", KamiPath.MOD_ID);
	}
}
