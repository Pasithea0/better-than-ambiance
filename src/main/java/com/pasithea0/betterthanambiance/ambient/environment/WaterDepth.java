package com.pasithea0.betterthanambiance.ambient.environment;

import java.util.function.IntPredicate;

/**
 * The water-depth arithmetic of the environment scan, kept free of Minecraft types so it can be tested directly.
 *
 * <p>The scanner records the depth of the water above the player's eye in the {@link Environment} snapshot; how loud
 * that makes the underwater region is the region's own condition, not this class.</p>
 */
public final class WaterDepth {
	private WaterDepth() {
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
}
