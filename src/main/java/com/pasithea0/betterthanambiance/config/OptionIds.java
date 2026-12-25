package com.pasithea0.betterthanambiance.config;

/**
 * The option ids written to options.txt. These strings are the on-disk key of a setting, so they must never change;
 * the "options." translation key is built from them by the game.
 */
public final class OptionIds {
	private OptionIds() {
	}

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

	// Thunder
	public static final String THUNDER_VOLUME = "betterthanambiance.thunderVolume";

	// Crickets / night ambience
	public static final String CRICKETS_VOLUME = "betterthanambiance.cricketsVolume";

	// Underwater ambience
	public static final String UNDERWATER_ENABLED = "betterthanambiance.underwaterEnabled";
	public static final String UNDERWATER_VOLUME = "betterthanambiance.underwaterVolume";
}
