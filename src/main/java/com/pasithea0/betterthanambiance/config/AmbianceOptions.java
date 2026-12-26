package com.pasithea0.betterthanambiance.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.option.GameSettings;
import net.minecraft.client.option.Option;
import net.minecraft.client.option.OptionBoolean;
import net.minecraft.client.option.OptionEnum;
import net.minecraft.client.option.OptionFloat;
import net.minecraft.core.lang.I18n;
import net.minecraft.core.sound.SoundCategory;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every Better Than Ambiance setting, as a typed field. Layers read the field directly; nothing looks an option up by
 * string at runtime.
 */
public final class AmbianceOptions {
	// The preset selector. Its display string is computed from the live values, so it reads Custom the moment any
	// other setting stops matching the stored preset.
	public static final OptionEnum<AmbiencePreset> PRESET = preset();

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

	// Rain itself, independent of the material it lands on
	public static final OptionBoolean RAIN_ENABLED = new OptionBoolean(OptionIds.RAIN_ENABLED, true);

	// Thunder
	public static final OptionBoolean THUNDER_ENABLED = new OptionBoolean(OptionIds.THUNDER_ENABLED, true);
	public static final OptionFloat THUNDER_VOLUME = new OptionFloat(OptionIds.THUNDER_VOLUME, 0.5f);

	// Crickets / night ambience
	public static final OptionBoolean CRICKETS_ENABLED = new OptionBoolean(OptionIds.CRICKETS_ENABLED, true);
	public static final OptionFloat CRICKETS_VOLUME = new OptionFloat(OptionIds.CRICKETS_VOLUME, 1.0f);

	// Underwater ambience
	public static final OptionBoolean UNDERWATER_ENABLED = new OptionBoolean(OptionIds.UNDERWATER_ENABLED, true);
	public static final OptionFloat UNDERWATER_VOLUME = new OptionFloat(OptionIds.UNDERWATER_VOLUME, 0.5f);

	// Ambience families. Each family has a toggle and a volume, and the region data mutes a family through the
	// toggle while scaling it through the volume.
	public static final OptionBoolean BIRDS_ENABLED = new OptionBoolean(OptionIds.BIRDS_ENABLED, true);
	public static final OptionFloat BIRDS_VOLUME = new OptionFloat(OptionIds.BIRDS_VOLUME, 0.7f);
	public static final OptionBoolean CICADAS_ENABLED = new OptionBoolean(OptionIds.CICADAS_ENABLED, true);
	public static final OptionFloat CICADAS_VOLUME = new OptionFloat(OptionIds.CICADAS_VOLUME, 0.6f);
	public static final OptionBoolean CROWS_ENABLED = new OptionBoolean(OptionIds.CROWS_ENABLED, true);
	public static final OptionFloat CROWS_VOLUME = new OptionFloat(OptionIds.CROWS_VOLUME, 0.6f);
	public static final OptionBoolean DOVES_ENABLED = new OptionBoolean(OptionIds.DOVES_ENABLED, true);
	public static final OptionFloat DOVES_VOLUME = new OptionFloat(OptionIds.DOVES_VOLUME, 0.6f);
	public static final OptionBoolean FROGS_ENABLED = new OptionBoolean(OptionIds.FROGS_ENABLED, true);
	public static final OptionFloat FROGS_VOLUME = new OptionFloat(OptionIds.FROGS_VOLUME, 0.6f);
	public static final OptionBoolean OWLS_ENABLED = new OptionBoolean(OptionIds.OWLS_ENABLED, true);
	public static final OptionFloat OWLS_VOLUME = new OptionFloat(OptionIds.OWLS_VOLUME, 0.6f);
	public static final OptionBoolean SEAGULLS_ENABLED = new OptionBoolean(OptionIds.SEAGULLS_ENABLED, true);
	public static final OptionFloat SEAGULLS_VOLUME = new OptionFloat(OptionIds.SEAGULLS_VOLUME, 0.6f);
	public static final OptionBoolean WHALES_ENABLED = new OptionBoolean(OptionIds.WHALES_ENABLED, true);
	public static final OptionFloat WHALES_VOLUME = new OptionFloat(OptionIds.WHALES_VOLUME, 0.5f);
	public static final OptionBoolean WOLVES_ENABLED = new OptionBoolean(OptionIds.WOLVES_ENABLED, true);
	public static final OptionFloat WOLVES_VOLUME = new OptionFloat(OptionIds.WOLVES_VOLUME, 0.6f);
	public static final OptionBoolean CAVE_ENABLED = new OptionBoolean(OptionIds.CAVE_ENABLED, true);
	public static final OptionFloat CAVE_VOLUME = new OptionFloat(OptionIds.CAVE_VOLUME, 0.7f);
	public static final OptionBoolean WIND_ENABLED = new OptionBoolean(OptionIds.WIND_ENABLED, true);
	public static final OptionFloat WIND_VOLUME = new OptionFloat(OptionIds.WIND_VOLUME, 0.6f);
	public static final OptionBoolean OCEAN_ENABLED = new OptionBoolean(OptionIds.OCEAN_ENABLED, true);
	public static final OptionFloat OCEAN_VOLUME = new OptionFloat(OptionIds.OCEAN_VOLUME, 0.7f);
	public static final OptionBoolean SUSPENSE_ENABLED = new OptionBoolean(OptionIds.SUSPENSE_ENABLED, true);
	public static final OptionFloat SUSPENSE_VOLUME = new OptionFloat(OptionIds.SUSPENSE_VOLUME, 0.5f);

