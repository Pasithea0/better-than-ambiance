package com.pasithea0.betterthanambiance.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The presets are full tables, so applying one must leave the settings matching exactly that preset, and any manual
 * change must break the match. Only option classes are touched here, so no game is needed.
 */
class AmbiencePresetTest {
	@AfterEach
	void restoreDefaults() {
		AmbiencePreset.REALISTIC.apply();
		AmbianceOptions.PRESET.set(AmbiencePreset.REALISTIC);
	}

	@Test
	void applyingAPresetMakesItTheActiveOne() {
		for (AmbiencePreset preset : AmbiencePreset.values()) {
			preset.apply();
			AmbianceOptions.PRESET.set(preset);

			assertTrue(preset.matches(), preset + " must match its own table");
			assertEquals(preset, AmbiencePreset.active(), preset + " must be the active preset");
		}
	}

	@Test
	void changingAnySettingFallsBackToCustom() {
		AmbiencePreset.RICH.apply();
		AmbianceOptions.PRESET.set(AmbiencePreset.RICH);
		assertEquals(AmbiencePreset.RICH, AmbiencePreset.active());

		AmbianceOptions.BIRDS_VOLUME.value = 0.11f;

		assertNull(AmbiencePreset.active(), "a hand-tuned value is Custom");
	}

	@Test
	void offSwitchesEveryLayerOff() {
		AmbiencePreset.OFF.apply();

		for (String family : new String[] {"rain", "thunder", "crickets", "underwater", "birds", "cicadas", "crows",
			"doves", "frogs", "owls", "seagulls", "whales", "wolves", "cave", "wind", "ocean", "suspense"}) {
			Object value = AmbianceOptions.value("betterthanambiance." + family + "Enabled");
			assertEquals(Boolean.FALSE, value, family + " must be off");
		}
	}

	@Test
	void weatherKeepsTheWeatherAndDropsTheCreatures() {
		AmbiencePreset.WEATHER.apply();

		assertEquals(Boolean.TRUE, AmbianceOptions.value(OptionIds.RAIN_ENABLED));
		assertEquals(Boolean.TRUE, AmbianceOptions.value(OptionIds.THUNDER_ENABLED));
		assertEquals(Boolean.FALSE, AmbianceOptions.value(OptionIds.BIRDS_ENABLED));
		assertEquals(Boolean.FALSE, AmbianceOptions.value(OptionIds.CRICKETS_ENABLED));
		assertEquals(Boolean.FALSE, AmbianceOptions.value(OptionIds.CAVE_ENABLED));
	}

	@Test
	void quietIsLowerThanRichEverywhereItSharesAFamily() {
		AmbiencePreset.RICH.apply();
		float richBirds = ((Number) AmbianceOptions.value(OptionIds.BIRDS_VOLUME)).floatValue();
		float richOcean = ((Number) AmbianceOptions.value(OptionIds.OCEAN_VOLUME)).floatValue();

		AmbiencePreset.QUIET.apply();
		float quietBirds = ((Number) AmbianceOptions.value(OptionIds.BIRDS_VOLUME)).floatValue();
		float quietOcean = ((Number) AmbianceOptions.value(OptionIds.OCEAN_VOLUME)).floatValue();

		assertTrue(quietBirds < richBirds, "quiet birds under rich birds");
		assertTrue(quietOcean < richOcean, "quiet ocean under rich ocean");
		assertFalse(quietBirds <= 0.0f, "quiet still plays something");
	}

	@Test
	void thePresetIsTheFirstRowAndItsLabelCanReadCustom() {
		assertEquals(OptionIds.PRESET, AmbianceOptions.PRESET.id);
		assertEquals(AmbiencePreset.REALISTIC, AmbianceOptions.PRESET.value);
		assertEquals("options.betterthanambiance.preset.custom", AmbiencePreset.displayKey(null));
		assertEquals("options.betterthanambiance.preset.rich", AmbiencePreset.displayKey(AmbiencePreset.RICH));
	}
}
