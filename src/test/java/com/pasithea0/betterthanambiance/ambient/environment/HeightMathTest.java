package com.pasithea0.betterthanambiance.ambient.environment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The sample grid the height and biome scans walk, and the average of what the height scan read.
 */
class HeightMathTest {
	@Test
	void anOddCountIsCentredOnThePlayer() {
		assertEquals(-4, HeightMath.gridOffset(0, 5, 2));
		assertEquals(-2, HeightMath.gridOffset(1, 5, 2));
		assertEquals(0, HeightMath.gridOffset(2, 5, 2));
		assertEquals(2, HeightMath.gridOffset(3, 5, 2));
		assertEquals(4, HeightMath.gridOffset(4, 5, 2));
	}

	@Test
	void aSingleSampleSitsOnThePlayer() {
		assertEquals(0, HeightMath.gridOffset(0, 1, 5));
		assertEquals(0, HeightMath.gridOffset(0, 0, 5));
		assertEquals(0, HeightMath.gridOffset(3, 1, 5));
	}

	@Test
	void anEvenCountPutsTheSpareSampleOnTheNegativeSide() {
		assertEquals(-1, HeightMath.gridOffset(0, 4, 1));
		assertEquals(0, HeightMath.gridOffset(1, 4, 1));
		assertEquals(1, HeightMath.gridOffset(2, 4, 1));
		assertEquals(2, HeightMath.gridOffset(3, 4, 1));
	}

	@Test
	void theSpacingScalesTheWholeGrid() {
		assertEquals(-5, HeightMath.gridOffset(0, 3, 5));
		assertEquals(0, HeightMath.gridOffset(1, 3, 5));
		assertEquals(5, HeightMath.gridOffset(2, 3, 5));
	}

	@Test
	void theAverageOfTheSamplesIsTheirMean() {
		assertEquals(20.0, HeightMath.average(new int[]{10, 20, 30}, 3), 1.0e-9);
		assertEquals(64.5, HeightMath.average(new int[]{64, 65}, 2), 1.0e-9);
		assertEquals(70.0, HeightMath.average(new int[]{70, 80, 90}, 1), 1.0e-9);
	}

	@Test
	void anEmptyScanAveragesToZero() {
		assertEquals(0.0, HeightMath.average(new int[0], 0), 1.0e-9);
		assertEquals(0.0, HeightMath.average(null, 4), 1.0e-9);
		assertEquals(0.0, HeightMath.average(new int[0]), 1.0e-9);
	}

	@Test
	void theWholeArrayOverloadMatchesTheCountedOne() {
		int[] samples = {40, 50, 60, 70};

		assertEquals(HeightMath.average(samples, 4), HeightMath.average(samples), 1.0e-9);
		assertEquals(55.0, HeightMath.average(samples), 1.0e-9);
	}
}
