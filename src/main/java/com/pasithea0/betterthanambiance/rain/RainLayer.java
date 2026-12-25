package com.pasithea0.betterthanambiance.rain;

import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import com.pasithea0.betterthanambiance.core.AmbianceContext;
import com.pasithea0.betterthanambiance.core.AmbianceLayer;
import com.pasithea0.betterthanambiance.core.AmbianceRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.option.OptionFloat;
import net.minecraft.client.sound.SoundEngine;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.world.World;
import net.minecraft.core.world.weather.IPrecipitation;
import net.minecraft.core.world.weather.Weather;
import net.minecraft.core.world.weather.Weathers;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Plays a rain sound on the blocks the player can hear around them.
 *
 * <p>Every {@link #TICK_INTERVAL} ticks the surfaces around the player are scanned once; each material found that is not
 * cooling down gets one of its surfaces picked at random and, if the sound is audible, played. The player's own cover
 * decides whether the shielded variant of that material is used.</p>
 */
public final class RainLayer implements AmbianceLayer {
	private static final Random RANDOM = AmbianceRandom.RANDOM;

	private static final float MIN_WEATHER_INTENSITY = 0.1f;
	private static final float GLOBAL_GAIN = 2.0f;
	private static final float MIN_AUDIBLE_VOLUME = 0.01f;

	private static final int SOUND_COOLDOWN_MIN = 25;
	private static final int SOUND_COOLDOWN_MAX = 40;
	private static final int TICK_INTERVAL = 3;

	private static final RainMaterial[] MATERIALS = RainMaterial.values();

	/** Ticks left before a material may sound again; only materials with a running cooldown are in here. */
	private final Map<RainMaterial, Integer> cooldowns = new EnumMap<>(RainMaterial.class);
	/** Materials shielding the player right now, refilled on every scan so the loop never allocates. */
	private final EnumSet<RainMaterial> coverMaterials = EnumSet.noneOf(RainMaterial.class);

	private int tickCounter = 0;
	private boolean lastRainState = false;

	@Override
	public void tick(AmbianceContext ctx) {
		Minecraft mc = ctx.mc();
		World world = ctx.world();
		Player player = ctx.player();

		tickCooldowns();

		if (++tickCounter % TICK_INTERVAL != 0) {
			return;
		}

		if (!isRaining(world)) {
			if (lastRainState) {
				cleanup();
				lastRainState = false;
			}
			return;
		}

		lastRainState = true;

		if (cooldowns.size() >= MATERIALS.length) {
			return;
		}

		float intensity = world.getWeatherManager().getWeatherIntensity();
		int playerX = ctx.blockX();
		int playerY = ctx.blockY();
		int playerZ = ctx.blockZ();

		collectCoverMaterials(world, playerX, playerY, playerZ);
		List<RainSurfaceScanner.Surface> surfaces = RainSurfaceScanner.scan(world, playerX, playerY, playerZ);

		if (surfaces.isEmpty()) {
			return;
		}

		SoundCategory category = AmbianceOptions.category(SoundCategory.WEATHER_SOUNDS);

		for (RainMaterial material : MATERIALS) {
			if (cooldowns.containsKey(material)) {
				continue;
			}

			RainSurfaceScanner.Surface surface = pickSurface(surfaces, material);
			if (surface != null) {
				playSurfaceSound(mc, world, player, category, material, surface, intensity);
			}
		}
	}

	@Override
	public void reset() {
		cleanup();
		coverMaterials.clear();
		lastRainState = false;
	}

	/** One uniform pick among the surfaces of this material, or null when the scan found none. */
	private static RainSurfaceScanner.Surface pickSurface(List<RainSurfaceScanner.Surface> surfaces,
		RainMaterial material) {
		int count = 0;
		for (RainSurfaceScanner.Surface surface : surfaces) {
			if (surface.material() == material) {
				count++;
			}
		}

		if (count == 0) {
			return null;
		}

		int wanted = RANDOM.nextInt(count);
		for (RainSurfaceScanner.Surface surface : surfaces) {
			if (surface.material() == material && wanted-- == 0) {
				return surface;
			}
		}

		return null;
	}

	private void playSurfaceSound(Minecraft mc, World world, Player player, SoundCategory category,
		RainMaterial material, RainSurfaceScanner.Surface surface, float intensity) {
		boolean covered = coverMaterials.contains(material.family());
		String sound = material.soundFor(covered);

		if (sound == null) {
			return;
		}

		float volume = calculateVolume(player, surface, intensity, material, covered);

		if (volume <= MIN_AUDIBLE_VOLUME) {
			return;
		}

		float pitch = 0.8f + RANDOM.nextFloat() * 0.4f;
		float x = surface.x() + 0.5f;
		float y = surface.y() + 0.5f;
		float z = surface.z() + 0.5f;

		SoundEngine snd = mc.sndManager;
		if (snd != null) {
			snd.playSoundAt(sound, category, x, y, z, volume, pitch);
		} else {
			world.playSoundEffect(null, category, x, y, z, sound, volume, pitch);
		}

		cooldowns.put(material, AmbianceRandom.betweenInclusive(SOUND_COOLDOWN_MIN, SOUND_COOLDOWN_MAX));
	}

	private static float calculateVolume(Player player, RainSurfaceScanner.Surface surface, float intensity,
		RainMaterial material, boolean covered) {
		double dx = (surface.x() + 0.5) - player.x;
		double dy = (surface.y() + 0.5) - player.y;
		double dz = (surface.z() + 0.5) - player.z;
		float distance = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

		float volume = 0.3f * intensity * intensity;
		volume *= 1.0f / (1.0f + distance);
		volume *= AmbianceOptions.volume(rainVolumeOption(material.family()));

		if (covered) {
			volume *= AmbianceOptions.volume(muffledVolumeOption(material.family()));
		}

		return volume * GLOBAL_GAIN;
	}

	private static OptionFloat rainVolumeOption(RainMaterial family) {
		return switch (family) {
			case METAL -> AmbianceOptions.METAL_RAIN_VOLUME;
			case GLASS -> AmbianceOptions.GLASS_RAIN_VOLUME;
			case FABRIC -> AmbianceOptions.FABRIC_RAIN_VOLUME;
			case LAVA -> AmbianceOptions.LAVA_RAIN_VOLUME;
			case FOLIAGE -> AmbianceOptions.FOLIAGE_RAIN_VOLUME;
			case WATER -> AmbianceOptions.WATER_RAIN_VOLUME;
			case NOTEBLOCK -> AmbianceOptions.NOTEBLOCK_RAIN_VOLUME;
			case STONE -> AmbianceOptions.STONE_RAIN_VOLUME;
			case WOOD -> AmbianceOptions.WOOD_RAIN_VOLUME;
			case PLASTIC -> AmbianceOptions.PLASTIC_RAIN_VOLUME;
			default -> null;
		};
	}

	private static OptionFloat muffledVolumeOption(RainMaterial family) {
		return switch (family) {
			case METAL -> AmbianceOptions.METAL_MUFFLED_VOLUME;
			case GLASS -> AmbianceOptions.GLASS_MUFFLED_VOLUME;
			case FABRIC -> AmbianceOptions.FABRIC_MUFFLED_VOLUME;
			case LAVA -> AmbianceOptions.LAVA_MUFFLED_VOLUME;
			case FOLIAGE -> AmbianceOptions.FOLIAGE_MUFFLED_VOLUME;
			case WATER -> AmbianceOptions.WATER_MUFFLED_VOLUME;
			case NOTEBLOCK -> AmbianceOptions.NOTEBLOCK_MUFFLED_VOLUME;
			case STONE -> AmbianceOptions.STONE_MUFFLED_VOLUME;
			case WOOD -> AmbianceOptions.WOOD_MUFFLED_VOLUME;
			case PLASTIC -> AmbianceOptions.PLASTIC_MUFFLED_VOLUME;
			default -> null;
		};
	}

	/**
	 * Materials of the blocks between the player's head and the sky in the player's own column. Filled once per scan.
	 */
	private void collectCoverMaterials(World world, int playerX, int playerY, int playerZ) {
		coverMaterials.clear();

		int rainLevel = world.findTopSolidBlock(playerX, playerZ);

		if (playerY >= rainLevel - 1) {
			return;
		}

		for (int y = playerY + 1; y <= rainLevel; y++) {
			int blockId = world.getBlockId(playerX, y, playerZ);

			if (blockId <= 0 || blockId >= Blocks.solid.length) {
				continue;
			}

			if (!Blocks.solid[blockId]) {
				Block<?> block = Blocks.blocksList[blockId];
				if (block == null || !block.isSolidRender()) {
					continue;
				}
			}

			RainMaterial material = BlockRainMaterials.materialOf(blockId);
			if (material != null) {
				coverMaterials.add(material.family());
			}
		}
	}

	private static boolean isRaining(World world) {
		Weather currentWeather = world.getCurrentWeather();
		if (currentWeather == null || !(currentWeather instanceof IPrecipitation)) {
			return false;
		}

		if (currentWeather == Weathers.OVERWORLD_SNOW ||
			currentWeather == Weathers.OVERWORLD_WINTER_SNOW) {
			return false;
		}

		return world.getWeatherManager().getWeatherIntensity() > MIN_WEATHER_INTENSITY;
	}

	private void tickCooldowns() {
		if (cooldowns.isEmpty()) {
			return;
		}

		cooldowns.entrySet().removeIf(entry -> {
			int remaining = entry.getValue() - 1;
			if (remaining <= 0) {
				return true;
			}
			entry.setValue(remaining);
			return false;
		});
	}

	private void cleanup() {
		cooldowns.clear();
	}
}
