package com.pasithea0.betterthanambiance.ambient.environment;

import java.util.Map;

/**
 * The biome sample arithmetic: how much one sample at a distance speaks for its biome, and how samples merge.
 *
 * <p>Free of Minecraft types so it can be tested without a world.</p>
 */
public final class BiomeMath {
	private BiomeMath() {
	}

	/**
	 * The volume of one biome sample: 1 at the eye, falling off linearly to 0 at the edge of the sampled grid. The
	 * grid spans {@code scanDistance * scanCount} blocks, and the extra block keeps the centre sample strictly the
	 * loudest.
	 */
	public static double distanceVolume(double distance, int scanDistance, int scanCount) {
		double reach = (double) scanDistance * (double) scanCount + 1.0;
		if (reach <= 0.0) {
			return 0.0;
		}
		return clamp01(1.0 - distance / reach);
	}

	/**
	 * Keeps the loudest sample per biome key, so a biome the player is standing in is not diluted by the same biome
	 * being faintly present two samples away. A null key is ignored: a chunk without a biome cannot be named.
	 */
	public static void merge(Map<String, Double> volumes, String key, double volume) {
		if (volumes == null || key == null) {
			return;
		}

		double clamped = clamp01(volume);
		Double existing = volumes.get(key);
		if (existing == null || clamped > existing) {
			volumes.put(key, clamped);
		}
	}

	private static double clamp01(double value) {
		if (value <= 0.0) {
			return 0.0;
		}
		return value >= 1.0 ? 1.0 : value;
	}
}
