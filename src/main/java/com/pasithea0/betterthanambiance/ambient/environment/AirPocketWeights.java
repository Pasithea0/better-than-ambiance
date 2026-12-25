package com.pasithea0.betterthanambiance.ambient.environment;

import com.pasithea0.betterthanambiance.ambient.EngineScanSettings.AirPocketGroup;

import java.util.List;

/**
 * The distance weighting of the air pocket scan, kept free of Minecraft types so the arithmetic can be tested directly.
 *
 * <p>Distance is measured with the Chebyshev metric ({@code max(|dx|, |dy|, |dz|)}), because that is the metric a
 * breadth-first flood fill actually walks: the visited set is a cube of side {@code 2 * radius + 1}, and the number of
 * positions at exactly distance {@code d} is the shell
 * {@code (2d + 1)^3 - (2d - 1)^3 = 24d^2 + 2}. Chebyshev is also the cheap one to compute while flooding, since it needs
 * no square roots.</p>
 *
 * <p>The band table is a list of shells to consume in order: the first group covers {@code distance} shells at its
 * weight, the next group continues after it, and a distance past the last group weighs nothing. With the shipped table
 * ({@code 4x10, 4x5, 4x2, 8x1}) blocks at distance 0..3 weigh 10, 4..7 weigh 5, 8..11 weigh 2, 12..19 weigh 1, and
 * anything further counts for nothing, so the fill can run out to {@code air-distance} for the sky bonus without
 * inflating the volume.</p>
 */
public final class AirPocketWeights {
	private AirPocketWeights() {
	}

	/**
	 * The weight of a block at {@code distance} Chebyshev blocks from the eye, 0 when the bands do not cover it.
	 */
	public static int weightFor(int distance, List<AirPocketGroup> bands) {
		if (distance < 0 || bands == null) {
			return 0;
		}

		int remaining = distance;
		for (AirPocketGroup band : bands) {
			int width = band.distance();
			if (width <= 0) {
				continue;
			}
			if (remaining < width) {
				return band.weight();
			}
			remaining -= width;
		}

		return 0;
	}

	/**
	 * The number of integer positions at exactly Chebyshev distance {@code distance}: 1 for the origin, then
	 * {@code (2d + 1)^3 - (2d - 1)^3}.
	 */
	public static long shellVolume(int distance) {
		if (distance <= 0) {
			return 1L;
		}
		long outer = 2L * distance + 1L;
		long inner = 2L * distance - 1L;
		return outer * outer * outer - inner * inner * inner;
	}

	/**
	 * The weight of every position within {@code radius} (inclusive): the denominator that turns a weighted visited
	 * count into a 0..1 ratio. Zero when the bands are empty or the radius is negative.
	 */
	public static double normalizer(int radius, List<AirPocketGroup> bands) {
		if (radius < 0 || bands == null) {
			return 0.0;
		}

		double total = 0.0;
		for (int distance = 0; distance <= radius; distance++) {
			int weight = weightFor(distance, bands);
			if (weight != 0) {
				total += (double) weight * (double) shellVolume(distance);
			}
		}

		return total;
	}
}
