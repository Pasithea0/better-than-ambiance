package com.pasithea0.betterthanambiance.ambient.environment;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Biome samples: the falloff with distance, and how several samples of the same biome merge into one volume.
 */
class BiomeMathTest {
	@Test
	void theCentreSampleIsWorthOne() {
		assertEquals(1.0, BiomeMath.distanceVolume(0.0, 5, 3), 1.0e-9);
		assertEquals(1.0, BiomeMath.distanceVolume(0.0, 2, 5), 1.0e-9);
	}

	@Test
	void theFalloffIsLinearAndReachesZeroAtTheEdgeOfTheGrid() {
		// 5 * 3 + 1 = 16, so a sample 8 blocks out is worth half and one 16 blocks out is worth nothing.
		assertEquals(0.5, BiomeMath.distanceVolume(8.0, 5, 3), 1.0e-9);
		assertEquals(0.0, BiomeMath.distanceVolume(16.0, 5, 3), 1.0e-9);
		assertEquals(0.0, BiomeMath.distanceVolume(40.0, 5, 3), 1.0e-9);
	}

	@Test
	void aCloserSampleIsAlwaysLouderThanAFartherOne() {
		double nearer = BiomeMath.distanceVolume(2.0, 5, 3);
		double farther = BiomeMath.distanceVolume(6.0, 5, 3);

		assertTrue(nearer > farther);
	}

	@Test
	void theHighestVolumeWinsWhenOneSampleIsKeptPerBiome() {
		Map<String, Double> volumes = new LinkedHashMap<>();

		BiomeMath.merge(volumes, "minecraft:plains", 0.4);
		BiomeMath.merge(volumes, "minecraft:plains", 0.9);
		BiomeMath.merge(volumes, "minecraft:plains", 0.6);

		assertEquals(0.9, volumes.get("minecraft:plains"), 1.0e-9);
	}

	@Test
	void aFainterSampleNeverOverwritesALouderOne() {
		Map<String, Double> volumes = new LinkedHashMap<>();

		BiomeMath.merge(volumes, "minecraft:desert", 0.75);
		BiomeMath.merge(volumes, "minecraft:desert", 0.25);

		assertEquals(0.75, volumes.get("minecraft:desert"), 1.0e-9);
	}

	@Test
	void distinctBiomesAllSurvive() {
		Map<String, Double> volumes = new LinkedHashMap<>();

		BiomeMath.merge(volumes, "minecraft:plains", 0.4);
		BiomeMath.merge(volumes, "minecraft:forest", 0.8);

		assertEquals(2, volumes.size());
		assertEquals(0.4, volumes.get("minecraft:plains"), 1.0e-9);
		assertEquals(0.8, volumes.get("minecraft:forest"), 1.0e-9);
	}

	@Test
	void aMissingBiomeKeyIsIgnored() {
		Map<String, Double> volumes = new LinkedHashMap<>();

		BiomeMath.merge(volumes, null, 1.0);

		assertTrue(volumes.isEmpty());
		assertFalse(volumes.containsKey(null));
	}
}
