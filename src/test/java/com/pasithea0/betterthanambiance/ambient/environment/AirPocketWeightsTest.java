package com.pasithea0.betterthanambiance.ambient.environment;

import com.pasithea0.betterthanambiance.ambient.EngineScanSettings.AirPocketGroup;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The distance bands of the air pocket scan: which weight a block at a given distance carries, and how much weight the
 * whole scanned cube could possibly hold.
 */
class AirPocketWeightsTest {
	/** The table the shipped engine file uses: 4 blocks at 10, then 4 at 5, then 4 at 2, then 8 at 1. */
	private static List<AirPocketGroup> shippedBands() {
		return List.of(
			new AirPocketGroup(4, 10),
			new AirPocketGroup(4, 5),
			new AirPocketGroup(4, 2),
			new AirPocketGroup(8, 1)
		);
	}

	@Test
	void eachBandStartsWhereThePreviousOneStops() {
		List<AirPocketGroup> bands = shippedBands();

		assertEquals(10, AirPocketWeights.weightFor(0, bands));
		assertEquals(10, AirPocketWeights.weightFor(3, bands));
		assertEquals(5, AirPocketWeights.weightFor(4, bands));
		assertEquals(5, AirPocketWeights.weightFor(7, bands));
		assertEquals(2, AirPocketWeights.weightFor(8, bands));
		assertEquals(2, AirPocketWeights.weightFor(11, bands));
		assertEquals(1, AirPocketWeights.weightFor(12, bands));
		assertEquals(1, AirPocketWeights.weightFor(19, bands));
	}

	@Test
	void distancesPastTheLastBandWeighNothing() {
		List<AirPocketGroup> bands = shippedBands();

		assertEquals(0, AirPocketWeights.weightFor(20, bands));
		assertEquals(0, AirPocketWeights.weightFor(40, bands));
	}

	@Test
	void anEmptyTableAndNegativeDistancesWeighNothing() {
		assertEquals(0, AirPocketWeights.weightFor(0, List.of()));
		assertEquals(0, AirPocketWeights.weightFor(0, null));
		assertEquals(0, AirPocketWeights.weightFor(-1, shippedBands()));
	}

	@Test
	void aBandOfZeroWidthIsSkippedInsteadOfSwallowingTheDistance() {
		List<AirPocketGroup> bands = List.of(new AirPocketGroup(0, 99), new AirPocketGroup(4, 7));

		assertEquals(7, AirPocketWeights.weightFor(0, bands));
		assertEquals(7, AirPocketWeights.weightFor(3, bands));
		assertEquals(0, AirPocketWeights.weightFor(4, bands));
	}

	@Test
	void theShellAtADistanceIsTheCubeAroundIt() {
		assertEquals(1L, AirPocketWeights.shellVolume(0));
		assertEquals(26L, AirPocketWeights.shellVolume(1)); // 3^3 - 1
		assertEquals(98L, AirPocketWeights.shellVolume(2)); // 5^3 - 3^3
		assertEquals(218L, AirPocketWeights.shellVolume(3)); // 7^3 - 5^3
	}

	@Test
	void theShellsAddUpToTheWholeCube() {
		long total = 0L;
		for (int distance = 0; distance <= 4; distance++) {
			total += AirPocketWeights.shellVolume(distance);
		}

		assertEquals(9L * 9L * 9L, total);
	}

	@Test
	void theNormalizerIsTheWeightedCube() {
		List<AirPocketGroup> bands = List.of(new AirPocketGroup(4, 10));

		assertEquals(10.0, AirPocketWeights.normalizer(0, bands), 1.0e-9);
		assertEquals(10.0 + 10.0 * 26.0, AirPocketWeights.normalizer(1, bands), 1.0e-9);
		assertEquals(10.0 * 343.0, AirPocketWeights.normalizer(3, bands), 1.0e-9);
	}

	@Test
	void bandsStopCountingPastTheirReach() {
		List<AirPocketGroup> bands = shippedBands();

		assertEquals(AirPocketWeights.normalizer(19, bands), AirPocketWeights.normalizer(40, bands), 1.0e-9);
	}

	@Test
	void theNormalizerOfAnEmptyTableOrInvalidRadiusIsZero() {
		assertEquals(0.0, AirPocketWeights.normalizer(40, List.of()), 1.0e-9);
		assertEquals(0.0, AirPocketWeights.normalizer(-1, shippedBands()), 1.0e-9);
		assertEquals(0.0, AirPocketWeights.normalizer(0, null), 1.0e-9);
	}
}
