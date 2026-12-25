package com.pasithea0.betterthanambiance.ambient.sound;

import com.pasithea0.betterthanambiance.BetterThanAmbiance;
import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import net.minecraft.core.sound.SoundCategory;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Maps the {@code category} string of a sound definition onto a BTA sound category.
 *
 * <p>This is a Minecraft type, which is why the mapping lives in the sound layer rather than in the model: a definition
 * names {@code weather}, {@code world}, {@code entity}, {@code gui}, {@code cave} or {@code music}, and never a class.</p>
 *
 * <p>{@code weather} goes through {@link AmbianceOptions#category} so the existing "use world sounds for weather"
 * setting keeps working exactly as it does for the old layers. An unknown name falls back to world sounds and is
 * reported once per name, so a typo in a data file is visible in the log without flooding it every sound tick.</p>
 */
public final class SoundCategories {
	private static final String WEATHER = "weather";
	private static final String WORLD = "world";
	private static final String ENTITY = "entity";
	private static final String GUI = "gui";
	private static final String CAVE = "cave";
	private static final String MUSIC = "music";

	/** Category names already reported as unknown, so one typo logs one line. */
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	private SoundCategories() {
	}

	/** The BTA category for a definition's {@code category} name; world sounds for a null, empty or unknown name. */
	public static SoundCategory of(String name) {
		String key = name != null ? name.trim().toLowerCase(Locale.ROOT) : "";
		return switch (key) {
			case WEATHER -> AmbianceOptions.category(SoundCategory.WEATHER_SOUNDS);
			case WORLD, "" -> SoundCategory.WORLD_SOUNDS;
			case ENTITY -> SoundCategory.ENTITY_SOUNDS;
			case GUI -> SoundCategory.GUI_SOUNDS;
			case CAVE -> SoundCategory.CAVE_SOUNDS;
			case MUSIC -> SoundCategory.MUSIC;
			default -> unknown(key);
		};
	}

	private static SoundCategory unknown(String name) {
		if (WARNED.add(name)) {
			BetterThanAmbiance.LOGGER.warn(
				"Sound category '{}' is not one of weather, world, entity, gui, cave or music; using world sounds", name);
		}
		return SoundCategory.WORLD_SOUNDS;
	}
}
