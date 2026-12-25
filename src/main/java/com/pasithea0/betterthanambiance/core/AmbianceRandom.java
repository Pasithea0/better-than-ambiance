package com.pasithea0.betterthanambiance.core;

import java.util.Random;

/**
 * The single random source shared by every layer, plus the inclusive range helper they use.
 */
public final class AmbianceRandom {
	public static final Random RANDOM = new Random();

	private AmbianceRandom() {
	}

	public static int betweenInclusive(int min, int max) {
		if (max <= min) return min;
		return min + RANDOM.nextInt(max - min + 1);
	}
}
