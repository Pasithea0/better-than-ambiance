package com.pasithea0.betterthanambiance.ambient.environment;

import com.pasithea0.betterthanambiance.ambient.AmbientEngine;
import com.pasithea0.betterthanambiance.ambient.EngineScanSettings;
import com.pasithea0.betterthanambiance.ambient.EngineScanSettings.AirPocketGroup;
import com.pasithea0.betterthanambiance.ambient.block.BlockGroup;
import com.pasithea0.betterthanambiance.ambient.block.BlockGroups;
import com.pasithea0.betterthanambiance.core.AmbianceContext;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.material.Material;
import net.minecraft.core.block.material.MaterialLiquid;
import net.minecraft.core.enums.LightLayer;
import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.weather.IPrecipitation;
import net.minecraft.core.world.weather.Weather;
import net.minecraft.core.world.weather.WeatherManager;
import net.minecraft.core.world.weather.Weathers;

import java.util.Arrays;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the world into one {@link Environment} snapshot, the only place in the engine that looks at blocks.
 *
 * <p>A fast tick refreshes what changes every sound tick and is cheap: weather, water depth, light, temperature, the
 * block underfoot, and the derived heights. A slow tick additionally runs the scans that walk the world: average
 * terrain height, sky exposure, the air pocket flood fill with its block features, and the biome samples. A fast tick
 * copies those four results from the previous snapshot, so the snapshot it returns is always complete; when there is
 * no previous snapshot (the first tick of a session) the slow part runs anyway.</p>
 *
 * <p>Every formula lives in a helper without Minecraft types ({@link AirPocketWeights}, {@link AirMath},
 * {@link AirPassability}, {@link AirFeatures}, {@link SkyMath}, {@link BiomeMath}, {@link HeightMath}), because a test
 * may not load a Minecraft class. What is left here is the reading and the looping.</p>
 *
 * <p>Distances in the air pocket scan are Chebyshev distances, matching the cube the breadth-first fill walks; see
 * {@link AirPocketWeights}. The scan allocates nothing per block: a reused {@link BitSet} marks visited positions, the
 * frontier queue is a preallocated {@code int[]}, and the block-to-blockgroup lookup is a dense table indexed by block
 * id.</p>
 *
 * <p>Not thread safe, and meant to be created once and called from the client thread only.</p>
 */
public final class BtaEnvironmentScanner implements EnvironmentScanner {
	/** Eye height below the average terrain height at which the place counts as underground. */
	private static final double UNDERGROUND_DEPTH = 8.0;
	/** How far above the eye a solid block still counts as a roof: a house, a tunnel or a cave mouth, not a cliff. */
	private static final int ROOF_SCAN = 12;

	/** The blockgroup whose blocks are see-through enough not to count as a roof, so a canopy keeps the place outdoor. */
	private static final String CANOPY_GROUP = "foliage";

	/** Sky exposure below which the place counts as underground, so a lit cave mouth still reads as a cave. */
	private static final double UNDERGROUND_SKY = 0.2;
	/** Weather intensity above which rain is audible, as the old rain layer had it. */
	private static final float MIN_RAIN_INTENSITY = 0.1f;
	/** Names of the two biome types the scan can report. */
	private static final String SURFACE = "surface";
	private static final String UNDERGROUND = "underground";
	/**
	 * Largest Chebyshev radius the flood fill will walk. The visited bitset is a cube of the radius, so a runaway
	 * {@code air-distance} in a data file is clamped instead of asking for gigabytes: 64 is already 129^3 positions.
	 */
	private static final int MAX_AIR_RADIUS = 64;

	private static final int[] NEIGHBOUR_X = {1, -1, 0, 0, 0, 0};
	private static final int[] NEIGHBOUR_Y = {0, 0, 1, -1, 0, 0};
	private static final int[] NEIGHBOUR_Z = {0, 0, 0, 0, 1, -1};

	private final EngineScanSettings settings;
	private final List<AirPocketGroup> bands;
	/** Chebyshev radius the fill actually walks; {@code settings.airDistance()} clamped to {@link #MAX_AIR_RADIUS}. */
	private final int airRadius;
	private final int side;
	private final int sideSquared;
	/** Total weight of every position within {@link #airRadius}; the denominator of the air and feature ratios. */
	private final double normalizer;
	/** Names of every loaded blockgroup, so the snapshot stores a strength for each, zero included. */
	private final String[] featureNames;
	/** Block id to the indexes of the groups that contain it, or null for a block in no group. */
	private final int[][] featureGroupByBlock;

