package com.pasithea0.betterthanambiance.ambient.environment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The sky counter: what one sky-seeing position is worth, and how the running total becomes a 0..1 openness value.
 */
class SkyMathTest {
	@Test
	void aSkySeeingPositionScoresWhatIsLeftOfTheRadius() {
		assertEquals(20.0, SkyMath.contribution(20.0, 0.0), 1.0e-9);
		assertEquals(10.0, SkyMath.contribution(20.0, 10.0), 1.0e-9);
		assertEquals(20.0 - Math.sqrt(50.0), SkyMath.contribution(20.0, Math.sqrt(50.0)), 1.0e-9);
	}

	@Test
	void theEdgeAndEverythingBeyondItScoreNothing() {
		assertEquals(0.0, SkyMath.contribution(20.0, 20.0), 1.0e-9);
		assertEquals(0.0, SkyMath.contribution(20.0, 21.0), 1.0e-9);
		assertEquals(0.0, SkyMath.contribution(20.0, 400.0), 1.0e-9);
	}

	@Test
	void theCounterIsClampedAtBothEndsOfTheBand() {
		assertEquals(0.0, SkyMath.value(0.0, 20.0, 100.0), 1.0e-9);
		assertEquals(0.0, SkyMath.value(10.0, 20.0, 100.0), 1.0e-9);
		assertEquals(1.0, SkyMath.value(100.0, 20.0, 100.0), 1.0e-9);
		assertEquals(1.0, SkyMath.value(9000.0, 20.0, 100.0), 1.0e-9);
	}

	@Test
	void theCounterIsLinearBetweenTheBand() {
		assertEquals(0.5, SkyMath.value(60.0, 20.0, 100.0), 1.0e-9);
		assertEquals(0.25, SkyMath.value(40.0, 20.0, 100.0), 1.0e-9);
	}

	@Test
	void anInvertedBandBecomesAStep() {
		assertEquals(0.0, SkyMath.value(9.0, 10.0, 10.0), 1.0e-9);
		assertEquals(1.0, SkyMath.value(10.0, 10.0, 10.0), 1.0e-9);
	}
}
