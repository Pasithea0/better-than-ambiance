package com.pasithea0.betterthanambiance.config;

import net.minecraft.client.option.Option;
import net.minecraft.client.option.OptionBoolean;
import net.minecraft.client.option.OptionFloat;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the declared options: their ids are the keys of options.txt, and the families the options page shows are pairs
 * of a toggle and a volume. Only the option classes are touched here, so none of this needs a running game.
 */
class AmbianceOptionsTest {
	/** Families that get both a toggle and a volume, in the order the options page lists them. */
	private static final String[] AMBIENCE_FAMILIES = {
		"birds", "cicadas", "crows", "doves", "frogs", "owls", "seagulls",
		"whales", "wolves", "cave", "wind", "ocean", "suspense", "special"
	};

	/** Layers that have a volume as well as a toggle, but are not ambience families. */
	private static final String[] OTHER_PAIRED_LAYERS = {"thunder", "crickets", "underwater"};

	@Test
	void optionIdsAreUniqueAcrossTheClass() throws IllegalAccessException {
		List<String> ids = ids();
		Set<String> unique = new HashSet<>(ids);

		assertEquals(ids.size(), unique.size(), "duplicated option ids: " + ids);
		assertEquals(AmbianceOptions.optionCount(), ids.size(),
			"every declared option must be registered exactly once: " + ids);
	}

	@Test
	void everyDeclaredIdIsRegistered() {
		for (String id : new String[] {
			OptionIds.RAIN_ENABLED, OptionIds.THUNDER_ENABLED, OptionIds.CRICKETS_ENABLED
		}) {
			assertNotNull(AmbianceOptions.booleanOption(id), id + " is declared but not registered");
		}
		for (String family : AMBIENCE_FAMILIES) {
			assertNotNull(AmbianceOptions.booleanOption("betterthanambiance." + family + "Enabled"),
				family + " has no registered toggle");
			assertNotNull(AmbianceOptions.floatOption("betterthanambiance." + family + "Volume"),
				family + " has no registered volume");
		}
	}

	@Test
	void everyVolumeHasAMatchingToggle() {
		List<String> missing = new ArrayList<>();
		for (String family : pairedFamilies()) {
			String volumeId = "betterthanambiance." + family + "Volume";
			String enabledId = "betterthanambiance." + family + "Enabled";
			if (AmbianceOptions.floatOption(volumeId) == null) {
				missing.add(volumeId);
			}
			if (AmbianceOptions.booleanOption(enabledId) == null) {
				missing.add(enabledId);
			}
		}

		assertTrue(missing.isEmpty(), "a layer is missing half of its toggle/volume pair: " + missing);
	}

	@Test
	void defaultVolumesAreInsideTheUnitRange() throws IllegalAccessException {
		List<String> outOfRange = new ArrayList<>();
		for (Field field : optionFields()) {
			if (!(field.get(null) instanceof OptionFloat option)) {
				continue;
			}
			if (!(option.value >= 0.0f) || !(option.value <= 1.0f)) {
				outOfRange.add(option.id + "=" + option.value);
			}
		}

		assertTrue(outOfRange.isEmpty(), "volume defaults outside 0..1: " + outOfRange);
	}

	@Test
	void defaultsOfTheNewTogglesAreOn() throws IllegalAccessException {
		List<String> off = new ArrayList<>();
		for (String family : pairedFamilies()) {
			OptionBoolean toggle = AmbianceOptions.booleanOption("betterthanambiance." + family + "Enabled");
			if (toggle != null && !toggle.value) {
				off.add(toggle.id);
			}
		}

		assertTrue(off.isEmpty(), "a new family toggle defaults to off: " + off);
		assertTrue(AmbianceOptions.RAIN_ENABLED.value, "rain defaults to off");
	}

	private static List<String> pairedFamilies() {
		List<String> families = new ArrayList<>(List.of(AMBIENCE_FAMILIES));
		families.addAll(List.of(OTHER_PAIRED_LAYERS));
		return families;
	}

	private static List<String> ids() throws IllegalAccessException {
		List<String> ids = new ArrayList<>();
		for (Field field : optionFields()) {
			ids.add(((Option<?>) field.get(null)).id);
		}
		return ids;
	}

	/** Every declared option field, in source order. */
	private static List<Field> optionFields() {
		List<Field> fields = new ArrayList<>();
		for (Field field : AmbianceOptions.class.getDeclaredFields()) {
			int modifiers = field.getModifiers();
			if (!Modifier.isStatic(modifiers) || !Option.class.isAssignableFrom(field.getType())) {
				continue;
			}
			fields.add(field);
		}
		assertTrue(!fields.isEmpty(), "AmbianceOptions declares no options");
		return fields;
	}
}
