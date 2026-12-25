package com.pasithea0.betterthanambiance.ambient.condition;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RangeTest {
	private static final double EPSILON = 1.0e-9;

	@Test
	void aValueInsideBothBoundsIsAccepted() {
		Range range = new Range(0.0, 1.0, 0.5);

		assertEquals(1.0, range.value(0.0), EPSILON);
		assertEquals(1.0, range.value(0.5), EPSILON);
		assertEquals(1.0, range.value(1.0), EPSILON);
	}

	@Test
	void aValueBelowTheMinimumRampsDownAcrossFade() {
		Range range = new Range(0.5, null, 0.2);

		assertEquals(0.5, range.value(0.4), EPSILON);
		assertEquals(0.75, range.value(0.45), EPSILON);
		assertEquals(0.0, range.value(0.3), EPSILON);
		assertEquals(0.0, range.value(-100.0), EPSILON);
	}

	@Test
	void aValueAboveTheMaximumRampsDownAcrossFade() {
		Range range = new Range(null, 3.0, 4.0);

		assertEquals(1.0, range.value(3.0), EPSILON);
		assertEquals(0.75, range.value(4.0), EPSILON);
		assertEquals(0.25, range.value(6.0), EPSILON);
		assertEquals(0.0, range.value(7.0), EPSILON);
	}

	@Test
	void aNullMinimumIsUnboundedBelow() {
		Range range = new Range(null, 10.0, 1.0);

		assertEquals(1.0, range.value(-500.0), EPSILON);
		assertEquals(1.0, range.value(10.0), EPSILON);
	}

	@Test
	void aNullMaximumIsUnboundedAbove() {
		Range range = new Range(2.0, null, 1.0);

		assertEquals(1.0, range.value(200.0), EPSILON);
		assertEquals(0.5, range.value(1.5), EPSILON);
	}

	@Test
	void aRangeWithNoBoundsAcceptsEverything() {
		Range range = new Range();

		assertEquals(1.0, range.value(Double.NEGATIVE_INFINITY), EPSILON);
		assertEquals(1.0, range.value(0.0), EPSILON);
		assertEquals(1.0, range.value(Double.POSITIVE_INFINITY), EPSILON);
	}

	@Test
	void withoutFadeTheEdgeIsAHardCut() {
		Range hard = new Range(5.0, 10.0, null);
		Range zeroFade = new Range(5.0, 10.0, 0.0);

		assertEquals(1.0, hard.value(5.0), EPSILON);
		assertEquals(0.0, hard.value(4.999), EPSILON);
		assertEquals(1.0, hard.value(10.0), EPSILON);
		assertEquals(0.0, hard.value(10.001), EPSILON);
		assertEquals(0.0, zeroFade.value(4.0), EPSILON);
		assertEquals(0.0, zeroFade.value(11.0), EPSILON);
	}

	@Test
	void theResultNeverLeavesZeroToOne() {
		Range range = new Range(0.0, 1.0, 0.1);

		for (double value = -5.0; value <= 5.0; value += 0.01) {
			double accepted = range.value(value);
			assertTrue(accepted >= 0.0 && accepted <= 1.0, "out of range at " + value);
		}
	}
}
