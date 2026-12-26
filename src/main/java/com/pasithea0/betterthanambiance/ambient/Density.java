package com.pasithea0.betterthanambiance.ambient;

import com.pasithea0.betterthanambiance.config.OptionIds;

import java.util.HashMap;
import java.util.Map;

/**
 * Turns the frequency slider of a page category into a multiplier for the gaps between sounds.
 *
 * <p>The page groups the layers into four categories (weather, creatures, water, caves) and each one carries a
 * frequency slider. A sound only knows the family it belongs to, through its volume option id, so the mapping lives
 * here: one place that says a gull is a creature and the sea is water, instead of a rule repeated in every region
 * file.</p>
 *
 * <p>A frequency above one means shorter gaps and therefore more sound; below one means more space. The range is
 * clamped, so a stale or hand-edited options.txt cannot turn the ambience into a drone or silence it.</p>
 */
public final class Density {
	/** The multiplier a fully lowered slider asks for: gaps four times as long. */
	public static final float SLOWEST = 0.25f;

	/** The multiplier a fully raised slider asks for: gaps at a quarter of their length. */
	public static final float FASTEST = 2.0f;

	/** The multiplier a slider at its middle asks for. */
	public static final float NORMAL = 1.0f;

	private static final Map<String, String> CATEGORIES = categories();

	private Density() {
	}

	/** The frequency option that governs a sound, from the id of its volume option; null when it has none. */
	public static String optionFor(String volumeOption) {
		String family = family(volumeOption);
		return family != null ? CATEGORIES.get(family) : null;
	}

	/** The gap in ticks for a base interval, shortened by a frequency above one and lengthened below it. */
	public static double ticks(double base, float frequency) {
		return Math.max(1.0, base / clamp(frequency));
	}

	public static float clamp(float frequency) {
		if (Float.isNaN(frequency) || frequency <= 0.0f) {
			return NORMAL;
		}
		return Math.min(FASTEST, Math.max(SLOWEST, frequency));
	}

	/** The family of a volume option id: {@code betterthanambiance.birdsVolume} answers {@code birds}. */
	private static String family(String volumeOption) {
		if (volumeOption == null) {
			return null;
		}
		String prefix = "betterthanambiance.";
		String suffix = "Volume";
		if (!volumeOption.startsWith(prefix) || !volumeOption.endsWith(suffix)) {
			return null;
		}
		return volumeOption.substring(prefix.length(), volumeOption.length() - suffix.length());
	}

	private static Map<String, String> categories() {
		Map<String, String> map = new HashMap<>();
		for (String family : new String[] {"rain", "thunder", "wind"}) {
			map.put(family, OptionIds.WEATHER_FREQUENCY);
		}
		for (String family : new String[] {"birds", "cicadas", "crickets", "crows", "doves", "frogs", "owls",
			"seagulls", "whales", "wolves"}) {
			map.put(family, OptionIds.CREATURES_FREQUENCY);
		}
		for (String family : new String[] {"underwater", "ocean"}) {
			map.put(family, OptionIds.WATER_FREQUENCY);
		}
		for (String family : new String[] {"cave", "suspense"}) {
			map.put(family, OptionIds.CAVE_FREQUENCY);
		}
		return Map.copyOf(map);
	}
}
