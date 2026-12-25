package com.pasithea0.betterthanambiance.thunder;

import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import com.pasithea0.betterthanambiance.core.AmbianceContext;
import com.pasithea0.betterthanambiance.core.AmbianceLayer;
import com.pasithea0.betterthanambiance.core.AmbianceRandom;
import com.pasithea0.betterthanambiance.sound.AmbianceSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.world.World;
import net.minecraft.core.world.weather.Weathers;

import java.util.Random;

/**
 * Random thunder during storms.
 */
public final class ThunderLayer implements AmbianceLayer {
	private static final Random RANDOM = AmbianceRandom.RANDOM;

	private int nextThunderTick = getRandomDelay();

	private Minecraft mc;
	private World world;
	private Player player;

	private static int getRandomDelay() {
		return (30 * 20) + RANDOM.nextInt((200 - 30) * 20);
	}

	@Override
	public void tick(AmbianceContext ctx) {
		this.mc = ctx.mc();
		this.world = ctx.world();
		this.player = ctx.player();
		tickInternal();
	}

	private void tickInternal() {
		if (world.getCurrentWeather() != Weathers.OVERWORLD_STORM) {
			nextThunderTick = getRandomDelay();
			return;
		}

		float intensity = world.getWeatherManager().getWeatherIntensity();

		if (intensity <= 0.4f) {
			return;
		}

		nextThunderTick--;

		if (intensity > 0.7f) {
			nextThunderTick--;
		}
		if (intensity > 0.9f) {
			nextThunderTick--;
		}

		if (nextThunderTick > 0) {
			return;
		}

		if (RANDOM.nextFloat() > (0.3f + intensity * 0.7f)) {
			nextThunderTick = 20 + RANDOM.nextInt(120);
			return;
		}

		playRandomThunder(intensity);

		int baseMin = intensity > 0.8f ? 10 * 20 : 30 * 20;
		int baseMax = intensity > 0.8f ? 90 * 20 : 200 * 20;

		nextThunderTick = baseMin + RANDOM.nextInt(baseMax - baseMin);
	}

	private void playRandomThunder(float intensity) {
		boolean isClose = RANDOM.nextFloat() < 0.6f;
		String sound = isClose ? AmbianceSounds.THUNDER_CLOSE : AmbianceSounds.THUNDER_DISTANT;

		float baseVolume = 0.8f + (intensity * 0.2f);
		baseVolume *= AmbianceOptions.volume(AmbianceOptions.THUNDER_VOLUME);

		float pitch = 0.9f + RANDOM.nextFloat() * 0.2f;

		SoundCategory category = AmbianceOptions.category(SoundCategory.WEATHER_SOUNDS);

		float range = isClose ? 16.0f : 48.0f;
		float x = (float) player.x + (RANDOM.nextFloat() - 0.5f) * range * 2;
		float z = (float) player.z + (RANDOM.nextFloat() - 0.5f) * range * 2;
		float y = (float) player.y;

		mc.sndManager.playSoundAt(sound, category, x, y, z, baseVolume, pitch);
	}
}
