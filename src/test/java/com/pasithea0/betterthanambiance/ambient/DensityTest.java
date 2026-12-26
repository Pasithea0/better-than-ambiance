package com.pasithea0.betterthanambiance.ambient;

import com.pasithea0.betterthanambiance.config.OptionIds;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The frequency sliders are per page category, so the mapping from a sound's family to its category is the part that
 * must not drift: a creature counted as water would answer the wrong slider.
 */
class DensityTest {
	@Test
	void everyFamilyAnswersItsCategory() {
		assertEquals(OptionIds.WEATHER_FREQUENCY, Density.optionFor("betterthanambiance.rainVolume"));
		assertEquals(OptionIds.WEATHER_FREQUENCY, Density.optionFor("betterthanambiance.windVolume"));
		assertEquals(OptionIds.CREATURES_FREQUENCY, Density.optionFor("betterthanambiance.birdsVolume"));
		assertEquals(OptionIds.CREATURES_FREQUENCY, Density.optionFor("betterthanambiance.wolvesVolume"));
		assertEquals(OptionIds.CREATURES_FREQUENCY, Density.optionFor("betterthanambiance.cricketsVolume"));
		assertEquals(OptionIds.WATER_FREQUENCY, Density.optionFor("betterthanambiance.oceanVolume"));
		assertEquals(OptionIds.WATER_FREQUENCY, Density.optionFor("betterthanambiance.underwaterVolume"));
		assertEquals(OptionIds.CAVE_FREQUENCY, Density.optionFor("betterthanambiance.caveVolume"));
		assertEquals(OptionIds.CAVE_FREQUENCY, Density.optionFor("betterthanambiance.suspenseVolume"));
	}

	@Test
	void anIdOutsideTheFamiliesAnswersNothing() {
		assertNull(Density.optionFor(null));
		assertNull(Density.optionFor("betterthanambiance.preset"));
		assertNull(Density.optionFor("birdsVolume"));
		assertNull(Density.optionFor("othermod.birdsVolume"));
	}

	@Test
	void theSliderScalesTheGapsBothWays() {
		assertEquals(300.0, Density.ticks(300.0, 1.0f), 1.0e-9);
		assertEquals(150.0, Density.ticks(300.0, 2.0f), 1.0e-9);
		assertEquals(1200.0, Density.ticks(300.0, 0.25f), 1.0e-9);
		assertEquals(300.0 / (double) 1.4f, Density.ticks(300.0, 1.4f), 1.0e-9);
	}

	@Test
	void nonsenseValuesFallBackToNormal() {
		assertEquals(Density.NORMAL, Density.clamp(Float.NaN));
		assertEquals(Density.NORMAL, Density.clamp(0.0f));
		assertEquals(Density.NORMAL, Density.clamp(-3.0f));
		assertEquals(Density.FASTEST, Density.clamp(9.0f));
		assertEquals(Density.SLOWEST, Density.clamp(0.01f));
		assertEquals(1.0, Density.ticks(1.0, 9.0f), 1.0e-9);
	}
}