	private final BitSet visited;
	private final int[] queue;
	private final double[] featureCounts;

	/** Index of the canopy blockgroup in {@link #featureNames}, or -1 when the engine has no such group. */
	private final int canopyGroup;
	private final int[] heightSamples;
	private final TilePos eyePos = new TilePos();
	private final TilePos probePos = new TilePos();

	public BtaEnvironmentScanner(AmbientEngine engine) {
		this(engine.scan(), engine.blockGroups());
	}

	/**
	 * Builds a scanner for one engine. {@code groups} decides which block ids are reported as features; an empty set
	 * of groups simply reports no features.
	 */
	public BtaEnvironmentScanner(EngineScanSettings settings, BlockGroups groups) {
		if (settings == null) {
			throw new IllegalArgumentException("the environment scanner needs scan settings");
		}

		this.settings = settings;
		this.bands = settings.airPocketGroups();
		this.airRadius = Math.max(0, Math.min(settings.airDistance(), MAX_AIR_RADIUS));
		this.side = 2 * airRadius + 1;
		this.sideSquared = side * side;
		this.normalizer = AirPocketWeights.normalizer(airRadius, bands);

		this.featureNames = groups != null ? groups.names().toArray(new String[0]) : new String[0];
		this.featureGroupByBlock = buildFeatureTable(groups, featureNames);
		this.featureCounts = new double[featureNames.length];
		this.canopyGroup = indexOf(featureNames, CANOPY_GROUP);

		this.heightSamples = new int[Math.max(1, settings.averageHeightScanCount() * settings.averageHeightScanCount())];
		this.visited = new BitSet(sideSquared * side);
		this.queue = new int[Math.max(1, settings.airPocketCount())];
	}

	@Override
	public Environment scan(AmbianceContext ctx, Environment previous, boolean slowTick) {
		World world = ctx.world();
		int eyeX = ctx.blockX();
		int eyeY = ctx.eyeY();
		int eyeZ = ctx.blockZ();

		// The slow part runs when it is due, on the first tick, and after a dimension change, when the previous
		// snapshot describes a different world.
		boolean dimensionChanged = previous != null && previous.dimensionId() != world.dimension.id;
		SlowScan scan = slowTick || previous == null || dimensionChanged ? slowScan(world, eyeX, eyeY, eyeZ) : null;

		double averageHeight;
		double relativeMinHeight;
		double relativeMaxHeight;
		double air;
		double sky;
		Map<String, Double> biomeVolumes;
		Map<String, Double> features;

		if (scan != null) {
			averageHeight = scan.averageHeight;
			air = scan.air;
			sky = scan.sky;
			biomeVolumes = scan.biomeVolumes;
			features = scan.features;
			relativeMinHeight = scan.minHeight - eyeY;
			relativeMaxHeight = scan.maxHeight - eyeY;
		} else {
			averageHeight = previous.averageHeight();
			air = previous.air();
			sky = previous.sky();
			biomeVolumes = previous.biomeVolumes();
			features = previous.features();
			// The terrain has not moved between the two ticks, so only the eye's own height shifts the band.
			double drift = previous.absoluteHeight() - eyeY;
			relativeMinHeight = previous.relativeMinHeight() + drift;
			relativeMaxHeight = previous.relativeMaxHeight() + drift;
		}

		Weather weather = world.getCurrentWeather();
		WeatherManager weatherManager = world.getWeatherManager();
		float intensity = weatherManager != null ? weatherManager.getWeatherIntensity() : 0.0f;
		boolean precipitating = weather instanceof IPrecipitation;
		boolean snowing = weather == Weathers.OVERWORLD_SNOW || weather == Weathers.OVERWORLD_WINTER_SNOW;
		boolean storming = weather == Weathers.OVERWORLD_STORM;
		// The relocated rain rule: audible while a precipitation weather runs, not snow, and strong enough to hear. A
		// storm is rain by definition, so it does not wait for the intensity to pass the threshold.
		boolean raining = precipitating && !snowing && (storming || intensity > MIN_RAIN_INTENSITY);

		int underwater = measureUnderwaterDepth(world, eyeX, eyeY, eyeZ);

		eyePos.set(eyeX, eyeY, eyeZ);
		int fullLight = world.getFullBlockLightValue(eyeX, eyeY, eyeZ);
		int blockLight = world.getBlockLightValue(eyeX, eyeY, eyeZ);
		int skyLight = world.getSavedLightValue(LightLayer.Sky, eyePos);
		double temperature = world.getBlockTemperature(eyePos);

		// Checked on every tick, not only on the slow scan: walking through a door has to silence the outdoor layers
		// at once rather than two seconds later.
		boolean roofed = scanRoof(world, eyeX, eyeY, eyeZ);
		if (roofed) {
			sky = 0.0;
		}

		boolean underground = eyeY < averageHeight - UNDERGROUND_DEPTH || sky < UNDERGROUND_SKY;

		return Environment.builder()
			.dimensionId(world.dimension.id)
			.worldTime(world.getWorldTime())
			.night(!world.isDaytime())
			.raining(raining)
			.snowing(snowing)
			.storming(storming)
			.weatherIntensity(intensity)
			.underwater(underwater)
			.absoluteHeight(eyeY)
			.averageHeight(averageHeight)
			.relativeHeight(eyeY - averageHeight)
			.relativeMinHeight(relativeMinHeight)
			.relativeMaxHeight(relativeMaxHeight)
			.fullLight(fullLight)
			.blockLight(blockLight)
			.skyLight(skyLight)
			.temperature(temperature)
			.air(air)
			.sky(sky)
			.roofed(roofed)
			.season(currentSeason(world))
			.biomeCategory(dominantBiomeCategory(biomeVolumes))
			.biomeType(underground ? typeOrDefault(UNDERGROUND) : typeOrDefault(SURFACE))
			.standingOnBlockId(world.getBlockId(eyeX, ctx.blockY() - 1, eyeZ))
			.biomeVolumes(biomeVolumes)
			.features(features)
			.build();
	}

