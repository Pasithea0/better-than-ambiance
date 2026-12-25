package com.pasithea0.betterthanambiance.ambient.surface;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rain surface geometry: which columns the scan walks and which blocks are close enough to be heard.
 */
class SurfaceScanTest {
	@Test
	void everyColumnOfTheSquareIsWalked() {
		assertTrue(SurfaceScan.columnInRange(0, 0, 6));
		assertTrue(SurfaceScan.columnInRange(6, 0, 6));
		assertTrue(SurfaceScan.columnInRange(-6, 0, 6));
		assertTrue(SurfaceScan.columnInRange(3, -5, 6));
		assertTrue(SurfaceScan.columnInRange(4, 4, 6)); // 32, inside even though the corner of the square is not
	}

	@Test
	void theCornersOfTheSquareAreSkippedBeforeTheWorldIsTouched() {
		assertFalse(SurfaceScan.columnInRange(5, 5, 6)); // 50
		assertFalse(SurfaceScan.columnInRange(6, 6, 6));
		assertFalse(SurfaceScan.columnInRange(7, 0, 6));
	}

	@Test
	void aNegativeRadiusWalksOnlyThePlayerColumn() {
		assertTrue(SurfaceScan.columnInRange(0, 0, -1));
		assertFalse(SurfaceScan.columnInRange(1, 0, -1));
	}

	@Test
	void theSearchSphereIsInclusiveAtItsBoundary() {
		assertTrue(SurfaceScan.withinRadius(0, 0, 0, 6));
		assertTrue(SurfaceScan.withinRadius(6, 0, 0, 6));
		assertTrue(SurfaceScan.withinRadius(0, -6, 0, 6));
		assertTrue(SurfaceScan.withinRadius(4, 4, 2, 6)); // 36, exactly the radius
	}

	@Test
	void aBlockFarEnoughBelowTheEyeIsOutOfEarshot() {
		assertFalse(SurfaceScan.withinRadius(4, 4, 3, 6)); // 41
		assertFalse(SurfaceScan.withinRadius(0, -7, 0, 6));
		assertFalse(SurfaceScan.withinRadius(6, 6, 0, 6));
	}

	@Test
	void theVerticalOffsetIsMeasuredToo() {
		// The same column offset can be inside or outside depending on the surface's height.
		assertTrue(SurfaceScan.withinRadius(3, -5, 0, 6)); // 34
		assertFalse(SurfaceScan.withinRadius(3, -6, 0, 6)); // 45
	}

	@Test
	void theSphereIsSymmetric() {
		for (int dx = -6; dx <= 6; dx++) {
			for (int dy = -6; dy <= 6; dy++) {
				for (int dz = -6; dz <= 6; dz++) {
					boolean inside = SurfaceScan.withinRadius(dx, dy, dz, 6);
					assertTrue(inside == SurfaceScan.withinRadius(-dx, -dy, -dz, 6), "not symmetric at " + dx + "," + dy + "," + dz);
				}
			}
		}
	}
}
