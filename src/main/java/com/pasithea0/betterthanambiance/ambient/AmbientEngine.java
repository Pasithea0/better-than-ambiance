package com.pasithea0.betterthanambiance.ambient;

import com.google.gson.annotations.SerializedName;
import com.pasithea0.betterthanambiance.ambient.block.BlockGroups;
import com.pasithea0.betterthanambiance.ambient.region.Region;

import java.util.Collections;
import java.util.List;

/**
 * One loaded ambient engine: everything {@code ambient/<name>/engine.json} says, plus the regions and blockgroups that
 * were resolved from the files it lists.
 *
 * <p>Every numeric field is parsed boxed and defaulted in its getter, so a file may omit anything it does not need and
 * the defaults stay in one place. Missing numeric keys in {@code engine.json} therefore mean the documented value, not
 * zero.</p>
 *
 * <p>Loading is deliberately not part of mod initialisation: blockgroup files resolve {@code Blocks} constants by
 * reflection, and {@code Blocks} is not filled in that early. The runtime loads the engine on the first client tick,
 * through {@link #load(String)}.</p>
 */
public final class AmbientEngine {
	/** Default of {@code environment-tick-time}: one scan every two seconds. */
	public static final int DEFAULT_ENVIRONMENT_TICK_TIME = 40;
	/** Default of {@code sound-tick-time}: one decision tick every fifth of a second. */
	public static final int DEFAULT_SOUND_TICK_TIME = 4;
	/** Default of {@code fade-volume} and {@code fade-pitch}. */
	public static final double DEFAULT_FADE = 0.005;

	private static final String DEFAULT_BIOME_TYPE = "surface";

	@SerializedName("name")
	private String name;
	@SerializedName("version")
	private Integer version;
	@SerializedName("environment-tick-time")
	private Integer environmentTickTime;
	@SerializedName("sound-tick-time")
	private Integer soundTickTime;
	@SerializedName("average-height-scan-distance")
	private Integer averageHeightScanDistance;
	@SerializedName("average-height-scan-count")
	private Integer averageHeightScanCount;
	@SerializedName("biome-scan-distance")
	private Integer biomeScanDistance;
	@SerializedName("biome-scan-count")
	private Integer biomeScanCount;
	@SerializedName("air-pocket-count")
	private Integer airPocketCount;
	@SerializedName("air-pocket-groups")
	private List<EngineScanSettings.AirPocketGroup> airPocketGroups;
	@SerializedName("air-distance")
	private Integer airDistance;
	@SerializedName("air-sky-distance")
	private Integer airSkyDistance;
	@SerializedName("air-sky-weight")
	private Double airSkyWeight;
	@SerializedName("air-min")
	private Double airMin;
	@SerializedName("air-max")
	private Double airMax;
	@SerializedName("sky-distance")
	private Double skyDistance;
	@SerializedName("sky-min-count")
	private Integer skyMinCount;
	@SerializedName("sky-max-count")
	private Integer skyMaxCount;
	@SerializedName("fade-volume")
	private Double fadeVolume;
	@SerializedName("fade-pitch")
	private Double fadePitch;
	@SerializedName("biome-types")
	private List<String> biomeTypes;
	@SerializedName("default-biome-type")
	private String defaultBiomeType;
	/** Names of the blockgroup files to load, in load order. */
	@SerializedName("blockgroups")
	private List<String> blockGroupFiles;
	/** Names of the region files to load, in load order. */
	@SerializedName("regions")
	private List<String> regionFiles;

	private transient List<Region> regions = List.of();
	private transient BlockGroups blockGroups = NO_BLOCK_GROUPS;
	private transient EngineScanSettings scanSettings;

	private static final BlockGroups NO_BLOCK_GROUPS = new BlockGroups(List.of());

	/** Loads an engine from the mod's own resources. Called on the first client tick, never at mod init. */
	public static AmbientEngine load(String name) throws EngineLoadException {
		return AmbientEngineLoader.load(name);
	}

	public String name() {
		return name;
	}

	public int version() {
		return version != null ? version : 0;
	}

	public int environmentTickTime() {
		return positive(environmentTickTime, DEFAULT_ENVIRONMENT_TICK_TIME);
	}

	public int soundTickTime() {
		return positive(soundTickTime, DEFAULT_SOUND_TICK_TIME);
	}

	public double fadeVolume() {
		return fadeVolume != null ? fadeVolume : DEFAULT_FADE;
	}

	public double fadePitch() {
		return fadePitch != null ? fadePitch : DEFAULT_FADE;
	}

	/** Loaded regions, in the order {@code regions} lists them. */
	public List<Region> regions() {
		return regions != null ? regions : List.of();
	}

	public BlockGroups blockGroups() {
		return blockGroups != null ? blockGroups : NO_BLOCK_GROUPS;
	}

	/** The scan numbers for the environment scanner. */
	public EngineScanSettings scan() {
		if (scanSettings == null) {
			scanSettings = buildScanSettings();
		}
		return scanSettings;
	}

	/** File names listed under {@code blockgroups}, in load order. */
	public List<String> blockGroupFileNames() {
		return blockGroupFiles != null ? blockGroupFiles : List.of();
	}

	/** File names listed under {@code regions}, in load order. */
	public List<String> regionFileNames() {
		return regionFiles != null ? regionFiles : List.of();
	}

	private EngineScanSettings buildScanSettings() {
		return new EngineScanSettings(
			positive(averageHeightScanDistance, 2),
			positive(averageHeightScanCount, 5),
			positive(biomeScanDistance, 5),
			positive(biomeScanCount, 3),
			positive(airPocketCount, 8000),
			airPocketGroups,
			positive(airDistance, 40),
			positive(airSkyDistance, 13),
			airSkyWeight != null ? airSkyWeight : 50.0,
			airMin != null ? airMin : 0.01,
			airMax != null ? airMax : 0.07,
			skyDistance != null ? skyDistance : 20.0,
			positive(skyMinCount, 20),
			positive(skyMaxCount, 100),
			biomeTypes != null ? biomeTypes : List.of("surface", "underground"),
			defaultBiomeType != null ? defaultBiomeType : DEFAULT_BIOME_TYPE);
	}

	private static int positive(Integer value, int fallback) {
		return value != null && value > 0 ? value : fallback;
	}

	/** Attaches the resolved definitions. Package-private: only the loader calls this. */
	void bind(String loadedName, BlockGroups groups, List<Region> loadedRegions) {
		if (name == null || name.isEmpty()) {
			name = loadedName;
		}
		this.blockGroups = groups;
		this.regions = Collections.unmodifiableList(loadedRegions);
		this.scanSettings = buildScanSettings();
	}

	@Override
	public String toString() {
		return "AmbientEngine[" + name + " v" + version() + ", " + regions.size() + " regions]";
	}
}
