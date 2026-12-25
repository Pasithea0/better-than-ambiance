package com.pasithea0.betterthanambiance.rain;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Keeps the rain material table honest: every sound it names exists, every material is either audible uncovered or
 * deliberately shield-only, and no two materials claim the same sound.
 */
class RainMaterialTest {
	private static final String SOUNDS_JSON = "/assets/betterthanambiance/sounds/sounds.json";

	@Test
	void everySoundIdIsAnEntryInSoundsJson() throws IOException {
		String json = readResource(SOUNDS_JSON);

		List<String> missing = new ArrayList<>();
		for (RainMaterial material : RainMaterial.values()) {
			for (String sound : soundsOf(material)) {
				String key = sound.substring(sound.indexOf(':') + 1);
				if (!json.contains("\"" + key + "\":")) {
					missing.add(material + " -> " + key);
				}
			}
		}

		assertTrue(missing.isEmpty(), "rain material sounds without a sounds.json entry: " + missing);
	}

	@Test
	void onlyTheShieldOnlyMaterialsAreSilentUncovered() {
		Set<RainMaterial> shieldOnly = EnumSet.of(RainMaterial.METAL_THIN, RainMaterial.FABRIC_THIN, RainMaterial.WOOD);

		for (RainMaterial material : RainMaterial.values()) {
			if (shieldOnly.contains(material)) {
				assertNull(material.uncoveredSound(), material + " should stay silent uncovered");
			} else {
				assertNotNull(material.uncoveredSound(), material + " should have an uncovered sound");
			}
			assertNotNull(material.coveredSound(), material + " should have a covered sound");
		}
	}

	@Test
	void soundForSwitchesOnTheCoveredFlag() {
		for (RainMaterial material : RainMaterial.values()) {
			assertEquals(material.uncoveredSound(), material.soundFor(false), material + " uncovered");
			assertEquals(material.coveredSound(), material.soundFor(true), material + " covered");
		}
	}

	@Test
	void everyFamilyIsItselfOrAMaterialWithBothSounds() {
		for (RainMaterial material : RainMaterial.values()) {
			RainMaterial family = material.family();

			assertNotNull(family, material + " has no family");
			if (family != material) {
				assertNotNull(family.uncoveredSound(), material + " folds onto a material without an uncovered sound");
				assertNotNull(family.coveredSound(), material + " folds onto a material without a covered sound");
			}
		}

		assertEquals(RainMaterial.METAL, RainMaterial.METAL_THIN.family());
		assertEquals(RainMaterial.FABRIC, RainMaterial.FABRIC_THIN.family());
		assertEquals(RainMaterial.STONE, RainMaterial.STONE.family());
	}

	@Test
	void noSoundIsClaimedByTwoMaterials() {
		Map<String, RainMaterial> owners = new HashMap<>();

		for (RainMaterial material : RainMaterial.values()) {
			for (String sound : new HashSet<>(soundsOf(material))) {
				RainMaterial owner = owners.putIfAbsent(sound, material);
				assertTrue(owner == null || owner == material,
					sound + " is claimed by both " + owner + " and " + material);
			}
		}
	}

	@Test
	void coveredVariantMeansTheShieldedSoundDiffers() {
		for (RainMaterial material : RainMaterial.values()) {
			boolean distinct = material.coveredSound() != null
				&& !material.coveredSound().equals(material.uncoveredSound());
			assertEquals(distinct, material.hasCoveredVariant(), material + " covered variant flag");
		}

		assertTrue(RainMaterial.METAL.hasCoveredVariant());
		assertTrue(RainMaterial.METAL_THIN.hasCoveredVariant());
		assertFalse(RainMaterial.FOLIAGE.hasCoveredVariant());
	}

	private static List<String> soundsOf(RainMaterial material) {
		List<String> sounds = new ArrayList<>(2);
		if (material.uncoveredSound() != null) {
			sounds.add(material.uncoveredSound());
		}
		if (material.coveredSound() != null) {
			sounds.add(material.coveredSound());
		}
		return sounds;
	}

	private static String readResource(String path) throws IOException {
		try (InputStream in = RainMaterialTest.class.getResourceAsStream(path)) {
			assertNotNull(in, "missing classpath resource " + path);
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}
