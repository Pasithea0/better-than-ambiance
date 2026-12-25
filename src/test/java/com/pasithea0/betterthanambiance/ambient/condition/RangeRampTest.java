package com.pasithea0.betterthanambiance.ambient.condition;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The ramp mode of {@link Range}: 0 at the minimum, 1 at the maximum, linear between.
 */
class RangeRampTest {
	private static final double EPSILON = 1.0e-9;

	@Test
	void theRampStartsAtZeroAndEndsAtOne() {
		Range range = new Range(5.0, 20.0, null, true);

		assertEquals(0.0, range.value(0.0), EPSILON);
		assertEquals(0.0, range.value(5.0), EPSILON);
		assertEquals(0.5, range.value(12.5), EPSILON);
		assertEquals(1.0, range.value(20.0), EPSILON);
		assertEquals(1.0, range.value(400.0), EPSILON);
	}

	@Test
	void theRampIsLinearAcrossTheSpan() {
		Range range = new Range(0.0, 1.0, null, true);

		for (int step = 0; step <= 10; step++) {
			assertEquals(step / 10.0, range.value(step / 10.0), EPSILON);
		}
	}

	@Test
	void aRampWithoutBothBoundsIsAStep() {
		Range onlyMin = new Range(5.0, null, null, true);
		Range onlyMax = new Range(null, 5.0, null, true);

		assertEquals(0.0, onlyMin.value(100.0), EPSILON);
		assertEquals(1.0, onlyMax.value(5.0), EPSILON);
		assertEquals(0.0, onlyMax.value(4.9), EPSILON);
	}

	@Test
	void rampFalseKeepsTheIntervalBehaviour() {
		Range range = new Range(5.0, 20.0, null, false);

		assertEquals(1.0, range.value(5.0), EPSILON);
		assertEquals(1.0, range.value(12.5), EPSILON);
		assertEquals(0.0, range.value(4.0), EPSILON);
	}
}
