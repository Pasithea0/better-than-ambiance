package com.pasithea0.betterthanambiance.underwater;

import com.pasithea0.betterthanambiance.sound.AmbianceSounds;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnderwaterSoundTest {
	private static final String SOUNDS_JSON = "/assets/betterthanambiance/sounds/sounds.json";

	@Test
	void everySoundIdHasAnEntryInSoundsJson() throws IOException {
		String json = readSoundsJson();

		List<String> missing = new ArrayList<>();
		for (UnderwaterSound sound : UnderwaterSound.values()) {
			if (!hasEntry(json, sound.id())) {
				missing.add(sound.id());
			}
		}

		assertTrue(missing.isEmpty(), "underwater sound ids without a sounds.json entry: " + missing);
	}

	@Test
	void theLoopSoundIdHasAnEntryInSoundsJson() throws IOException {
		assertTrue(hasEntry(readSoundsJson(), AmbianceSounds.UNDERWATER_AMBIENCE));
	}

	@Test
	void noTwoSoundsShareAnId() {
		Set<String> ids = new HashSet<>();

		for (UnderwaterSound sound : UnderwaterSound.values()) {
			assertTrue(ids.add(sound.id()), "duplicate underwater sound id: " + sound.id());
		}
	}

	@Test
	void everySoundIdIsInTheModNamespace() {
		for (UnderwaterSound sound : UnderwaterSound.values()) {
			assertTrue(sound.id().startsWith("betterthanambiance:"), sound.id() + " is not in the betterthanambiance namespace");
		}
	}

	@Test
	void groupsHaveTheExpectedSizes() {
		assertEquals(7, UnderwaterSound.of(UnderwaterSound.Group.ADDITION).size());
		assertEquals(8, UnderwaterSound.of(UnderwaterSound.Group.RARE).size());
		assertEquals(4, UnderwaterSound.of(UnderwaterSound.Group.ULTRA_RARE).size());
	}

	@Test
	void everySoundIsListedInItsOwnGroup() {
		int listed = 0;

		for (UnderwaterSound.Group group : UnderwaterSound.Group.values()) {
			for (UnderwaterSound sound : UnderwaterSound.of(group)) {
				assertEquals(group, sound.group(), sound + " is listed under the wrong group");
				listed++;
			}
		}

		assertEquals(UnderwaterSound.values().length, listed);
	}

	@Test
	void groupSchedulesMatchTheMixTable() {
		assertEquals(0.70f, UnderwaterSound.Group.ADDITION.chance());
		assertEquals(80, UnderwaterSound.Group.ADDITION.minIntervalTicks());
		assertEquals(140, UnderwaterSound.Group.ADDITION.maxIntervalTicks());

		assertEquals(0.09f, UnderwaterSound.Group.RARE.chance());
		assertEquals(160, UnderwaterSound.Group.RARE.minIntervalTicks());
		assertEquals(260, UnderwaterSound.Group.RARE.maxIntervalTicks());

		assertEquals(0.01f, UnderwaterSound.Group.ULTRA_RARE.chance());
		assertEquals(320, UnderwaterSound.Group.ULTRA_RARE.minIntervalTicks());
		assertEquals(520, UnderwaterSound.Group.ULTRA_RARE.maxIntervalTicks());
	}

	@Test
	void baseVolumesMatchTheMixTable() {
		assertEquals(1.0f, UnderwaterSound.BUBBLES_1.baseVolume());
		assertEquals(1.0f, UnderwaterSound.BUBBLES_2.baseVolume());
		assertEquals(1.0f, UnderwaterSound.BUBBLES_3.baseVolume());
		assertEquals(1.0f, UnderwaterSound.BUBBLES_4.baseVolume());
		assertEquals(1.0f, UnderwaterSound.BUBBLES_5.baseVolume());
		assertEquals(1.0f, UnderwaterSound.BUBBLES_6.baseVolume());
		assertEquals(1.0f, UnderwaterSound.UNDERWATER_ANIMAL_1.baseVolume());

		assertEquals(0.45f, UnderwaterSound.BASS_WHALE_1.baseVolume());
		assertEquals(0.50f, UnderwaterSound.BASS_WHALE_2.baseVolume());
		assertEquals(0.70f, UnderwaterSound.CRACKLES_1.baseVolume());
		assertEquals(1.0f, UnderwaterSound.CRACKLES_2.baseVolume());
		assertEquals(0.50f, UnderwaterSound.DRIPLETS_1.baseVolume());
		assertEquals(0.50f, UnderwaterSound.DRIPLETS_2.baseVolume());
		assertEquals(1.0f, UnderwaterSound.EARTH_CRACK.baseVolume());
		assertEquals(1.0f, UnderwaterSound.UNDERWATER_ANIMAL_2.baseVolume());

		assertEquals(1.0f, UnderwaterSound.DARK_1.baseVolume());
		assertEquals(0.70f, UnderwaterSound.DARK_2.baseVolume());
		assertEquals(1.0f, UnderwaterSound.DARK_3.baseVolume());
		assertEquals(1.0f, UnderwaterSound.DARK_4.baseVolume());
	}

	@Test
	void everyBaseVolumeIsAudible() {
		for (UnderwaterSound sound : UnderwaterSound.values()) {
			assertTrue(sound.baseVolume() > 0.0f, sound + " has a silent base volume");
			assertTrue(sound.baseVolume() <= 1.0f, sound + " has a base volume above 1");
		}
	}

	@Test
	void randomOnlyReturnsSoundsFromTheAskedGroup() {
		Random random = new Random(4711);
		List<UnderwaterSound> addition = UnderwaterSound.of(UnderwaterSound.Group.ADDITION);

		for (int draw = 0; draw < 200; draw++) {
			UnderwaterSound sound = UnderwaterSound.random(UnderwaterSound.Group.ADDITION, random);
			assertNotNull(sound);
			assertTrue(addition.contains(sound), sound + " is not in ADDITION");
		}
	}

	@Test
	void everyGroupHasAtLeastOneSound() {
		for (UnderwaterSound.Group group : UnderwaterSound.Group.values()) {
			assertFalse(UnderwaterSound.of(group).isEmpty(), group + " has no sounds");
			assertNotNull(UnderwaterSound.random(group, new Random(1)));
		}
	}

	private static boolean hasEntry(String json, String soundEventId) {
		String key = soundEventId.substring(soundEventId.indexOf(':') + 1);
		return json.contains("\"" + key + "\":");
	}

	private static String readSoundsJson() throws IOException {
		try (InputStream in = UnderwaterSoundTest.class.getResourceAsStream(SOUNDS_JSON)) {
			assertNotNull(in, "missing classpath resource " + SOUNDS_JSON);
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}
