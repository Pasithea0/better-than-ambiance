package com.pasithea0.betterthanambiance.ambient.sound;

import java.util.Random;

/**
 * The tick timer of one one-shot sound, with no Minecraft types so it can be tested directly.
 *
 * <p>The timer has three states: unscheduled (nothing has been rolled yet), counting down, and due. A due timer stays at
 * zero until the channel spends the roll and seeds the next interval, so the channel retries a roll it could not
 * complete (a surface sound with no surface in range, say) on the following tick instead of losing the attempt.</p>
 *
 * <p><strong>The activation rule.</strong> A sound is seeded with a short lead-in, a random count between zero and the
 * minimum interval, the moment it becomes active. The first sound of a newly valid region therefore arrives within one
 * interval rather than after it, while a region that flickers on and off still cannot machine-gun: the lead-in is
 * bounded by the minimum interval, and every later roll is a full interval. Deactivating clears the timer instead of
 * keeping it, so the next activation pays a fresh lead-in rather than inheriting a leftover count.</p>
 */
public final class Interval {
	/** No interval has been rolled: the sound is inactive, or was just deactivated. */
	public static final int NOT_SCHEDULED = -1;

	private int ticks = NOT_SCHEDULED;

	/**
	 * A random tick count inside {@code min..max}, both inclusive. Bounds are rounded to ticks, a reversed pair is
	 * swapped, and a negative bound counts as zero, so a sloppy definition still schedules something playable.
	 */
	public static int roll(double min, double max, Random random) {
		int low = toTicks(min);
		int high = toTicks(max);
		if (high < low) {
			int swap = low;
			low = high;
			high = swap;
		}
		if (random == null || high == low) {
			return low;
		}
		return low + random.nextInt(high - low + 1);
	}

	private static int toTicks(double value) {
		if (!(value > 0.0)) {
			return 0;
		}
		if (value >= Integer.MAX_VALUE) {
			return Integer.MAX_VALUE;
		}
		return (int) Math.round(value);
	}

	/** Schedules a random interval inside {@code min..max}. */
	public void seed(double min, double max, Random random) {
		ticks = roll(min, max, random);
	}

	/** Schedules an exact number of ticks; a negative count unschedules the timer. */
	public void seed(int ticks) {
		this.ticks = Math.max(ticks, 0);
	}

	/**
	 * Called every tick while the sound's condition holds. An unscheduled timer (the first tick of an activation, or
	 * the first tick after deactivation) is seeded with a lead-in of {@code 0..min} ticks, which is the activation rule.
	 */
	public void activate(double min, double max, Random random) {
		if (!isScheduled()) {
			seed(0.0, Math.max(0.0, min), random);
		}
	}

	/** One tick of the countdown. A timer already at zero stays there until it is reseeded. */
	public void tickDown() {
		if (ticks > 0) {
			ticks--;
		}
	}

	/** True when the interval has elapsed and a roll is owed. An unscheduled timer is never due. */
	public boolean isDue() {
		return ticks == 0;
	}

	/** Called when the sound's condition stops holding: the next activation pays a fresh lead-in. */
	public void deactivate() {
		ticks = NOT_SCHEDULED;
	}

	/** True when an interval is running (the sound is active and has been seeded). */
	public boolean isScheduled() {
		return ticks != NOT_SCHEDULED;
	}

	/** Ticks left before the interval elapses, or {@link #NOT_SCHEDULED}. */
	public int ticks() {
		return ticks;
	}

	@Override
	public String toString() {
		return isScheduled() ? "Interval[" + ticks + "]" : "Interval[unscheduled]";
	}
}
