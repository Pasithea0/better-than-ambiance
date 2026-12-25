package com.pasithea0.betterthanambiance.thunder;

import java.util.Random;

/**
 * The timing rules for random thunder during a storm, pulled out of {@link ThunderLayer} so they can be tested without a
 * Minecraft client. Every method is pure: the random source is always passed in, this class owns no state.
 *
 * <p>Delays are in client ticks (20 per second) and ranges are half-open ({@code [min, max)}), because they come from
 * {@link Random#nextInt(int)}.
 */
public final class ThunderSchedule {
	/** The unit every delay below was written in. */
	public static final int TICKS_PER_SECOND = 20;

	/** Delay drawn when a storm starts, or when the weather stops being a storm: 30s to 200s. */
	public static final int INITIAL_MIN_TICKS = 30 * TICKS_PER_SECOND;  // 600
	public static final int INITIAL_MAX_TICKS = 200 * TICKS_PER_SECOND; // 4000

	/** Delay after a roll that did not produce thunder: 1s to 7s. */
	public static final int RETRY_MIN_TICKS = 20;                       // 20
	public static final int RETRY_MAX_TICKS = 140;                      // 120 ticks past the minimum

	/** Delay after thunder played, in a heavy storm: 10s to 90s. */
	public static final int HEAVY_MIN_TICKS = 10 * TICKS_PER_SECOND;    // 200
	public static final int HEAVY_MAX_TICKS = 90 * TICKS_PER_SECOND;    // 1800

	/** Delay after thunder played, in a normal storm: 30s to 200s. */
	public static final int NORMAL_MIN_TICKS = 30 * TICKS_PER_SECOND;   // 600
	public static final int NORMAL_MAX_TICKS = 200 * TICKS_PER_SECOND;  // 4000

	/** Intensity that switches the post-thunder delay to the heavy band. */
	public static final float HEAVY_INTENSITY_THRESHOLD = 0.8f;

	/** At or below this intensity nothing counts down at all. */
	public static final float COUNTDOWN_INTENSITY_THRESHOLD = 0.4f;

	/** Each of these intensities makes the countdown consume one extra tick per tick. */
	public static final float FAST_INTENSITY_THRESHOLD = 0.7f;
	public static final float FASTER_INTENSITY_THRESHOLD = 0.9f;

	/** Play chance is {@code base + intensity * scale}, so a full storm always plays. */
	public static final float PLAY_CHANCE_BASE = 0.3f;
	public static final float PLAY_CHANCE_INTENSITY_SCALE = 0.7f;

	private ThunderSchedule() {
	}

	/** Delay used when a storm starts and each tick the weather is not a storm. */
	public static int initialDelay(Random rnd) {
		return INITIAL_MIN_TICKS + rnd.nextInt(INITIAL_MAX_TICKS - INITIAL_MIN_TICKS);
	}

	/** Delay used after a roll that did not produce thunder. */
	public static int retryDelay(Random rnd) {
		return RETRY_MIN_TICKS + rnd.nextInt(RETRY_MAX_TICKS - RETRY_MIN_TICKS);
	}

	/** True when the intensity picks the short, heavy-storm delay band. */
	public static boolean isHeavy(float intensity) {
		return intensity > HEAVY_INTENSITY_THRESHOLD;
	}

	/** Delay used after thunder played, picked by how hard it is raining. */
	public static int postPlayDelay(Random rnd, float intensity) {
		int min = isHeavy(intensity) ? HEAVY_MIN_TICKS : NORMAL_MIN_TICKS;
		int max = isHeavy(intensity) ? HEAVY_MAX_TICKS : NORMAL_MAX_TICKS;
		return min + rnd.nextInt(max - min);
	}

	/**
	 * True while the intensity is high enough for the countdown to run at all. Written as a negation of the original
	 * {@code <= 0.4f} early return so a non-finite intensity still counts down, exactly like it used to.
	 */
	public static boolean countsDown(float intensity) {
		return !(intensity <= COUNTDOWN_INTENSITY_THRESHOLD);
	}

	/** How much of the pending delay one tick consumes: 0 without a countdown, up to 3 in a heavy storm. */
	public static int stepsPerTick(float intensity) {
		if (!countsDown(intensity)) {
			return 0;
		}
		int steps = 1;
		if (intensity > FAST_INTENSITY_THRESHOLD) {
			steps++;
		}
		if (intensity > FASTER_INTENSITY_THRESHOLD) {
			steps++;
		}
		return steps;
	}

	/** One tick of the countdown. */
	public static int advance(int remainingTicks, float intensity) {
		return remainingTicks - stepsPerTick(intensity);
	}

	/** Chance that a due roll actually plays thunder: {@code 0.3 + intensity * 0.7}. */
	public static float playChance(float intensity) {
		return PLAY_CHANCE_BASE + intensity * PLAY_CHANCE_INTENSITY_SCALE;
	}

	/** The roll itself: thunder plays when it lands on or below {@link #playChance(float)}. */
	public static boolean shouldPlay(float roll, float intensity) {
		return roll <= playChance(intensity);
	}

	/** Draws a roll from the given source and resolves it against the play chance. */
	public static boolean roll(Random rnd, float intensity) {
		return shouldPlay(rnd.nextFloat(), intensity);
	}
}
