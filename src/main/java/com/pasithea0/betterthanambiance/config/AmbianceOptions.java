package com.pasithea0.betterthanambiance.config;

import net.minecraft.client.option.GameSettings;
import net.minecraft.client.option.Option;
import net.minecraft.client.option.OptionBoolean;
import net.minecraft.client.option.OptionFloat;
import net.minecraft.core.sound.SoundCategory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Every Better Than Ambiance setting, as a typed field. Layers read the field directly; nothing looks an option up by
 * string at runtime.
 */
public final class AmbianceOptions {
	// Rain by material. Declaration order is also registration order.
	public static final OptionFloat METAL_RAIN_VOLUME = new OptionFloat(OptionIds.METAL_RAIN_VOLUME, 1.0f);
	public static final OptionFloat METAL_MUFFLED_VOLUME = new OptionFloat(OptionIds.METAL_MUFFLED_VOLUME, 1.0f);
	public static final OptionFloat GLASS_RAIN_VOLUME = new OptionFloat(OptionIds.GLASS_RAIN_VOLUME, 1.0f);
	public static final OptionFloat GLASS_MUFFLED_VOLUME = new OptionFloat(OptionIds.GLASS_MUFFLED_VOLUME, 1.0f);
	public static final OptionFloat FABRIC_RAIN_VOLUME = new OptionFloat(OptionIds.FABRIC_RAIN_VOLUME, 1.0f);
	public static final OptionFloat FABRIC_MUFFLED_VOLUME = new OptionFloat(OptionIds.FABRIC_MUFFLED_VOLUME, 1.0f);
	public static final OptionFloat LAVA_RAIN_VOLUME = new OptionFloat(OptionIds.LAVA_RAIN_VOLUME, 0.8f);
	public static final OptionFloat LAVA_MUFFLED_VOLUME = new OptionFloat(OptionIds.LAVA_MUFFLED_VOLUME, 1.0f);
	public static final OptionFloat FOLIAGE_RAIN_VOLUME = new OptionFloat(OptionIds.FOLIAGE_RAIN_VOLUME, 0.8f);
	public static final OptionFloat FOLIAGE_MUFFLED_VOLUME = new OptionFloat(OptionIds.FOLIAGE_MUFFLED_VOLUME, 1.0f);
	public static final OptionFloat WATER_RAIN_VOLUME = new OptionFloat(OptionIds.WATER_RAIN_VOLUME, 0.7f);
	public static final OptionFloat WATER_MUFFLED_VOLUME = new OptionFloat(OptionIds.WATER_MUFFLED_VOLUME, 1.0f);
	public static final OptionFloat NOTEBLOCK_RAIN_VOLUME = new OptionFloat(OptionIds.NOTEBLOCK_RAIN_VOLUME, 0.5f);
	public static final OptionFloat NOTEBLOCK_MUFFLED_VOLUME = new OptionFloat(OptionIds.NOTEBLOCK_MUFFLED_VOLUME, 1.0f);
	public static final OptionFloat STONE_RAIN_VOLUME = new OptionFloat(OptionIds.STONE_RAIN_VOLUME, 0.5f);
	public static final OptionFloat STONE_MUFFLED_VOLUME = new OptionFloat(OptionIds.STONE_MUFFLED_VOLUME, 1.0f);
	public static final OptionFloat WOOD_RAIN_VOLUME = new OptionFloat(OptionIds.WOOD_RAIN_VOLUME, 0.5f);
	public static final OptionFloat WOOD_MUFFLED_VOLUME = new OptionFloat(OptionIds.WOOD_MUFFLED_VOLUME, 1.0f);
	public static final OptionFloat PLASTIC_RAIN_VOLUME = new OptionFloat(OptionIds.PLASTIC_RAIN_VOLUME, 0.8f);
	public static final OptionFloat PLASTIC_MUFFLED_VOLUME = new OptionFloat(OptionIds.PLASTIC_MUFFLED_VOLUME, 1.0f);

