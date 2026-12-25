package com.pasithea0.betterthanambiance.underwater;

import java.util.function.IntPredicate;

/**
 * The depth arithmetic of the underwater layer, kept free of Minecraft types so it can be tested directly.
 */
public final class UnderwaterDepth {
	/** The first depth at which the ambience bed becomes audible, in blocks below the surface of the column. */
	public static final int MIN_DEPTH = 5;
	/** The depth at which the ambience bed reaches full volume. */
	public static final int FULL_DEPTH = 20;

	private UnderwaterDepth() {
	}

	/**
	 * Counts the water blocks in the column directly above {@code startExclusiveY}, stopping at the first block that is
	 * not water or at the top of the world. {@code startExclusiveY} itself is not tested, so a head at
	 * {@code startExclusiveY} that sits in water under open air gets a count of 0.
	 */
	public static int waterAbove(int startExclusiveY, int worldHeight, IntPredicate isWater) {
		int count = 0;
		for (int y = startExclusiveY + 1; y < worldHeight; y++) {
			if (!isWater.test(y)) {
				break;
			}
			count++;
		}
		return count;
	}

	/**
	 * Volume multiplier for a depth, where 0 means the head is not in water. Silent below {@link #MIN_DEPTH}, linear up
	 * to 1.0 at {@link #FULL_DEPTH}, and clamped to [0, 1] outside that range.
	 */
	public static float volumeForDepth(int depth) {
		if (depth < MIN_DEPTH) {
			return 0.0f;
		}
		if (depth >= FULL_DEPTH) {
			return 1.0f;
		}
		return (float) (depth - MIN_DEPTH) / (float) (FULL_DEPTH - MIN_DEPTH);
	}
}
