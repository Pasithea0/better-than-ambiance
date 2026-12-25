package com.pasithea0.betterthanambiance.thunder;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the thunder timing rules. Deliberately Minecraft-free: {@link ThunderSchedule} touches nothing in the game.
 */
class ThunderScheduleTest {
	private static final int SAMPLES = 5000;

	/** A random source that always lands on the bottom of the range. */
	private static Random lowest() {
		return new Random() {
			@Override
			public int nextInt(int bound) {
				return 0;
			}
		};
	}

	/** A random source that always lands on the last value inside the range. */
	private static Random highest() {
		return new Random() {
			@Override
			public int nextInt(int bound) {
				return bound - 1;
			}
		};
	}

	/** A random source whose nextFloat always answers {@code value}, to drive the roll gate. */
	private static Random floats(float value) {
		return new Random() {
			@Override
			public float nextFloat() {
				return value;
			}
		};
	}

	@Test
	void initialDelayStaysInThirtyToTwoHundredSeconds() {
		Random rnd = new Random(1234L);
		for (int i = 0; i < SAMPLES; i++) {
			int delay = ThunderSchedule.initialDelay(rnd);
			assertTrue(delay >= 600 && delay < 4000, "out of range: " + delay);
		}
	}

	@Test
	void initialDelayReachesBothHalfOpenEnds() {
		assertEquals(600, ThunderSchedule.initialDelay(lowest()));
		assertEquals(3999, ThunderSchedule.initialDelay(highest()));
	}

	@Test
	void retryDelayStaysInOneToSevenSeconds() {
		Random rnd = new Random(4321L);
		for (int i = 0; i < SAMPLES; i++) {
			int delay = ThunderSchedule.retryDelay(rnd);
			assertTrue(delay >= 20 && delay < 140, "out of range: " + delay);
		}
		assertEquals(20, ThunderSchedule.retryDelay(lowest()));
		assertEquals(139, ThunderSchedule.retryDelay(highest()));
	}

	@Test
	void normalIntensityUsesTheLongPostPlayBand() {
		Random rnd = new Random(99L);
		for (int i = 0; i < SAMPLES; i++) {
			int delay = ThunderSchedule.postPlayDelay(rnd, 0.5f);
			assertTrue(delay >= 600 && delay < 4000, "out of range: " + delay);
		}
	}

	@Test
	void heavyIntensityUsesTheShortPostPlayBand() {
		Random rnd = new Random(99L);
		for (int i = 0; i < SAMPLES; i++) {
			int delay = ThunderSchedule.postPlayDelay(rnd, 0.9f);
			assertTrue(delay >= 200 && delay < 1800, "out of range: " + delay);
		}
	}

	@Test
	void heavyBandNeedsIntensityAboveEightTenths() {
		assertFalse(ThunderSchedule.isHeavy(0.8f));
		assertTrue(ThunderSchedule.isHeavy(Math.nextUp(0.8f)));

		assertEquals(600, ThunderSchedule.postPlayDelay(lowest(), 0.8f));
		assertEquals(3999, ThunderSchedule.postPlayDelay(highest(), 0.8f));
		assertEquals(200, ThunderSchedule.postPlayDelay(lowest(), 0.81f));
		assertEquals(1799, ThunderSchedule.postPlayDelay(highest(), 0.81f));
	}

	@Test
	void noCountdownAtOrBelowFourTenths() {
		assertFalse(ThunderSchedule.countsDown(0.4f));
		assertFalse(ThunderSchedule.countsDown(0.0f));
		assertTrue(ThunderSchedule.countsDown(Math.nextUp(0.4f)));
		assertEquals(0, ThunderSchedule.stepsPerTick(0.4f));
		assertEquals(0, ThunderSchedule.stepsPerTick(0.1f));
		// The original bailed out on `intensity <= 0.4f`, so anything unorderable still ticks once per tick.
		assertTrue(ThunderSchedule.countsDown(Float.NaN));
		assertEquals(1, ThunderSchedule.stepsPerTick(Float.NaN));
	}

	@Test
	void countdownStepsUpWithIntensity() {
		assertEquals(1, ThunderSchedule.stepsPerTick(0.5f));
		assertEquals(1, ThunderSchedule.stepsPerTick(0.7f));
		assertEquals(2, ThunderSchedule.stepsPerTick(0.8f));
		assertEquals(2, ThunderSchedule.stepsPerTick(0.9f));
		assertEquals(3, ThunderSchedule.stepsPerTick(0.95f));
		assertEquals(1, ThunderSchedule.stepsPerTick(Math.nextUp(0.4f)));
		assertEquals(2, ThunderSchedule.stepsPerTick(Math.nextUp(0.7f)));
		assertEquals(3, ThunderSchedule.stepsPerTick(Math.nextUp(0.9f)));
	}

	@Test
	void advanceConsumesTheStepCount() {
		assertEquals(100, ThunderSchedule.advance(100, 0.4f));
		assertEquals(99, ThunderSchedule.advance(100, 0.5f));
		assertEquals(98, ThunderSchedule.advance(100, 0.8f));
		assertEquals(97, ThunderSchedule.advance(100, 0.95f));
	}

	@Test
	void playChanceIsThreeTenthsPlusSevenTenthsOfIntensity() {
		assertEquals(0.3f, ThunderSchedule.playChance(0.0f), 1.0e-6f);
		assertEquals(0.65f, ThunderSchedule.playChance(0.5f), 1.0e-6f);
		assertEquals(0.79f, ThunderSchedule.playChance(0.7f), 1.0e-6f);
		assertEquals(1.0f, ThunderSchedule.playChance(1.0f), 1.0e-6f);
	}

	@Test
	void rollIsInclusiveAtTheThreshold() {
		float chance = ThunderSchedule.playChance(0.5f);
		assertTrue(ThunderSchedule.shouldPlay(chance, 0.5f));
		assertTrue(ThunderSchedule.shouldPlay(0.0f, 0.5f));
		assertFalse(ThunderSchedule.shouldPlay(Math.nextUp(chance), 0.5f));
		assertTrue(ThunderSchedule.shouldPlay(0.99f, 1.0f));
	}

	@Test
	void rollDrawsTheThresholdFromTheGivenSource() {
		float chance = ThunderSchedule.playChance(0.5f);
		assertTrue(ThunderSchedule.roll(floats(chance), 0.5f));
		assertFalse(ThunderSchedule.roll(floats(Math.nextUp(chance)), 0.5f));
		assertTrue(ThunderSchedule.roll(floats(0.3f), 0.0f));
	}

	@Test
	void observedPlayRateMatchesTheThreshold() {
		Random rnd = new Random(777L);
		float intensity = 0.5f;
		int played = 0;
		for (int i = 0; i < SAMPLES; i++) {
			if (ThunderSchedule.roll(rnd, intensity)) {
				played++;
			}
		}
		double observed = (double) played / SAMPLES;
		assertEquals(ThunderSchedule.playChance(intensity), observed, 0.03);
	}
}
