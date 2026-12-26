package com.pasithea0.betterthanambiance.ambient.environment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** BTA prefixes the dimension and adds variants, so the plain season word has to be recovered from its id. */
class SeasonNamesTest {
	@Test
	void dimensionPrefixedIdsReduceToTheSeason() {
		assertEquals("fall", SeasonNames.normalize("overworld.fall"));
		assertEquals("spring", SeasonNames.normalize("overworld.spring"));
		assertEquals("summer", SeasonNames.normalize("overworld.summer"));
		assertEquals("winter", SeasonNames.normalize("overworld.winter"));
	}

	@Test
	void variantsKeepTheirSeason() {
		assertEquals("winter", SeasonNames.normalize("overworld.winter_endless"));
		assertEquals("fall", SeasonNames.normalize("AUTUMN"));
	}

	@Test
	void dimensionsWithoutSeasonsAreNone() {
		assertEquals(SeasonNames.NONE, SeasonNames.normalize(null));
		assertEquals(SeasonNames.NONE, SeasonNames.normalize(""));
		assertEquals(SeasonNames.NONE, SeasonNames.normalize("overworld.hell"));
	}
}
