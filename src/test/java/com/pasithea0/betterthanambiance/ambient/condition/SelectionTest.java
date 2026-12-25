package com.pasithea0.betterthanambiance.ambient.condition;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SelectionTest {
	@Test
	void aVolumeInsideTheRangeIsKept() {
		assertEquals(0.0, Selection.of(0.0).volume(), 1.0e-9);
		assertEquals(0.42, Selection.of(0.42).volume(), 1.0e-9);
		assertEquals(1.0, Selection.of(1.0).volume(), 1.0e-9);
	}

	@Test
	void aVolumeAboveOneIsClamped() {
		assertEquals(1.0, Selection.of(2.5).volume(), 1.0e-9);
		assertEquals(1.0, Selection.of(Double.POSITIVE_INFINITY).volume(), 1.0e-9);
	}

	@Test
	void aNegativeVolumeIsClampedToSilence() {
		assertEquals(0.0, Selection.of(-0.5).volume(), 1.0e-9);
		assertEquals(0.0, Selection.of(Double.NEGATIVE_INFINITY).volume(), 1.0e-9);
	}

	@Test
	void aNotANumberVolumeIsSilence() {
		assertEquals(0.0, Selection.of(Double.NaN).volume(), 1.0e-9);
	}
}
