package com.pasithea0.betterthanambiance;

import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import com.pasithea0.betterthanambiance.config.OptionIds;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the option ids: they are the keys of options.txt, so they must stay unique and translated.
 */
class OptionIdsTest {
	/**
	 * The fallback language. A key missing here is a key the game cannot show, so every id must be translated in it.
	 * Other languages fall back to it per key, and are free to lag behind.
	 */
	private static final String FALLBACK_LANGUAGE = "/assets/betterthanambiance/lang/en_US/en_US.lang";
	private static final String[] OTHER_LANGUAGES = {
		"/assets/betterthanambiance/lang/fr_FR/fr_FR.lang"
	};

	@Test
	void idsAreUnique() throws IOException {
		List<String> ids = optionIds();
		Set<String> unique = new HashSet<>(ids);

		assertEquals(ids.size(), unique.size(), "duplicated option ids: " + ids);
		assertEquals(AmbianceOptions.optionCount(), ids.size(),
			"every id must belong to exactly one registered option, found " + ids.size() + ": " + ids);
	}

	@Test
	void everyIdIsTranslated() throws IOException {
		List<String> ids = optionIds();
		String lang = readResource(FALLBACK_LANGUAGE);
		List<String> missing = new ArrayList<>();
		for (String id : ids) {
			if (!hasTranslation(lang, id)) {
				missing.add(id);
			}
		}

		assertTrue(missing.isEmpty(), FALLBACK_LANGUAGE + " has no translation for: " + missing);
	}

	/** A translation for an id that no longer exists is dead weight, and usually a rename gone wrong. */
	@Test
	void everyTranslationBelongsToAKnownId() throws IOException {
		Set<String> ids = new HashSet<>(optionIds());
		for (String language : OTHER_LANGUAGES) {
			List<String> unknown = new ArrayList<>();
			for (String key : translatedIds(readResource(language))) {
				if (!ids.contains(key)) {
					unknown.add(key);
				}
			}
			assertTrue(unknown.isEmpty(), language + " translates ids that no option declares: " + unknown);
		}
	}

	private static boolean hasTranslation(String lang, String id) {
		return lang.contains("\noptions." + id + "=") || lang.startsWith("options." + id + "=");
	}

	private static List<String> translatedIds(String lang) {
		List<String> ids = new ArrayList<>();
		for (String line : lang.split("\n")) {
			if (!line.startsWith("options.betterthanambiance.")) {
				continue;
			}
			int equals = line.indexOf('=');
			if (equals > 0) {
				ids.add(line.substring("options.".length(), equals));
			}
		}
		return ids;
	}

	@Test
	void everyIdUsesTheModNamespace() throws IOException {
		for (String id : optionIds()) {
			assertTrue(id.startsWith("betterthanambiance."), id + " is not in the betterthanambiance namespace");
		}
	}

	private static List<String> optionIds() throws IOException {
		List<String> values = new ArrayList<>();
		for (Field field : OptionIds.class.getDeclaredFields()) {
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
		assertTrue(!values.isEmpty(), "OptionIds declares no ids");
		return values;
	}

	private static String readResource(String path) throws IOException {
		try (InputStream in = OptionIdsTest.class.getResourceAsStream(path)) {
			assertNotNull(in, "missing classpath resource " + path);
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}
