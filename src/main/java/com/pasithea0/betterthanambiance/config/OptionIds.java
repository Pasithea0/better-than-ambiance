package com.pasithea0.betterthanambiance.config;

/**
 * The option ids written to options.txt. These strings are the on-disk key of a setting, so they must never change;
 * the "options." translation key is built from them by the game.
 */
public final class OptionIds {
	private OptionIds() {
	}

	/** The preset selector at the top of the page; its value is an {@code AmbiencePreset} name. */
	public static final String PRESET = "betterthanambiance.preset";

	// How often each page category plays, as a multiplier on the gaps between sounds
	public static final String WEATHER_FREQUENCY = "betterthanambiance.weatherFrequency";
	public static final String CREATURES_FREQUENCY = "betterthanambiance.creaturesFrequency";
	public static final String WATER_FREQUENCY = "betterthanambiance.waterFrequency";
	public static final String CAVE_FREQUENCY = "betterthanambiance.caveFrequency";

	// Rain by material
	public static final String METAL_RAIN_VOLUME = "betterthanambiance.metalRainVolume";
	public static final String METAL_MUFFLED_VOLUME = "betterthanambiance.metalMuffledVolume";
	public static final String GLASS_RAIN_VOLUME = "betterthanambiance.glassRainVolume";
	public static final String GLASS_MUFFLED_VOLUME = "betterthanambiance.glassMuffledVolume";
	public static final String FABRIC_RAIN_VOLUME = "betterthanambiance.fabricRainVolume";
	public static final String FABRIC_MUFFLED_VOLUME = "betterthanambiance.fabricMuffledVolume";
	public static final String LAVA_RAIN_VOLUME = "betterthanambiance.lavaRainVolume";
	public static final String LAVA_MUFFLED_VOLUME = "betterthanambiance.lavaMuffledVolume";
	public static final String FOLIAGE_RAIN_VOLUME = "betterthanambiance.foliageRainVolume";
	public static final String FOLIAGE_MUFFLED_VOLUME = "betterthanambiance.foliageMuffledVolume";
	public static final String WATER_RAIN_VOLUME = "betterthanambiance.waterRainVolume";
	public static final String WATER_MUFFLED_VOLUME = "betterthanambiance.waterMuffledVolume";
	public static final String NOTEBLOCK_RAIN_VOLUME = "betterthanambiance.noteblockRainVolume";
	public static final String NOTEBLOCK_MUFFLED_VOLUME = "betterthanambiance.noteblockMuffledVolume";
	public static final String STONE_RAIN_VOLUME = "betterthanambiance.stoneRainVolume";
	public static final String STONE_MUFFLED_VOLUME = "betterthanambiance.stoneMuffledVolume";
	public static final String WOOD_RAIN_VOLUME = "betterthanambiance.woodRainVolume";
	public static final String WOOD_MUFFLED_VOLUME = "betterthanambiance.woodMuffledVolume";
	public static final String PLASTIC_RAIN_VOLUME = "betterthanambiance.plasticRainVolume";
	public static final String PLASTIC_MUFFLED_VOLUME = "betterthanambiance.plasticMuffledVolume";

	public static final String USE_WEATHER_SOUNDS = "betterthanambiance.useWeatherSounds";

	// Rain itself, independent of the material it lands on
	public static final String RAIN_ENABLED = "betterthanambiance.rainEnabled";

	// Thunder
	public static final String THUNDER_ENABLED = "betterthanambiance.thunderEnabled";
	public static final String THUNDER_VOLUME = "betterthanambiance.thunderVolume";

	// Crickets / night ambience
	public static final String CRICKETS_ENABLED = "betterthanambiance.cricketsEnabled";
	public static final String CRICKETS_VOLUME = "betterthanambiance.cricketsVolume";

	// Underwater ambience
	public static final String UNDERWATER_ENABLED = "betterthanambiance.underwaterEnabled";
	public static final String UNDERWATER_VOLUME = "betterthanambiance.underwaterVolume";

	// Ambience families. Each family has an on/off toggle and a volume; the region data refers to these ids, so
	// they are part of the on-disk contract and must not be renamed.
	public static final String BIRDS_ENABLED = "betterthanambiance.birdsEnabled";
	public static final String BIRDS_VOLUME = "betterthanambiance.birdsVolume";
	public static final String CICADAS_ENABLED = "betterthanambiance.cicadasEnabled";
	public static final String CICADAS_VOLUME = "betterthanambiance.cicadasVolume";
	public static final String CROWS_ENABLED = "betterthanambiance.crowsEnabled";
	public static final String CROWS_VOLUME = "betterthanambiance.crowsVolume";
	public static final String DOVES_ENABLED = "betterthanambiance.dovesEnabled";
	public static final String DOVES_VOLUME = "betterthanambiance.dovesVolume";
	public static final String FROGS_ENABLED = "betterthanambiance.frogsEnabled";
	public static final String FROGS_VOLUME = "betterthanambiance.frogsVolume";
	public static final String OWLS_ENABLED = "betterthanambiance.owlsEnabled";
	public static final String OWLS_VOLUME = "betterthanambiance.owlsVolume";
	public static final String SEAGULLS_ENABLED = "betterthanambiance.seagullsEnabled";
	public static final String SEAGULLS_VOLUME = "betterthanambiance.seagullsVolume";
	public static final String WHALES_ENABLED = "betterthanambiance.whalesEnabled";
	public static final String WHALES_VOLUME = "betterthanambiance.whalesVolume";
	public static final String WOLVES_ENABLED = "betterthanambiance.wolvesEnabled";
	public static final String WOLVES_VOLUME = "betterthanambiance.wolvesVolume";
	public static final String CAVE_ENABLED = "betterthanambiance.caveEnabled";
	public static final String CAVE_VOLUME = "betterthanambiance.caveVolume";
	public static final String WIND_ENABLED = "betterthanambiance.windEnabled";
	public static final String WIND_VOLUME = "betterthanambiance.windVolume";
	public static final String OCEAN_ENABLED = "betterthanambiance.oceanEnabled";
	public static final String OCEAN_VOLUME = "betterthanambiance.oceanVolume";
	public static final String SUSPENSE_ENABLED = "betterthanambiance.suspenseEnabled";
	public static final String SUSPENSE_VOLUME = "betterthanambiance.suspenseVolume";
}
