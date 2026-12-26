package com.pasithea0.betterthanambiance.ambient.condition;

import com.google.gson.annotations.SerializedName;
import com.pasithea0.betterthanambiance.ambient.EngineLoadException;
import com.pasithea0.betterthanambiance.ambient.OptionLookup;
import com.pasithea0.betterthanambiance.ambient.block.BlockGroup;
import com.pasithea0.betterthanambiance.ambient.block.BlockGroups;
import com.pasithea0.betterthanambiance.ambient.environment.BiomeCategory;
import com.pasithea0.betterthanambiance.ambient.environment.Environment;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * One set of ANDed tests against an {@link Environment} snapshot, as written in a region or a sound file.
 *
 * <p>Every field is optional and every present field must pass. A condition either yields a volume in 0..1, which the
 * caller multiplies into the region's target volume, or null, which means "this does not apply right now". Nothing here
 * touches the world, so the whole decision layer is unit tested without Minecraft.</p>
 *
 * <p>Ranges multiply: a weather intensity of 0.5 and a feature range at 0.8 give a selection of 0.4. Biomes contribute
 * the highest matching biome volume from the snapshot, so a region can be louder in one biome than another.</p>
 */
public final class Condition {
	private static final String[] WEATHER_NAMES = {"rain", "snow", "storm", "clear"};

	/** When true, every other test is skipped. Used by "@{@code always}" sounds such as the underwater bed. */
	public Boolean always;
	/** Base multiplier of the whole condition, applied last. Defaults to 1. */
	public Double volume;
	public Boolean day;
	/** Accepted weather names: {@code rain}, {@code snow}, {@code storm}, {@code clear}. Any one passing is enough. */
	public String[] weather;
	@SerializedName("weather-intensity")
	public Range weatherIntensity;
	@SerializedName("biome-type")
	public String biomeType;
	/** Accepted biome categories, any one of them: desert, jungle, forest, plains, savanna, swamp, taiga, snow, nether. */
	@SerializedName("biome-category")
	public String[] biomeCategory;
	/** Accepted seasons, any one of them: spring, summer, fall, winter (and none for a world without seasons). */
	public String[] seasons;
	/** When set, the place must be covered by a roof (true) or open to the sky (false). */
	public Boolean roofed;
	/** Biome registry keys, matched exactly, by the part after ':' or by suffix. */
	public String[] biomes;
	@SerializedName("bad-biomes")
	public String[] badBiomes;
	public Range underwater;
	public Range height;
	@SerializedName("relative-height")
	public Range relativeHeight;
	public Range light;
	@SerializedName("block-light")
	public Range blockLight;
	@SerializedName("sky-light")
	public Range skyLight;
	public Range air;
	public Range sky;
	public Range temperature;
	public FeatureRange[] features;
	@SerializedName("bad-features")
	public FeatureRange[] badFeatures;
	/** Blockgroup name matched against the block below the player. */
	@SerializedName("standing-on")
	public String standingOn;
	/** Option id; the condition fails while that boolean is off. */
	@SerializedName("mute-option")
	public String muteOption;

	private transient List<ResolvedFeature> featureTests = List.of();
	private transient List<ResolvedFeature> badFeatureTests = List.of();
	private transient BlockGroup standingOnGroup;

	/**
	 * Resolves the group names this condition mentions. Called once by the loader; a name that no blockgroup file
	 * defines is a load error rather than a test that quietly never passes.
	 */
	public void init(BlockGroups groups) throws EngineLoadException {
		if (groups == null) {
			throw new EngineLoadException("condition cannot resolve its blockgroup names: no blockgroups were loaded");
		}

		featureTests = resolve(features, groups, "features");
		badFeatureTests = resolve(badFeatures, groups, "bad-features");

		if (standingOn != null && !standingOn.isEmpty()) {
			BlockGroup group = groups.get(standingOn);
			if (group == null) {
				throw new EngineLoadException(
					"condition names unknown blockgroup '" + standingOn + "' in 'standing-on'");
			}
			standingOnGroup = group;
		} else {
			standingOnGroup = null;
		}

		validateWeather();
		validateSeasons();
		validateCategories();
	}

