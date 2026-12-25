package com.pasithea0.betterthanambiance.ambient.environment;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.function.IntPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WaterDepthTest {
	@Test
	void waterAboveCountsUntilTheFirstNonWaterBlock() {
		IntPredicate waterAt11To13 = Set.of(11, 12, 13)::contains;

		assertEquals(3, WaterDepth.waterAbove(10, 64, waterAt11To13));
	}

	@Test
	void waterAboveIsZeroWhenTheBlockAboveIsNotWater() {
		IntPredicate waterOnlyAt12 = Set.of(12)::contains;

		assertEquals(0, WaterDepth.waterAbove(10, 64, waterOnlyAt12));
	}

	@Test
	void waterAboveStopsAtAWallOfNonWater() {
		IntPredicate waterAt11And13 = Set.of(11, 13)::contains;

		assertEquals(1, WaterDepth.waterAbove(10, 64, waterAt11And13));
	}

	@Test
	void waterAboveStopsAtTheTopOfTheWorld() {
		assertEquals(1, WaterDepth.waterAbove(2, 4, y -> true));
		assertEquals(2, WaterDepth.waterAbove(2, 5, y -> true));
		assertEquals(0, WaterDepth.waterAbove(4, 4, y -> true));
	}

	@Test
	void aHeadInWaterUnderOpenAirIsAtDepthOne() {
		// The eye block is water, the block above is air: nothing to count above, so the depth is the eye block alone.
		assertEquals(1, 1 + WaterDepth.waterAbove(40, 64, y -> false));
	}

	@Test
	void aWaterColumnAboveTheHeadAddsToTheDepth() {
		IntPredicate waterAt41To45 = Set.of(41, 42, 43, 44, 45)::contains;

		assertEquals(6, 1 + WaterDepth.waterAbove(40, 64, waterAt41To45));
	}
}
