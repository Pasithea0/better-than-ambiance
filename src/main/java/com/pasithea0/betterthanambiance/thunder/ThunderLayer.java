package com.pasithea0.betterthanambiance.thunder;

import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import com.pasithea0.betterthanambiance.core.AmbianceContext;
import com.pasithea0.betterthanambiance.core.AmbianceLayer;
import com.pasithea0.betterthanambiance.core.AmbianceRandom;
import com.pasithea0.betterthanambiance.sound.AmbianceSounds;
import net.minecraft.client.sound.SoundEngine;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.world.weather.Weathers;

import java.util.Random;

/**
 * Random thunder during storms.
 */
public final class ThunderLayer implements AmbianceLayer {
	private static final Random RANDOM = AmbianceRandom.RANDOM;

	private static final float CLOSE_THUNDER_CHANCE = 0.6f;
	private static final float CLOSE_OFFSET_BLOCKS = 16.0f;
	private static final float DISTANT_OFFSET_BLOCKS = 48.0f;
	private static final float BASE_VOLUME = 0.8f;
	private static final float INTENSITY_VOLUME = 0.2f;
	private static final float BASE_PITCH = 0.9f;
	private static final float PITCH_SPREAD = 0.2f;

	private int nextThunderTick = ThunderSchedule.initialDelay(RANDOM);

	@Override
	public void tick(AmbianceContext ctx) {
		if (ctx.world().getCurrentWeather() != Weathers.OVERWORLD_STORM) {
			nextThunderTick = ThunderSchedule.initialDelay(RANDOM);
			return;
		}

		float intensity = ctx.world().getWeatherManager().getWeatherIntensity();

		if (!ThunderSchedule.countsDown(intensity)) {
			return;
		}

		nextThunderTick = ThunderSchedule.advance(nextThunderTick, intensity);
		if (nextThunderTick > 0) {
			return;
		}

		if (!ThunderSchedule.roll(RANDOM, intensity)) {
			nextThunderTick = ThunderSchedule.retryDelay(RANDOM);
			return;
		}

		playThunder(ctx, intensity);

		nextThunderTick = ThunderSchedule.postPlayDelay(RANDOM, intensity);
	}

	private void playThunder(AmbianceContext ctx, float intensity) {
		boolean isClose = RANDOM.nextFloat() < CLOSE_THUNDER_CHANCE;
		String sound = isClose ? AmbianceSounds.THUNDER_CLOSE : AmbianceSounds.THUNDER_DISTANT;

		float volume = (BASE_VOLUME + intensity * INTENSITY_VOLUME) * AmbianceOptions.volume(AmbianceOptions.THUNDER_VOLUME);
		float pitch = BASE_PITCH + RANDOM.nextFloat() * PITCH_SPREAD;

		float range = isClose ? CLOSE_OFFSET_BLOCKS : DISTANT_OFFSET_BLOCKS;
		float x = (float) ctx.player().x + (RANDOM.nextFloat() - 0.5f) * range * 2;
		float z = (float) ctx.player().z + (RANDOM.nextFloat() - 0.5f) * range * 2;
		float y = (float) ctx.player().y;

		SoundEngine snd = ctx.mc().sndManager;
		if (snd == null) {
			return;
		}

		SoundCategory category = AmbianceOptions.category(SoundCategory.WEATHER_SOUNDS);
		snd.playSoundAt(sound, category, x, y, z, volume, pitch);
	}
}