	private ArrayList<ResolvedFeature> resolve(FeatureRange[] source, BlockGroups groups, String key) throws EngineLoadException {
		ArrayList<ResolvedFeature> resolved = new ArrayList<>();
		if (source == null) {
			return resolved;
		}
		for (FeatureRange range : source) {
			if (range == null || range.group == null || range.group.isEmpty()) {
				throw new EngineLoadException("condition has a '" + key + "' entry without a group name");
			}
			BlockGroup group = groups.get(range.group);
			if (group == null) {
				throw new EngineLoadException(
					"condition names unknown blockgroup '" + range.group + "' in '" + key + "'");
			}
			resolved.add(new ResolvedFeature(group, range.asRange()));
		}
		return resolved;
	}

	private void validateWeather() throws EngineLoadException {
		if (weather == null) {
			return;
		}
		for (String name : weather) {
			boolean known = false;
			for (String candidate : WEATHER_NAMES) {
				if (candidate.equals(name)) {
					known = true;
					break;
				}
			}
			if (!known) {
				throw new EngineLoadException("condition names unknown weather '" + name
					+ "'; expected one of rain, snow, storm, clear");
			}
		}
	}

	/**
	 * Evaluates every test against the snapshot. Null when any test fails, otherwise the product of every multiplier,
	 * clamped to 0..1 by {@link Selection}.
	 */
	public Selection evaluate(Environment env, OptionLookup options) {
		if (env == null) {
			return null;
		}

		if (muteOption != null && !muteOption.isEmpty() && (options == null || !options.enabled(muteOption))) {
			return null;
		}

		if (Boolean.TRUE.equals(always)) {
			return selection(volumeValue());
		}

		if (day != null && day.booleanValue() != !env.night()) {
			return null;
		}
		if (weather != null && weather.length > 0 && !matchesWeather(env)) {
			return null;
		}

		double accepted = 1.0;

		if (weatherIntensity != null) {
			accepted *= weatherIntensity.value(env.weatherIntensity());
		}
		if (biomeType != null && !biomeType.isEmpty() && !biomeType.equals(env.biomeType())) {
			return null;
		}
		if (biomes != null && biomes.length > 0) {
			double highest = highestBiomeVolume(env.biomeVolumes(), biomes);
			if (highest < 0.0) {
				return null;
			}
			accepted *= highest;
		}
		if (badBiomes != null && badBiomes.length > 0 && hasBadBiome(env.biomeVolumes(), badBiomes)) {
			return null;
		}

		if (seasons != null && seasons.length > 0 && !matchesSeason(env)) {
			return null;
		}
		if (biomeCategory != null && biomeCategory.length > 0 && !matchesCategory(env)) {
			return null;
		}
		if (roofed != null && roofed.booleanValue() != env.roofed()) {
			return null;
		}

		accepted *= test(underwater, env.underwater());
		accepted *= test(height, env.absoluteHeight());
		accepted *= test(relativeHeight, env.relativeHeight());
		accepted *= test(light, env.fullLight());
		accepted *= test(blockLight, env.blockLight());
		accepted *= test(skyLight, env.skyLight());
		accepted *= test(air, env.air());
		accepted *= test(sky, env.sky());
		accepted *= test(temperature, env.temperature());

		for (ResolvedFeature feature : featureTests) {
			accepted *= feature.range().value(strength(env.features(), feature.group().name()));
		}
		for (ResolvedFeature feature : badFeatureTests) {
			double allowed = feature.range().value(strength(env.features(), feature.group().name()));
			if (!(allowed > 0.0)) {
				return null;
			}
			accepted *= allowed;
		}

		if (standingOnGroup != null
			&& (env.standingOnBlockId() <= 0 || !standingOnGroup.contains(env.standingOnBlockId()))) {
			return null;
		}

		accepted *= volumeValue();
		return selection(accepted);
	}

	private static double test(Range range, double value) {
		return range != null ? range.value(value) : 1.0;
	}

	private static double strength(Map<String, Double> features, String group) {
		Double value = features.get(group);
		return value != null ? value : 0.0;
	}

	private double volumeValue() {
		return volume != null ? volume : 1.0;
	}

	/**
	 * Zero means the condition does not apply rather than "play silently": a channel whose multipliers reach nothing
	 * fades out, and the runtime is free to idle it.
	 */
	private static Selection selection(double accepted) {
		if (!(accepted > 0.0)) {
			return null;
		}
		return Selection.of(accepted);
	}

