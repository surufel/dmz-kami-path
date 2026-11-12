package com.kamipath.wish;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class RefundRulesTest {
	@Test
	void refundsCurrentLevelCost() {
		assertEquals(200, RefundRules.refundFor(List.of(100, 200, 300), 2));
	}

	@Test
	void zeroWhenUnlearned() {
		assertEquals(0, RefundRules.refundFor(List.of(100, 200, 300), 0));
	}

	@Test
	void zeroWhenOutOfRange() {
		assertEquals(0, RefundRules.refundFor(List.of(100, 200, 300), 4));
		assertEquals(0, RefundRules.refundFor(null, 1));
	}
}