	/** The four scans that walk the world: terrain height, sky exposure, the air pocket fill, then the biomes. */
	private SlowScan slowScan(World world, int eyeX, int eyeY, int eyeZ) {
		SlowScan scan = new SlowScan();
		scanHeights(world, eyeX, eyeZ, scan);
		scan.sky = scanSky(world, eyeX, eyeY, eyeZ);
		scanAir(world, eyeX, eyeY, eyeZ, scan);
		scanBiomes(world, eyeX, eyeY, eyeZ, scan);
		return scan;
	}

	/**
	 * Averages the terrain height over a square grid of columns around the player and remembers the lowest and highest
	 * sample. Surface height is {@code findTopSolidBlock}, the same call the rain surface scan uses, so the average is
	 * in the same units as the eye's own height.
	 */
	private void scanHeights(World world, int eyeX, int eyeZ, SlowScan scan) {
		int count = Math.max(1, settings.averageHeightScanCount());
		int spacing = Math.max(1, settings.averageHeightScanDistance());

		int required = count * count;
		int[] samples = heightSamples.length >= required ? heightSamples : new int[required];
		int total = 0;
		int lowest = Integer.MAX_VALUE;
		int highest = Integer.MIN_VALUE;

		for (int column = 0; column < count; column++) {
			int dx = HeightMath.gridOffset(column, count, spacing);
			for (int row = 0; row < count; row++) {
				int dz = HeightMath.gridOffset(row, count, spacing);
				int height = world.findTopSolidBlock(eyeX + dx, eyeZ + dz);
				samples[total++] = height;
				lowest = Math.min(lowest, height);
				highest = Math.max(highest, height);
			}
		}

		scan.averageHeight = HeightMath.average(samples, total);
		scan.minHeight = lowest == Integer.MAX_VALUE ? scan.averageHeight : lowest;
		scan.maxHeight = highest == Integer.MIN_VALUE ? scan.averageHeight : highest;
	}