	public static final OptionBoolean USE_WEATHER_SOUNDS = new OptionBoolean(OptionIds.USE_WEATHER_SOUNDS, false);

	// Thunder
	public static final OptionFloat THUNDER_VOLUME = new OptionFloat(OptionIds.THUNDER_VOLUME, 0.5f);

	// Crickets / night ambience
	public static final OptionFloat CRICKETS_VOLUME = new OptionFloat(OptionIds.CRICKETS_VOLUME, 1.0f);

	// Underwater ambience
	public static final OptionBoolean UNDERWATER_ENABLED = new OptionBoolean(OptionIds.UNDERWATER_ENABLED, true);
	public static final OptionFloat UNDERWATER_VOLUME = new OptionFloat(OptionIds.UNDERWATER_VOLUME, 0.5f);

	private static final List<Option<?>> REGISTRATION_ORDER = List.of(
		METAL_RAIN_VOLUME,
		METAL_MUFFLED_VOLUME,
		GLASS_RAIN_VOLUME,
		GLASS_MUFFLED_VOLUME,
		FABRIC_RAIN_VOLUME,
		FABRIC_MUFFLED_VOLUME,
		LAVA_RAIN_VOLUME,
		LAVA_MUFFLED_VOLUME,
		FOLIAGE_RAIN_VOLUME,
		FOLIAGE_MUFFLED_VOLUME,
		WATER_RAIN_VOLUME,
		WATER_MUFFLED_VOLUME,
		NOTEBLOCK_RAIN_VOLUME,
		NOTEBLOCK_MUFFLED_VOLUME,
		STONE_RAIN_VOLUME,
		STONE_MUFFLED_VOLUME,
		WOOD_RAIN_VOLUME,
		WOOD_MUFFLED_VOLUME,
		PLASTIC_RAIN_VOLUME,
		PLASTIC_MUFFLED_VOLUME,
		USE_WEATHER_SOUNDS,
		THUNDER_VOLUME,
		CRICKETS_VOLUME,
		UNDERWATER_ENABLED,
		UNDERWATER_VOLUME
	);

	/**
	 * Every declared option by its id, for the engine's string-keyed lookups. Built on the first lookup rather than at
	 * class initialisation, so nothing runs before the options are registered. It is derived from the fields above, so a
	 * new option is found by id without a second list to keep in step.
	 */
	private static final class ById {
		private static final Map<String, Option<?>> OPTIONS = buildById();
	}

	private AmbianceOptions() {
	}

	private static Map<String, Option<?>> buildById() {
		Map<String, Option<?>> byId = new HashMap<>();
		for (Option<?> option : REGISTRATION_ORDER) {
			byId.put(option.id, option);
		}
		return Map.copyOf(byId);
	}

	/** The float option with this id, or null when no such option exists. */
	public static OptionFloat floatOption(String id) {
		return id != null && ById.OPTIONS.get(id) instanceof OptionFloat option ? option : null;
	}

	/** The boolean option with this id, or null when no such option exists. */
	public static OptionBoolean booleanOption(String id) {
		return id != null && ById.OPTIONS.get(id) instanceof OptionBoolean option ? option : null;
	}

	public static void register() {
		for (Option<?> option : REGISTRATION_ORDER) {
			registerOption(option);
		}
	}

	private static <E> void registerOption(Option<E> option) {
		GameSettings.register(option);
	}

	public static int optionCount() {
		return REGISTRATION_ORDER.size();
	}

	/** Volume of a float option, or 1.0 when there is no such option. */
	public static float volume(OptionFloat option) {
		return option != null ? option.value : 1.0f;
	}

	/** True when the player wants ambience in the world sounds category instead of its default one. */
	public static boolean worldSoundCategory() {
		return USE_WEATHER_SOUNDS.value;
	}

	public static SoundCategory category(SoundCategory fallback) {
		return worldSoundCategory() ? SoundCategory.WORLD_SOUNDS : fallback;
	}

	public static boolean underwaterEnabled() {
		return UNDERWATER_ENABLED.value;
	}
}