	private boolean matchesWeather(Environment env) {
		for (String name : weather) {
			if (name == null) {
				continue;
			}
			boolean matches = switch (name) {
				case "rain" -> env.raining();
				case "snow" -> env.snowing();
				case "storm" -> env.storming();
				case "clear" -> !env.raining() && !env.snowing() && !env.storming();
				default -> false;
			};
			if (matches) {
				return true;
			}
		}
		return false;
	}

	private boolean matchesSeason(Environment env) {
		String season = env.season();
		for (String accepted : seasons) {
			if (accepted != null && accepted.equals(season)) {
				return true;
			}
		}
		return false;
	}

	private boolean matchesCategory(Environment env) {
		String category = env.biomeCategory();
		for (String accepted : biomeCategory) {
			if (accepted != null && accepted.equals(category)) {
				return true;
			}
		}
		return false;
	}

	/** Highest volume among the biomes that match, or -1 when no scanned biome matches. */
	private static double highestBiomeVolume(Map<String, Double> volumes, String[] patterns) {
		double highest = -1.0;
		for (Map.Entry<String, Double> entry : volumes.entrySet()) {
			if (!matchesBiome(entry.getKey(), patterns)) {
				continue;
			}
			double value = entry.getValue() != null ? entry.getValue() : 0.0;
			if (value > highest) {
				highest = value;
			}
		}
		return highest;
	}

	private static boolean hasBadBiome(Map<String, Double> volumes, String[] patterns) {
		for (Map.Entry<String, Double> entry : volumes.entrySet()) {
			if (matchesBiome(entry.getKey(), patterns) && entry.getValue() != null && entry.getValue() > 0.0) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Matches a biome registry key by exact key, by the part after ':' or by suffix, so {@code plains} matches
	 * {@code minecraft:plains} and {@code betterthanadventure:glacier} matches {@code glacier}.
	 */
	static boolean matchesBiome(String key, String[] patterns) {
		if (key == null) {
			return false;
		}
		for (String pattern : patterns) {
			if (pattern == null || pattern.isEmpty()) {
				continue;
			}
			if (key.equals(pattern)) {
				return true;
			}
			int colon = key.indexOf(':');
			if (colon >= 0 && key.substring(colon + 1).equals(pattern)) {
				return true;
			}
			if (key.endsWith(pattern)) {
				return true;
			}
		}
		return false;
	}

	/** A season name the data files may use; anything else is a load error rather than a test that never passes. */
	private static final String[] SEASON_NAMES = {"spring", "summer", "fall", "winter", "none"};

	private void validateSeasons() throws EngineLoadException {
		if (seasons == null) {
			return;
		}
		for (String season : seasons) {
			boolean known = false;
			for (String candidate : SEASON_NAMES) {
				if (candidate.equals(season)) {
					known = true;
					break;
				}
			}
			if (!known) {
				throw new EngineLoadException("condition names unknown season '" + season
					+ "'; expected one of spring, summer, fall, winter, none");
			}
		}
	}

	private void validateCategories() throws EngineLoadException {
		if (biomeCategory == null) {
			return;
		}
		for (String category : biomeCategory) {
			boolean known = false;
			for (BiomeCategory candidate : BiomeCategory.values()) {
				if (candidate.id().equals(category)) {
					known = true;
					break;
				}
			}
			if (!known) {
				throw new EngineLoadException("condition names unknown biome category '" + category + "'");
			}
		}
	}

	/** The fields this condition sets, for the debug dump. */
	public String describe() {
		List<String> parts = new ArrayList<>();
		if (always != null) {
			parts.add("always=" + always);
		}
		if (weather != null) {
			parts.add("weather=" + String.join("/", weather));
		}
		if (day != null) {
			parts.add("day=" + day);
		}
		if (biomeType != null) {
			parts.add("biome-type=" + biomeType);
		}
		if (biomeCategory != null) {
			parts.add("biome-category=" + String.join("/", biomeCategory));
		}
		if (seasons != null) {
			parts.add("seasons=" + String.join("/", seasons));
		}
		if (roofed != null) {
			parts.add("roofed=" + roofed);
		}
		if (standingOn != null) {
			parts.add("standing-on=" + standingOn);
		}
		if (muteOption != null) {
			parts.add("mute-option=" + muteOption);
		}
		return parts.isEmpty() ? "no tests" : String.join(", ", parts);
	}

	private record ResolvedFeature(BlockGroup group, Range range) {
	}
}
