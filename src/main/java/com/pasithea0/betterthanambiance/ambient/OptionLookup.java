package com.pasithea0.betterthanambiance.ambient;

/**
 * Reads the player's settings by option id, so conditions never depend on Minecraft's option types.
 *
 * <p>Both lookups answer with the neutral value for an id that names no option: a volume of 1 and enabled, so a
 * definition that references a renamed option keeps working at full strength instead of going silent.</p>
 */
public interface OptionLookup {
	float volume(String id);

	boolean enabled(String id);

	/**
	 * The player's frequency multiplier for a category, one by default. A definition with no frequency option keeps the
	 * intervals written in its region file.
	 */
	default float frequency(String id) {
		return 1.0f;
	}
}
