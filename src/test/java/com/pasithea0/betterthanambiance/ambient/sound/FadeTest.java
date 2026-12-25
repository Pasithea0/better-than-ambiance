package com.pasithea0.betterthanambiance.ambient.sound;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FadeTest {
	private static final double EPSILON = 1.0e-9;

	@Test
	void aLevelBelowTheTargetClimbsByTheFadeInStep() {
		assertEquals(0.15, Fade.advance(0.05, 1.0, 0.1, 0.5), EPSILON);
	}

	@Test
	void aLevelAboveTheTargetFallsByTheFadeOutStep() {
		assertEquals(0.3, Fade.advance(0.5, 0.0, 0.1, 0.2), EPSILON);
	}

	@Test
	void aStepThatWouldOvershootSnapsToTheTarget() {
		assertEquals(1.0, Fade.advance(0.95, 1.0, 0.1, 0.1), EPSILON);
		assertEquals(0.2, Fade.advance(0.25, 0.2, 0.1, 0.1), EPSILON);
	}

	@Test
	void aLevelAlreadyAtTheTargetStaysThere() {
		assertEquals(0.4, Fade.advance(0.4, 0.4, 0.1, 0.1), EPSILON);
	}

	@Test
	void aZeroStepJumpsStraightToTheTarget() {
		assertEquals(0.7, Fade.advance(0.0, 0.7, 0.0, 0.0), EPSILON);
		assertEquals(0.0, Fade.advance(0.7, 0.0, 0.0, 0.0), EPSILON);
	}

	@Test
	void aFadeOutArrivesAtExactlyZero() {
		double level = 0.05;
		for (int tick = 0; tick < 100; tick++) {
			level = Fade.advance(level, 0.0, 0.005, 0.02);
		}
		assertEquals(0.0, level, 0.0);
	}

	@Test
	void targetsAndLevelsOutsideTheMixerRangeAreClamped() {
		assertEquals(1.0, Fade.advance(0.9, 4.0, 1.0, 1.0), EPSILON);
		assertEquals(0.0, Fade.advance(-2.0, 0.0, 0.1, 0.1), EPSILON);
	}

	@Test
	void theAudibleThresholdIsStrictlyAboveAHundredth() {
		assertFalse(Fade.audible(0.0));
		assertFalse(Fade.audible(0.0099));
		assertFalse(Fade.audible(Fade.AUDIBLE));
		assertTrue(Fade.audible(0.0101));
		assertTrue(Fade.audible(0.5));
	}
}