	/**
	 * How much of the sky the player can see: every column within {@code sky-distance} whose eye height sees the sky
	 * adds the distance it still has left, so a wall of solid rock scores nothing and an open field saturates. The
	 * counter is then mapped onto 0..1 through {@code sky-min-count} / {@code sky-max-count}.
	 */
	private double scanSky(World world, int eyeX, int eyeY, int eyeZ) {
		double skyDistance = settings.skyDistance();
		int radius = (int) Math.ceil(Math.max(0.0, skyDistance));
		double reachSquared = skyDistance * skyDistance;

		double counter = 0.0;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				double horizontal = (double) dx * dx + (double) dz * dz;
				// The horizontal distance alone already exceeds the radius, so the contribution would be zero.
				if (horizontal > reachSquared) {
					continue;
				}
				if (!world.canBlockSeeTheSky(eyeX + dx, eyeY, eyeZ + dz)) {
					continue;
				}
				counter += SkyMath.contribution(skyDistance, Math.sqrt(horizontal));
			}
		}

		double openness = SkyMath.value(counter, settings.skyMinCount(), settings.skyMaxCount());
		// A building in an open field scores full openness from the columns around it, which is how a roofed player
		// used to hear birds and wind. The roof above the eye decides for the player, not the field around them.
		return scanRoof(world, eyeX, eyeY, eyeZ) ? 0.0 : openness;
	}

	/**
	 * Whether a solid block sits within {@link #ROOF_SCAN} blocks above the eye. Air and the canopy group do not count:
	 * standing under leaves is still being outside, and a cave roof or a house ceiling is not.
	 */
	private boolean scanRoof(World world, int eyeX, int eyeY, int eyeZ) {
		int top = Math.min(world.getHeightBlocks() - 1, eyeY + ROOF_SCAN);
		for (int y = eyeY + 1; y <= top; y++) {
			int blockId = world.getBlockId(eyeX, y, eyeZ);
			if (blockId <= 0) {
				continue;
			}
			if (isCanopy(blockId)) {
				continue;
			}
			Block<?> block = blockId < Blocks.blocksList.length ? Blocks.blocksList[blockId] : null;
			if (block == null) {
				continue;
			}
			// Material opacity, not Block.blocksLight(): the block method defaults to false and only some logics
			// override it, while a material says whether it is opaque at all (air, gas, plants and portals are not).
			Material material = block.getMaterial();
			if (material != null && material.blocksLight()) {
				return true;
			}
		}
		return false;
	}

	/** A block of the canopy group, which a roof scan looks past instead of stopping at. */
	private boolean isCanopy(int blockId) {
		if (canopyGroup < 0 || blockId < 0 || blockId >= featureGroupByBlock.length) {
			return false;
		}
		int[] groups = featureGroupByBlock[blockId];
		if (groups == null) {
			return false;
		}
		for (int group : groups) {
			if (group == canopyGroup) {
				return true;
			}
		}
		return false;
	}

	/** The index of a name in an array, or -1. */
	private static int indexOf(String[] names, String wanted) {
		for (int index = 0; index < names.length; index++) {
			if (wanted.equals(names[index])) {
				return index;
			}
		}
		return -1;
	}

	/** The season the world reports, as an id the data files can match: spring, summer, fall, winter, or none. */
	private static String currentSeason(World world) {
		try {
			var manager = world.getSeasonManager();
			var season = manager != null ? manager.getCurrentSeason() : null;
			return SeasonNames.normalize(season != null ? season.getId() : null);
		} catch (RuntimeException ignored) {
			// A world without a season manager is not an error; it just has no seasons to react to.
			return "none";
		}
	}

	/** The category of the strongest biome the scan found, as the data files name it. */
	private static String dominantBiomeCategory(Map<String, Double> volumes) {
		String strongest = null;
		double highest = -1.0;
		for (Map.Entry<String, Double> entry : volumes.entrySet()) {
			double value = entry.getValue() != null ? entry.getValue() : 0.0;
			if (value > highest) {
				highest = value;
				strongest = entry.getKey();
			}
		}
		return BiomeCategory.fromKey(strongest).id();
	}

	/**
	 * The air pocket: a breadth-first flood fill from the eye through everything a player could breathe in, capped at
	 * {@code air-pocket-count} positions. Weighting each visited position by its distance band and dividing by the
	 * weight of the whole reachable cube gives how large the hollow around the player is; the sky bonus then says
	 * whether that hollow is open to the weather or buried. Every block the fill refuses to enter is a face and adds
	 * to its blockgroup's feature strength on the way out, which now includes the water and lava the fill stops at.
	 */
	private void scanAir(World world, int eyeX, int eyeY, int eyeZ, SlowScan scan) {
		int cap = queue.length;
		int airSkyDistance = Math.max(0, settings.airSkyDistance());
		double skyWeight = Math.max(0.0, settings.airSkyWeight());
		// The fill must not step outside the world: a position under the bedrock or above the build height is not air
		// the player can be in, and the light lookups there are not defined.
		int lowestY = 0;
		int highestY = world.getHeightBlocks() - 1;

		Arrays.fill(featureCounts, 0.0);
		visited.clear();

		int origin = areaIndex(0, 0, 0);
		visited.set(origin);
		queue[0] = origin;
		int head = 0;
		int tail = 1;

		double visitedWeight = 0.0;
		double skyBonus = 0.0;

		while (head < tail) {
			int packed = queue[head++];
			int dx = packed / sideSquared - airRadius;
			int remainder = packed % sideSquared;
			int dy = remainder / side - airRadius;
			int dz = remainder % side - airRadius;

			int distance = chebyshev(dx, dy, dz);
			visitedWeight += AirPocketWeights.weightFor(distance, bands);

			if (distance <= airSkyDistance && world.canBlockSeeTheSky(eyeX + dx, eyeY + dy, eyeZ + dz)) {
				skyBonus += AirMath.skyBonus(distance, airSkyDistance);
			}

			for (int direction = 0; direction < NEIGHBOUR_X.length; direction++) {
				int nx = dx + NEIGHBOUR_X[direction];
				int ny = dy + NEIGHBOUR_Y[direction];
				int nz = dz + NEIGHBOUR_Z[direction];

				// The fill walks a cube, so anything past its face is simply not part of the scan.
				if (Math.abs(nx) > airRadius || Math.abs(ny) > airRadius || Math.abs(nz) > airRadius) {
					continue;
				}
				if (eyeY + ny < lowestY || eyeY + ny > highestY) {
					continue;
				}

				int neighbourIndex = areaIndex(nx, ny, nz);
				if (visited.get(neighbourIndex)) {
					continue;
				}

				int blockId = world.getBlockId(eyeX + nx, eyeY + ny, eyeZ + nz);
				if (isPassable(blockId)) {
					visited.set(neighbourIndex);
					if (tail < cap) {
						queue[tail++] = neighbourIndex;
					}
				} else {
					addFeature(blockId, chebyshev(nx, ny, nz));
				}
			}
		}

		scan.air = AirMath.value(visitedWeight, normalizer, skyBonus * skyWeight, settings.airMin(), settings.airMax());

		for (int index = 0; index < featureNames.length; index++) {
			scan.features.put(featureNames[index], AirFeatures.strength(featureCounts[index], normalizer));
		}
	}

	/**
	 * Reads the biome at each point of a square grid around the player, weighting closer samples louder and keeping
	 * the loudest sample per biome key.
	 */
	private void scanBiomes(World world, int eyeX, int eyeY, int eyeZ, SlowScan scan) {
		int count = Math.max(1, settings.biomeScanCount());
		int spacing = Math.max(1, settings.biomeScanDistance());

		for (int column = 0; column < count; column++) {
			int dx = HeightMath.gridOffset(column, count, spacing);
			for (int row = 0; row < count; row++) {
				int dz = HeightMath.gridOffset(row, count, spacing);
				probePos.set(eyeX + dx, eyeY, eyeZ + dz);
				Biome biome = world.getBlockBiome(probePos);
				if (biome == null) {
					continue;
				}
				double distance = Math.sqrt((double) (dx * dx + dz * dz));
				BiomeMath.merge(scan.biomeVolumes, biome.getRegistryKey(),
					BiomeMath.distanceVolume(distance, spacing, count));
			}
		}
	}

	/**
	 * Water depth above the eye, counted exactly as the underwater layer counts it: the eye block itself is the first
	 * block, then the run of water directly above it. Zero when the eye is not in water.
	 */
	private int measureUnderwaterDepth(World world, int eyeX, int eyeY, int eyeZ) {
		probePos.set(eyeX, eyeY, eyeZ);
		if (!isWater(world, probePos)) {
			return 0;
		}

		return 1 + WaterDepth.waterAbove(eyeY, world.getHeightBlocks(), y -> {
			probePos.y = y;
			return isWater(world, probePos);
		});
	}

	/**
	 * Water is recognised by block identity against the two fluid blocks, not by hardcoded ids, so a reshuffled block
	 * list cannot silently break the measurement.
	 */
	private static boolean isWater(World world, TilePos pos) {
		Block<?> block = world.getBlockType(pos);
		return block != null && isWaterBlockId(block.id());
	}

	private static boolean isWaterBlockId(int blockId) {
		if (blockId < 0 || blockId >= Blocks.blocksList.length) {
			return false;
		}
		Block<?> block = Blocks.blocksList[blockId];
		return block == Blocks.FLUID_WATER_FLOWING || block == Blocks.FLUID_WATER_STILL;
	}

	/**
	 * A block the flood fill can walk through: only what a player could breathe in. Air passes, and so does anything
	 * that neither blocks motion nor holds a liquid (plants, torches, rails). A liquid does not pass: water and lava
	 * both report that they do not block motion, so a motion test alone would walk straight through an ocean, never
	 * reach its floor, and count the sea as air. Stopping at the liquid instead makes it a frontier face, which is
	 * where {@link #addFeature} counts it.
	 */
	private static boolean isPassable(int blockId) {
		if (blockId < 0 || blockId >= Blocks.blocksList.length) {
			return true;
		}

		Block<?> block = Blocks.blocksList[blockId];
		if (block == null) {
			return true;
		}

		Material material = block.getMaterial();
		if (material == null) {
			return true;
		}

		return AirPassability.passable(AirPassability.classify(isLiquid(material), material.blocksMotion()));
	}

	/**
	 * Recognises a liquid by its material type rather than by block id, so water, lava, acid and any liquid a mod
	 * adds are all caught. {@code MaterialLiquid} is the type every liquid material in BTA uses, and {@code
	 * isLiquid()} is the flag it overrides, so a modded material that only flips the flag is caught as well. Nothing
	 * here needs the fluid id constants, which keeps the rule working if the block list is reshuffled.
	 */
	private static boolean isLiquid(Material material) {
		return material instanceof MaterialLiquid || material.isLiquid();
	}

	/**
	 * Adds the distance weight of a frontier block to every group that holds it. A liquid reaches this on the face
	 * where the fill stopped, weighted by the same band as any other block the fill cannot walk into.
	 */
	private void addFeature(int blockId, int distance) {
		if (blockId < 0 || blockId >= featureGroupByBlock.length) {
			return;
		}

		int[] indexes = featureGroupByBlock[blockId];
		if (indexes == null) {
			return;
		}

		AirFeatures.add(featureCounts, indexes, distance, bands);
	}

	/** Packed position of a Chebyshev offset inside the visited cube. */
	private int areaIndex(int dx, int dy, int dz) {
		return ((dx + airRadius) * side + (dy + airRadius)) * side + (dz + airRadius);
	}

	private static int chebyshev(int dx, int dy, int dz) {
		return Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
	}

	/** The biome type the settings allow, falling back to the engine's default type. */
	private String typeOrDefault(String wanted) {
		return settings.biomeTypes().contains(wanted) ? wanted : settings.defaultBiomeType();
	}

	/**
	 * Builds the block id to blockgroup index table once. A dense array indexed by block id keeps the frontier check
	 * to one array read and no boxing, since a flood fill can look at thousands of blocks.
	 */
	private static int[][] buildFeatureTable(BlockGroups groups, String[] names) {
		int[][] table = new int[Blocks.blocksList.length][];
		if (groups == null) {
			return table;
		}

		for (int index = 0; index < names.length; index++) {
			BlockGroup group = groups.get(names[index]);
			if (group == null) {
				continue;
			}
			for (int id : group.ids()) {
				if (id < 0 || id >= table.length) {
					continue;
				}
				int[] existing = table[id];
				if (existing == null) {
					table[id] = new int[]{index};
				} else {
					int[] updated = Arrays.copyOf(existing, existing.length + 1);
					updated[existing.length] = index;
					table[id] = updated;
				}
			}
		}

		return table;
	}

	/** The slow part of a snapshot, before it is folded into the immutable one. */
	private static final class SlowScan {
		private double averageHeight;
		private double minHeight;
		private double maxHeight;
		private double air;
		private double sky;
		private final Map<String, Double> biomeVolumes = new LinkedHashMap<>();
		private final Map<String, Double> features = new LinkedHashMap<>();
	}
}
