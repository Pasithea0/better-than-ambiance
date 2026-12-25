package com.pasithea0.betterthanambiance;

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
	private static final String[] LANGUAGES = {
		"/assets/betterthanambiance/lang/en_US/en_US.lang",
		"/assets/betterthanambiance/lang/fr_FR/fr_FR.lang"
	};

	@Test
	void idsAreUnique() throws IOException {
		List<String> ids = optionIds();
		Set<String> unique = new HashSet<>(ids);

		assertEquals(ids.size(), unique.size(), "duplicated option ids: " + ids);
		assertTrue(ids.size() == 25, "expected 25 option ids, found " + ids.size());
	}

	@Test
	void everyIdIsTranslated() throws IOException {
		List<String> ids = optionIds();

		for (String language : LANGUAGES) {
			String lang = readResource(language);
			List<String> missing = new ArrayList<>();
			for (String id : ids) {
				if (!lang.contains("\noptions." + id + "=") && !lang.startsWith("options." + id + "=")) {
					missing.add(id);
				}
			}
			assertTrue(missing.isEmpty(), language + " has no translation for: " + missing);
		}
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
