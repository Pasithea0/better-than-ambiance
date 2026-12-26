package com.pasithea0.betterthanambiance.config;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The ready-made mixes offered at the top of the options page.
 *
 * <p>A preset is a full table of option values, not a set of deltas: applying one writes every toggle and volume, so
 * what the page shows afterwards is exactly the preset. "Custom" is not a preset but the absence of a match — {@link
 * #active()} compares the live values against each table and returns null when the player has changed anything, which is
 * what the page displays as Custom.</p>
 *
 * <p>The tables start from the declared defaults, which are the realistic mix, and each preset overrides only the
 * families it cares about. That keeps a new option out of trouble: it keeps its default in every preset instead of
 * having to be added to four lists.</p>
 */
public enum AmbiencePreset {
	/** The defaults: everything audible, weather leading, animals behind it. */
	REALISTIC,
	/** Louder, more wildlife, for a cinematic or recording session. */
	RICH,
	/** Rain, thunder, wind and the sea only; every creature is switched off. */
	WEATHER,
	/** Everything on, everything low, for long play sessions. */
	QUIET,
	/** Every ambience layer off. */
	OFF;

	private static final String OPTION = "betterthanambiance.";

	/** Every option this preset writes, by id. Built per call, which is cheap and keeps the tables honest. */
	public Map<String, Object> table() {
		Map<String, Object> values = new LinkedHashMap<>();
		for (Map.Entry<String, Object> entry : AmbianceOptions.defaults().entrySet()) {
			if (!OptionIds.PRESET.equals(entry.getKey())) {
				values.put(entry.getKey(), entry.getValue());
			}
		}

		switch (this) {
			case REALISTIC -> {
			}
			case RICH -> {
				volumes(values, 0.8f, "birds", "cave", "ocean");
				volumes(values, 0.7f, "cicadas", "frogs", "owls", "seagulls", "thunder");
				volumes(values, 0.6f, "crows", "doves", "whales", "wolves", "wind", "underwater");
				volumes(values, 0.5f, "suspense");
			}
			case WEATHER -> {
				disable(values, "birds", "cicadas", "crows", "doves", "frogs", "owls", "seagulls", "whales",
					"wolves", "cave", "crickets", "suspense");
				volumes(values, 0.8f, "thunder");
				volumes(values, 0.5f, "wind", "ocean");
				volumes(values, 0.6f, "underwater");
			}
			case QUIET -> {
				materials(values, 0.5f);
				volumes(values, 0.3f, "thunder", "underwater", "birds", "cicadas", "frogs", "owls", "seagulls", "cave");
				volumes(values, 0.25f, "crows", "doves", "whales", "wolves", "wind");
				volumes(values, 0.35f, "ocean");
				volumes(values, 0.15f, "suspense");
			}
			case OFF -> {
				disable(values, "rain", "thunder", "crickets", "underwater", "birds", "cicadas", "crows", "doves",
					"frogs", "owls", "seagulls", "whales", "wolves", "cave", "wind", "ocean", "suspense");
			}
		}
		return values;
	}

	/** Writes the whole table, so the page afterwards reads exactly this preset. */
	public void apply() {
		for (Map.Entry<String, Object> entry : table().entrySet()) {
			AmbianceOptions.set(entry.getKey(), entry.getValue());
		}
	}

	/** True when every value in this preset's table is what is set right now. */
	public boolean matches() {
		for (Map.Entry<String, Object> entry : table().entrySet()) {
			Object current = AmbianceOptions.value(entry.getKey());
			if (!same(current, entry.getValue())) {
				return false;
			}
		}
		return true;
	}

	/** The preset whose table the settings match right now, or null for Custom. */
	public static AmbiencePreset active() {
		for (AmbiencePreset preset : values()) {
			if (preset.matches()) {
				return preset;
			}
		}
		return null;
	}

	/** The mix after this one, wrapping around; the button cycles, so Custom never sticks as a value. */
	public AmbiencePreset next() {
		AmbiencePreset[] all = values();
		return all[(ordinal() + 1) % all.length];
	}

	/** The translation key of the preset name, or of Custom when nothing matches. */
	public static String displayKey(AmbiencePreset preset) {
		return "options." + OptionIds.PRESET + "." + (preset == null ? "custom" : preset.name().toLowerCase(Locale.ROOT));
	}

	private static boolean same(Object left, Object right) {
		if (left instanceof Number a && right instanceof Number b) {
			return Float.compare(a.floatValue(), b.floatValue()) == 0;
		}
		return left != null && left.equals(right);
	}

	private static void disable(Map<String, Object> values, String... families) {
		for (String family : families) {
			values.put(OPTION + family + "Enabled", false);
		}
	}

	private static void volumes(Map<String, Object> values, float volume, String... families) {
		for (String family : families) {
			values.put(OPTION + family + "Volume", volume);
		}
	}

	/** The twenty rain-on-material sliders, which are the one group without a family volume of its own. */
	private static void materials(Map<String, Object> values, float volume) {
		for (String material : new String[] {"metal", "glass", "fabric", "lava", "foliage", "water", "noteblock",
			"stone", "wood", "plastic"}) {
			values.put(OPTION + material + "RainVolume", volume);
			values.put(OPTION + material + "MuffledVolume", volume);
		}
	}
}
