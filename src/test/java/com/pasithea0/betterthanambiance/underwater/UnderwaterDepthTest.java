package com.pasithea0.betterthanambiance.underwater;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.function.IntPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnderwaterDepthTest {
	@Test
	void thresholdsStayAtFiveAndTwentyBlocks() {
		assertEquals(5, UnderwaterDepth.MIN_DEPTH);
		assertEquals(20, UnderwaterDepth.FULL_DEPTH);
	}

	@Test
	void volumeIsSilentUpToTheMinimumDepth() {
		assertEquals(0.0f, UnderwaterDepth.volumeForDepth(-3));
		assertEquals(0.0f, UnderwaterDepth.volumeForDepth(0));
		assertEquals(0.0f, UnderwaterDepth.volumeForDepth(1));
		assertEquals(0.0f, UnderwaterDepth.volumeForDepth(4));
		assertEquals(0.0f, UnderwaterDepth.volumeForDepth(5));
	}

	@Test
	void volumeRampsLinearlyBetweenFiveAndTwentyBlocks() {
		float atTwelve = UnderwaterDepth.volumeForDepth(12);
		float atThirteen = UnderwaterDepth.volumeForDepth(13);

		assertTrue(atTwelve > 0.0f, "depth 12 should be audible");
		assertTrue(atTwelve < 1.0f, "depth 12 should not be at full volume");
		assertTrue(atThirteen > atTwelve, "depth 13 should be louder than depth 12");
		assertEquals(7.0f / 15.0f, atTwelve, 1e-6f);
		assertEquals(8.0f / 15.0f, atThirteen, 1e-6f);
	}

	@Test
	void volumeIsFullFromTheFullDepthDown() {
		assertEquals(1.0f, UnderwaterDepth.volumeForDepth(20));
		assertEquals(1.0f, UnderwaterDepth.volumeForDepth(21));
		assertEquals(1.0f, UnderwaterDepth.volumeForDepth(40));
		assertTrue(UnderwaterDepth.volumeForDepth(19) < 1.0f, "depth 19 is still below full volume");
	}

	@Test
	void volumeNeverDropsAsTheDepthGrows() {
		float previous = UnderwaterDepth.volumeForDepth(-10);
		for (int depth = -10; depth <= 60; depth++) {
			float volume = UnderwaterDepth.volumeForDepth(depth);
			assertTrue(volume >= previous, "volume dropped at depth " + depth);
			assertTrue(volume >= 0.0f && volume <= 1.0f, "volume out of range at depth " + depth + ": " + volume);
			previous = volume;
		}
	}

	@Test
	void waterAboveCountsUntilTheFirstNonWaterBlock() {
		IntPredicate waterAt11To13 = Set.of(11, 12, 13)::contains;

		assertEquals(3, UnderwaterDepth.waterAbove(10, 64, waterAt11To13));
	}

	@Test
	void waterAboveIsZeroWhenTheBlockAboveIsNotWater() {
		IntPredicate waterOnlyAt12 = Set.of(12)::contains;

		assertEquals(0, UnderwaterDepth.waterAbove(10, 64, waterOnlyAt12));
	}

	@Test
	void waterAboveStopsAtAWallOfNonWater() {
		IntPredicate waterAt11And13 = Set.of(11, 13)::contains;

		assertEquals(1, UnderwaterDepth.waterAbove(10, 64, waterAt11And13));
	}

	@Test
	void waterAboveStopsAtTheTopOfTheWorld() {
		assertEquals(1, UnderwaterDepth.waterAbove(2, 4, y -> true));
		assertEquals(2, UnderwaterDepth.waterAbove(2, 5, y -> true));
		assertEquals(0, UnderwaterDepth.waterAbove(4, 4, y -> true));
	}

	@Test
	void aHeadInWaterUnderOpenAirIsAtDepthOne() {
		int eyeY = 40;

		// The eye block is water, the block above is air: nothing to count above, so the depth is the eye block alone.
		int depth = 1 + UnderwaterDepth.waterAbove(eyeY, 64, y -> false);

		assertEquals(1, depth);
		assertEquals(0.0f, UnderwaterDepth.volumeForDepth(depth), "a head just under the surface stays silent");
	}

	@Test
	void aWaterColumnAboveTheHeadAddsToTheDepth() {
		int eyeY = 40;
		IntPredicate waterAt41To45 = Set.of(41, 42, 43, 44, 45)::contains;

		assertEquals(6, 1 + UnderwaterDepth.waterAbove(eyeY, 64, waterAt41To45));
	}
}
