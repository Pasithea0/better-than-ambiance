package com.pasithea0.betterthanambiance.ambient.environment;

import java.util.Locale;

/**
 * What kind of place a biome is, in the terms a sound region cares about.
 *
 * <p>Biome registry keys name plants, not moods: a desert bird and a jungle bird are both "hot" by temperature, and a
 * savanna is hotter than a forest without being dry the same way. The engine asks this one question instead, so a
 * region says "jungle birds, not desert" and stops depending on a temperature threshold that puts rainforest sounds in
 * a sand sea.</p>
 *
 * <p>Mapping is by key substring, because BTA ships several generations of each biome ({@code overworld.forest},
 * {@code overworld.birch_forest}, {@code overworld.legacy_forest}) and their exact list changes between versions. The
 * order of the tests matters: {@code legacy_rainforest} is a jungle before it is a forest, and {@code nether.desert}
 * is the nether before it is a desert.</p>
 */
public enum BiomeCategory {
	NETHER,
	DESERT,
	JUNGLE,
	SWAMP,
	TAIGA,
	SNOW,
	FOREST,
	SAVANNA,
	PLAINS,
	/** A biome no rule above recognised, or no biome at all. */
	OTHER;

	/** The lowercase name the data files use. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The category of a biome registry key such as {@code minecraft:overworld.rainforest}. */
	public static BiomeCategory fromKey(String key) {
		if (key == null || key.isEmpty()) {
			return OTHER;
		}
		String lower = key.toLowerCase(Locale.ROOT);
		if (lower.contains("nether") || lower.contains("hell")) {
			return NETHER;
		}
		if (lower.contains("desert")) {
			return DESERT;
		}
		if (lower.contains("rainforest")) {
			return JUNGLE;
		}
		if (lower.contains("swamp")) {
			return SWAMP;
		}
		if (lower.contains("taiga") || lower.contains("boreal")) {
			return TAIGA;
		}
		if (lower.contains("tundra") || lower.contains("glacier")) {
			return SNOW;
		}
		if (lower.contains("forest") || lower.contains("retro")) {
			return FOREST;
		}
		if (lower.contains("savanna") || lower.contains("outback") || lower.contains("shrubland")
			|| lower.contains("caatinga")) {
			return SAVANNA;
		}
		if (lower.contains("plains") || lower.contains("grasslands") || lower.contains("meadow")) {
			return PLAINS;
		}
		return OTHER;
	}
}
