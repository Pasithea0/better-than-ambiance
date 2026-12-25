package com.pasithea0.betterthanambiance.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AmbianceRandomTest {
	private static final int SAMPLES = 2000;

	@Test
	void staysInsideTheRequestedRange() {
		for (int i = 0; i < SAMPLES; i++) {
			int value = AmbianceRandom.betweenInclusive(80, 140);
			assertTrue(value >= 80 && value <= 140, "out of range: " + value);
		}
	}

	@Test
	void reachesBothBounds() {
		boolean sawMin = false;
		boolean sawMax = false;
		for (int i = 0; i < SAMPLES; i++) {
			int value = AmbianceRandom.betweenInclusive(1, 2);
			sawMin |= value == 1;
			sawMax |= value == 2;
		}
		assertTrue(sawMin, "never returned the minimum");
		assertTrue(sawMax, "never returned the maximum");
	}

	@Test
	void collapsedRangeReturnsTheBound() {
		assertEquals(7, AmbianceRandom.betweenInclusive(7, 7));
		assertEquals(7, AmbianceRandom.betweenInclusive(7, 3));
	}
}
