package com.pasithea0.betterthanambiance.ambient.sound;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntervalTest {
	private static final double EPSILON = 1.0e-9;

	@Test
	void aRollStaysInsideTheRangeInclusive() {
		Random random = new Random(4242L);
		for (int roll = 0; roll < 2000; roll++) {
			int ticks = Interval.roll(25.0, 40.0, random);
			assertTrue(ticks >= 25 && ticks <= 40, "rolled " + ticks);
		}
	}

	@Test
	void bothEndsOfTheRangeAreReachable() {
		Random random = new Random(99L);
		int lowest = Integer.MAX_VALUE;
		int highest = Integer.MIN_VALUE;
		for (int roll = 0; roll < 2000; roll++) {
			int ticks = Interval.roll(25.0, 40.0, random);
			lowest = Math.min(lowest, ticks);
			highest = Math.max(highest, ticks);
		}
		assertEquals(25, lowest);
		assertEquals(40, highest);
	}

	@Test
	void aRangeOfOneTickIsExact() {
		assertEquals(200, Interval.roll(200.0, 200.0, new Random(7L)));
	}

	@Test
	void aReversedRangeIsSwappedRatherThanRejected() {
		Random random = new Random(7L);
		for (int roll = 0; roll < 100; roll++) {
			int ticks = Interval.roll(40.0, 25.0, random);
			assertTrue(ticks >= 25 && ticks <= 40, "rolled " + ticks);
		}
	}

	@Test
	void anUnscheduledTimerIsNeverDue() {
		Interval interval = new Interval();
		assertFalse(interval.isScheduled());
		assertFalse(interval.isDue());
		interval.tickDown();
		assertFalse(interval.isDue());
	}

	@Test
	void theCountdownReachesZeroAndStaysThere() {
		Interval interval = new Interval();
		interval.seed(3);

		assertEquals(3, interval.ticks());
		interval.tickDown();
		assertFalse(interval.isDue());
		interval.tickDown();
		assertFalse(interval.isDue());
		interval.tickDown();
		assertTrue(interval.isDue());

		interval.tickDown();
		assertEquals(0, interval.ticks());
		assertTrue(interval.isDue());
	}

	@Test
	void aFreshActivationIsSeededWithAFullInterval() {
		Interval interval = new Interval();
		interval.activate(25.0, 40.0, new Random(1L));

		assertTrue(interval.isScheduled());
		assertFalse(interval.isDue(), "a sound must not fire on the tick its condition comes true");
		assertTrue(interval.ticks() >= 25 && interval.ticks() <= 40);
	}

	@Test
	void deactivationMakesTheNextActivationWaitAFullInterval() {
		Random random = new Random(1L);
		Interval interval = new Interval();
		interval.seed(1);
		interval.tickDown();
		assertTrue(interval.isDue());

		interval.deactivate();
		assertFalse(interval.isScheduled());
		assertFalse(interval.isDue());

		interval.activate(25.0, 40.0, random);
		assertTrue(interval.isScheduled());
		assertFalse(interval.isDue());
		assertTrue(interval.ticks() >= 25 && interval.ticks() <= 40);
	}

	@Test
	void activatingAnAlreadyScheduledTimerKeepsItsCountdown() {
		Interval interval = new Interval();
		interval.seed(10);
		interval.tickDown();
		interval.tickDown();

		interval.activate(25.0, 40.0, new Random(1L));

		assertEquals(8, interval.ticks());
	}

	@Test
	void aSeededTimerSurvivesTicksWhileItIsDue() {
		Interval interval = new Interval();
		interval.seed(0);
		assertTrue(interval.isDue());

		interval.activate(25.0, 40.0, new Random(1L));
		assertEquals(0, interval.ticks(), "activation leaves a counting timer alone");
	}

	@Test
	void aSeedOutsideTheRangeClampsToZero() {
		Interval interval = new Interval();
		interval.seed(-5);
		assertEquals(0, interval.ticks());
		assertTrue(interval.isDue());
	}

	@Test
	void aFractionalRangeStillReadsAsTicks() {
		Interval interval = new Interval();
		interval.seed(24.6, 25.4, new Random(3L));
		assertEquals(25, interval.ticks(), EPSILON);
	}
}
