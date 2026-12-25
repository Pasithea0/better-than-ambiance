package com.pasithea0.betterthanambiance.ambient.environment;

import com.pasithea0.betterthanambiance.ambient.EngineScanSettings.AirPocketGroup;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The block feature tally of the air pocket scan: every face the fill stops at adds its band weight to each group
 * that holds it, and a group's strength is that sum over the normalizer of the scanned cube.
 *
 * <p>This is the path a liquid now takes. Water used to be passable, so the fill walked through it and never reached
 * a water face; with the fill stopping at liquids, every liquid face on the frontier is collected here and the water
 * blockgroup reports a real strength.</p>
 */
class AirFeaturesTest {
	/** The table the shipped engine file uses: 4 blocks at 10, then 4 at 5, then 4 at 2, then 8 at 1. */
	private static List<AirPocketGroup> shippedBands() {
		return List.of(
			new AirPocketGroup(4, 10),
			new AirPocketGroup(4, 5),
			new AirPocketGroup(4, 2),
			new AirPocketGroup(8, 1)
		);
	}

	/** The shipped scan: air-distance 40 with those bands, so the denominator of every strength is fixed at 83326. */
	private static double shippedNormalizer() {
		return AirPocketWeights.normalizer(40, shippedBands());
	}

	@Test
	void aPocketThatEndsOnLiquidFacesReportsWater() {
		List<AirPocketGroup> bands = shippedBands();
		double[] counts = new double[]{0.0};
		int[] water = {0};

		// A pocket that ends on water instead of rock: nine water faces one block under the eye, every one of them at
		// Chebyshev distance 2, so each carries the innermost band's weight of 10.
		for (int face = 0; face < 9; face++) {
			AirFeatures.add(counts, water, 2, bands);
		}

		assertEquals(90.0, counts[0], 1.0e-9, "nine water faces in the innermost band");

		double strength = AirFeatures.strength(counts[0], shippedNormalizer());
		assertTrue(strength > 0.0, "a fill that stops on water has to report water");
		assertEquals(90.0 / shippedNormalizer(), strength, 1.0e-12);
	}

	@Test
	void everyFaceIsWeightedByTheSameDistanceBandsAsTheAir() {
		List<AirPocketGroup> bands = shippedBands();
		double[] counts = new double[]{0.0};
		int[] water = {0};

		AirFeatures.add(counts, water, 0, bands);
		AirFeatures.add(counts, water, 5, bands);
		AirFeatures.add(counts, water, 9, bands);
		AirFeatures.add(counts, water, 15, bands);

		assertEquals(10.0 + 5.0 + 2.0 + 1.0, counts[0], 1.0e-9);
	}

	@Test
	void aFacePastTheLastBandAddsNothing() {
		List<AirPocketGroup> bands = shippedBands();
		double[] counts = new double[]{0.0};

		AirFeatures.add(counts, new int[]{0}, 20, bands);
		AirFeatures.add(counts, new int[]{0}, 40, bands);

		assertEquals(0.0, counts[0], 1.0e-9);
	}

	@Test
	void aFaceInTwoGroupsCountsForBoth() {
		double[] counts = new double[2];

		AirFeatures.add(counts, new int[]{0, 1}, 4, shippedBands());

		assertEquals(5.0, counts[0], 1.0e-9);
		assertEquals(5.0, counts[1], 1.0e-9);
	}

	@Test
	void aFaceInNoGroupAddsNothingAndAnEmptyTallyIsHarmless() {
		double[] counts = new double[]{0.0};

		AirFeatures.add(counts, null, 0, shippedBands());
		AirFeatures.add(counts, new int[0], 0, shippedBands());
		AirFeatures.add(counts, new int[]{0}, 0, null);
		AirFeatures.add(null, new int[]{0}, 0, shippedBands());

		assertEquals(0.0, counts[0], 1.0e-9);
	}

	@Test
	void aSeaHorizonLandsWhereTheWaterGatesExpectIt() {
		List<AirPocketGroup> bands = shippedBands();
		double[] counts = new double[]{0.0};
		int[] water = {0};

		// The faces an eye two blocks above an open sea sees before the 8000 position cap pulls the fill up short: a
		// square of water out to Chebyshev 11, every face at max(horizontal distance, 2). The bands cut that square
		// into the 7x7 at distance 0..3, the ring out to 15x15 at 4..7, and the ring out to 23x23 at 8..11.
		int faces = 0;
		for (int dx = -11; dx <= 11; dx++) {
			for (int dz = -11; dz <= 11; dz++) {
				AirFeatures.add(counts, water, Math.max(Math.max(Math.abs(dx), Math.abs(dz)), 2), bands);
				faces++;
			}
		}

		assertEquals(23 * 23, faces);
		assertEquals(49.0 * 10.0 + 176.0 * 5.0 + 304.0 * 2.0, counts[0], 1.0e-9, "a horizon of water faces");

		double strength = AirFeatures.strength(counts[0], shippedNormalizer());
		assertEquals(1978.0 / 83326.0, strength, 1.0e-12);
		assertEquals(0.0237, strength, 0.0001, "an open sea reads a little under two and a half percent of the cube");
		assertTrue(strength > 0.02, "an open sea has to read as more than a puddle");
	}

	@Test
	void strengthIsTheShareOfTheCubeAndIsClamped() {
		double normalizer = shippedNormalizer();

		assertEquals(0.0, AirFeatures.strength(0.0, normalizer), 1.0e-12);
		assertEquals(0.5, AirFeatures.strength(normalizer / 2.0, normalizer), 1.0e-12);
		assertEquals(1.0, AirFeatures.strength(normalizer * 3.0, normalizer), 1.0e-12);
		assertEquals(0.0, AirFeatures.strength(-5.0, normalizer), 1.0e-12, "a tally cannot be negative");
		assertEquals(0.0, AirFeatures.strength(10.0, 0.0), 1.0e-12, "no denominator, no strength");
		assertEquals(0.0, AirFeatures.strength(10.0, -1.0), 1.0e-12);
	}
}
