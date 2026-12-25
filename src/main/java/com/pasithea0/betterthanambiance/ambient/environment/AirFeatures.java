package com.pasithea0.betterthanambiance.ambient.environment;

import com.pasithea0.betterthanambiance.ambient.EngineScanSettings.AirPocketGroup;

import java.util.List;

/**
 * The block feature tally of the air pocket scan, kept free of Minecraft types so the arithmetic can be tested.
 *
 * <p>Every position the fill refuses to enter is a face: solid rock, or a liquid, which the fill stops at too. A face
 * adds the weight of its distance band (see {@link AirPocketWeights}) to every group that holds its block, and a
 * group's strength is what its faces collected over the weight of the whole reachable cube, clamped to 0..1. A face
 * close to the eye therefore counts for far more than the same face at the edge of the scan, which is what makes a
 * pond at the player's feet louder than a sea on the horizon.</p>
 */
public final class AirFeatures {
	private AirFeatures() {
	}

	/**
	 * Adds one frontier face to every group that holds it. A face past the last band weighs nothing, exactly like a
	 * position the fill never reached, and a block in no group adds nothing at all.
	 */
	public static void add(double[] counts, int[] groupIndexes, int distance, List<AirPocketGroup> bands) {
		if (counts == null || groupIndexes == null || groupIndexes.length == 0) {
			return;
		}

		int weight = AirPocketWeights.weightFor(distance, bands);
		if (weight == 0) {
			return;
		}

		for (int index : groupIndexes) {
			counts[index] += weight;
		}
	}

	/**
	 * The 0..1 strength of one group: the weight its faces collected over the normalizer. Zero when the normalizer
	 * is zero, so an empty band table cannot divide by nothing.
	 */
	public static double strength(double count, double normalizer) {
		if (normalizer <= 0.0) {
			return 0.0;
		}

		double value = count / normalizer;
		if (value <= 0.0) {
			return 0.0;
		}
		return value >= 1.0 ? 1.0 : value;
	}
}
