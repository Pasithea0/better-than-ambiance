package com.pasithea0.betterthanambiance.rain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The search volume around the player: which block offsets rain surfaces are looked for at.
 */
class RainSearchVolumeTest {
	@Test
	void theCentreAndTheAxisAlignedEdgeAreInside() {
		int radius = RainSearchVolume.RADIUS;

		assertTrue(RainSearchVolume.contains(0, 0, 0));
		assertTrue(RainSearchVolume.contains(radius, 0, 0));
		assertTrue(RainSearchVolume.contains(0, radius, 0));
		assertTrue(RainSearchVolume.contains(0, 0, radius));
		assertTrue(RainSearchVolume.contains(-radius, 0, 0));
		assertTrue(RainSearchVolume.contains(0, -radius, 0));
		assertTrue(RainSearchVolume.contains(0, 0, -radius));
	}

	@Test
	void theSphereIsInclusiveAtItsBoundary() {
		assertTrue(RainSearchVolume.contains(4, 4, 2)); // squared distance 36, exactly the radius
		assertFalse(RainSearchVolume.contains(4, 4, 3)); // 41
		assertTrue(RainSearchVolume.contains(5, 3, 1)); // 35
		assertFalse(RainSearchVolume.contains(5, 3, 2)); // 38
	}

	@Test
	void theCornersOfTheSearchCubeAreOutside() {
		int radius = RainSearchVolume.RADIUS;

		assertFalse(RainSearchVolume.contains(radius, radius, radius));
		assertFalse(RainSearchVolume.contains(radius, 1, radius));
	}

	@Test
	void theVolumeIsSymmetricAroundThePlayer() {
		int radius = RainSearchVolume.RADIUS;

		for (int dx = -radius; dx <= radius; dx++) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dz = -radius; dz <= radius; dz++) {
					boolean inside = RainSearchVolume.contains(dx, dy, dz);
					assertTrue(inside == RainSearchVolume.contains(-dx, -dy, -dz), "not symmetric at " + dx + "," + dy + "," + dz);
					assertTrue(inside == RainSearchVolume.contains(dz, dx, dy), "not rotationally symmetric at " + dx + "," + dy + "," + dz);
				}
			}
		}
	}
}