	// How often each category plays: a multiplier on the gaps between sounds, so above one is busier.
	public static final OptionFloat WEATHER_FREQUENCY = new OptionFloat(OptionIds.WEATHER_FREQUENCY, 1.0f);
	public static final OptionFloat CREATURES_FREQUENCY = new OptionFloat(OptionIds.CREATURES_FREQUENCY, 1.0f);
	public static final OptionFloat WATER_FREQUENCY = new OptionFloat(OptionIds.WATER_FREQUENCY, 1.0f);
	public static final OptionFloat CAVE_FREQUENCY = new OptionFloat(OptionIds.CAVE_FREQUENCY, 1.0f);

	private static final List<Option<?>> REGISTRATION_ORDER = List.of(
		PRESET,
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
		RAIN_ENABLED,
		THUNDER_ENABLED,
		THUNDER_VOLUME,
		CRICKETS_ENABLED,
		CRICKETS_VOLUME,
		UNDERWATER_ENABLED,
		UNDERWATER_VOLUME,
		BIRDS_ENABLED,
		BIRDS_VOLUME,
		CICADAS_ENABLED,
		CICADAS_VOLUME,
		CROWS_ENABLED,
		CROWS_VOLUME,
		DOVES_ENABLED,
		DOVES_VOLUME,
		FROGS_ENABLED,
		FROGS_VOLUME,
		OWLS_ENABLED,
		OWLS_VOLUME,
		SEAGULLS_ENABLED,
		SEAGULLS_VOLUME,
		WHALES_ENABLED,
		WHALES_VOLUME,
		WOLVES_ENABLED,
		WOLVES_VOLUME,
		CAVE_ENABLED,
		CAVE_VOLUME,
		WIND_ENABLED,
		WIND_VOLUME,
		OCEAN_ENABLED,
		OCEAN_VOLUME,
		SUSPENSE_ENABLED,
		SUSPENSE_VOLUME,
		WEATHER_FREQUENCY,
		CREATURES_FREQUENCY,
		WATER_FREQUENCY,
		CAVE_FREQUENCY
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

	/** The preset selector, with a label computed from the live values so it can read Custom. */
	private static OptionEnum<AmbiencePreset> preset() {
		OptionEnum<AmbiencePreset> option = new OptionEnum<>(OptionIds.PRESET, AmbiencePreset.class,
			AmbiencePreset.REALISTIC);
		option.withDisplayStringProvider(AmbianceOptions::presetLabel);
		return option;
	}

	private static String presetLabel(Minecraft client, I18n i18n, Option<AmbiencePreset> option) {
		return i18n.translateKey(AmbiencePreset.displayKey(AmbiencePreset.active()));
	}

	/** Every option's declared default value, by id; the base each preset table starts from. */
	public static Map<String, Object> defaults() {
		Map<String, Object> values = new LinkedHashMap<>();
		for (Option<?> option : REGISTRATION_ORDER) {
			values.put(option.id, option.getDefaultValue());
		}
		return values;
	}

	/** The live value of the option with this id, or null when no such option exists. */
	public static Object value(String id) {
		Option<?> option = id != null ? ById.OPTIONS.get(id) : null;
		return option != null ? option.value : null;
	}

	/**
	 * Sets a float or boolean option by id and tells its control about it; unknown ids and types are ignored.
	 *
	 * <p>{@code Option.set} only stores the value, while every row on the options page keeps its own copy in a slider
	 * widget and refreshes on {@link Option#onUpdate()}. Without that call a preset changes the stored settings but the
	 * page keeps showing the old numbers until each row is touched.</p>
	 */
	public static void set(String id, Object value) {
		Option<?> option = id != null ? ById.OPTIONS.get(id) : null;
		if (option instanceof OptionFloat floating && value instanceof Number number) {
			floating.set(number.floatValue());
			floating.onUpdate();
		} else if (option instanceof OptionBoolean toggle && value instanceof Boolean flag) {
			toggle.set(flag);
			toggle.onUpdate();
		}
	}

	public static SoundCategory category(SoundCategory fallback) {
		return worldSoundCategory() ? SoundCategory.WORLD_SOUNDS : fallback;
	}

	public static boolean underwaterEnabled() {
		return UNDERWATER_ENABLED.value;
	}
}
