package com.pasithea0.betterthanambiance;

import com.pasithea0.betterthanambiance.sound.AmbianceSounds;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Keeps sounds.json and the sound id constants in step, and makes sure every file sounds.json points at is packaged.
 */
class SoundCatalogTest {
	private static final String SOUNDS_JSON = "/assets/betterthanambiance/sounds/sounds.json";
	private static final String SOUND_DIR = "/assets/betterthanambiance/sounds/";
	private static final Pattern OGG_REFERENCE = Pattern.compile("\"([A-Za-z0-9_]+\\.ogg)\"");

	@Test
	void everySoundConstantHasAnEntryInSoundsJson() throws IOException {
		String json = readResource(SOUNDS_JSON);

		List<String> missing = new ArrayList<>();
		for (String constant : soundConstants()) {
			String key = constant.substring(constant.indexOf(':') + 1);
			if (!json.contains("\"" + key + "\":")) {
				missing.add(key);
			}
		}

		assertTrue(missing.isEmpty(), "sound constants without a sounds.json entry: " + missing);
	}

	@Test
	void everyReferencedOggFileIsPackaged() throws IOException {
		String json = readResource(SOUNDS_JSON);

		List<String> missing = new ArrayList<>();
		Matcher matcher = OGG_REFERENCE.matcher(json);
		int referenced = 0;
		while (matcher.find()) {
			referenced++;
			String file = SOUND_DIR + matcher.group(1);
			try (InputStream in = SoundCatalogTest.class.getResourceAsStream(file)) {
				if (in == null) {
					missing.add(file);
				}
			}
		}

		assertTrue(referenced > 0, "sounds.json referenced no sound files at all");
		assertTrue(missing.isEmpty(), "files referenced by sounds.json but not packaged: " + missing);
	}

	@Test
	void soundConstantsAllUseTheModNamespace() throws IOException {
		for (String constant : soundConstants()) {
			assertTrue(constant.startsWith("betterthanambiance:"), constant + " is not in the betterthanambiance namespace");
		}
	}

	private static List<String> soundConstants() throws IOException {
		List<String> values = new ArrayList<>();
		for (Field field : AmbianceSounds.class.getDeclaredFields()) {
			int modifiers = field.getModifiers();
			if (!Modifier.isStatic(modifiers) || !Modifier.isFinal(modifiers) || !Modifier.isPublic(modifiers)) {
				continue;
			}
			if (field.getType() != String.class) {
				continue;
			}
			try {
				values.add((String) field.get(null));
			} catch (IllegalAccessException e) {
				throw new IOException("cannot read " + field.getName(), e);
			}
		}
		assertTrue(!values.isEmpty(), "AmbianceSounds declares no sound constants");
		return values;
	}

	private static String readResource(String path) throws IOException {
		try (InputStream in = SoundCatalogTest.class.getResourceAsStream(path)) {
			assertNotNull(in, "missing classpath resource " + path);
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}
