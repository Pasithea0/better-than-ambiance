package com.pasithea0.betterthanambiance.ambient.environment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The air arithmetic: the filled ratio, the sky bonus, and the band that maps the raw number onto 0..1.
 */
class AirMathTest {
	@Test
	void theRatioIsTheVisitedWeightOverTheWholeCube() {
		assertEquals(0.5, AirMath.ratio(500.0, 1000.0), 1.0e-9);
		assertEquals(0.0, AirMath.ratio(500.0, 0.0), 1.0e-9);
		assertEquals(0.0, AirMath.ratio(0.0, 1000.0), 1.0e-9);
	}

	@Test
	void theSkyBonusGrowsByOneWeightPerBlockCloserThanTheCutoff() {
		assertEquals(14.0, AirMath.skyBonus(0.0, 13), 1.0e-9);
		assertEquals(9.0, AirMath.skyBonus(5.0, 13), 1.0e-9);
		assertEquals(1.0, AirMath.skyBonus(13.0, 13), 1.0e-9);
	}

	@Test
	void nothingPastTheSkyCutoffEarnsABonus() {
		assertEquals(0.0, AirMath.skyBonus(14.0, 13), 1.0e-9);
		assertEquals(0.0, AirMath.skyBonus(40.0, 13), 1.0e-9);
	}

	@Test
	void theRawNumberIsTheRatioPlusTheBonus() {
		assertEquals(0.5, AirMath.raw(0.5, 0.0), 1.0e-9);
		assertEquals(2.5, AirMath.raw(0.5, 2.0), 1.0e-9);
	}

	@Test
	void belowTheMinimumIsZeroAndAboveTheMaximumIsOne() {
		assertEquals(0.0, AirMath.value(0.0, 0.01, 0.07), 1.0e-9);
		assertEquals(0.0, AirMath.value(0.01, 0.01, 0.07), 1.0e-9);
		assertEquals(1.0, AirMath.value(0.07, 0.01, 0.07), 1.0e-9);
		assertEquals(1.0, AirMath.value(9.0, 0.01, 0.07), 1.0e-9);
	}

	@Test
	void betweenTheBandTheMappingIsLinear() {
		assertEquals(0.5, AirMath.value(0.04, 0.01, 0.07), 1.0e-9);
		assertEquals(0.25, AirMath.value(0.025, 0.01, 0.07), 1.0e-9);
	}

	@Test
	void anInvertedBandBecomesAStep() {
		assertEquals(0.0, AirMath.value(0.05, 0.07, 0.07), 1.0e-9);
		assertEquals(1.0, AirMath.value(0.07, 0.07, 0.07), 1.0e-9);
	}

	@Test
	void theWholeChainIsRatioThenBonusThenBand() {
		// 10 of 1000 weight is a ratio of 0.01, the bonus adds 0.03, and 0.04 sits halfway through 0.01..0.07.
		assertEquals(0.5, AirMath.value(10.0, 1000.0, 0.03, 0.01, 0.07), 1.0e-9);
	}

	@Test
	void aCrampedCaveWithNoSkyBonusStaysAtTheBottom() {
		assertEquals(0.0, AirMath.value(10.0, 1000000.0, 0.0, 0.01, 0.07), 1.0e-9);
	}
}
