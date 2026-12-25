package com.pasithea0.betterthanambiance.underwater;

import com.pasithea0.betterthanambiance.BetterThanAmbiance;
import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import com.pasithea0.betterthanambiance.core.AmbianceContext;
import com.pasithea0.betterthanambiance.core.AmbianceLayer;
import com.pasithea0.betterthanambiance.core.AmbianceRandom;
import com.pasithea0.betterthanambiance.rain.BlockTypeMappings;
import com.pasithea0.betterthanambiance.sound.AmbianceSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sound.SoundEngine;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.world.World;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Underwater ambience: a looping bed whose volume follows the depth, plus occasional one-shots.
 */
public final class UnderwaterLayer implements AmbianceLayer {
	private static final Random RANDOM = AmbianceRandom.RANDOM;

	private static final Map<String, Boolean> cachedVorbisAssets = new HashMap<>();
	private static final Map<String, Boolean> cachedVorbisWarnings = new HashMap<>();

	private static Object soundSystem = null;
	private static Method playingMethod = null;
	private static Method stopMethod = null;
	private static Method setVolumeMethod = null;
	private static boolean reflectionInitialized = false;

	private static final float ADDITIONS_CHANCE = 0.70f;
	private static final float RARE_CHANCE = 0.09f;
	private static final float ULTRA_RARE_CHANCE = 0.01f;

	private static final int ADDITIONS_INTERVAL_MIN_TICKS = 80;
	private static final int ADDITIONS_INTERVAL_MAX_TICKS = 140;

	private static final int RARE_INTERVAL_MIN_TICKS = 160;
	private static final int RARE_INTERVAL_MAX_TICKS = 260;

	private static final int ULTRA_RARE_INTERVAL_MIN_TICKS = 320;
	private static final int ULTRA_RARE_INTERVAL_MAX_TICKS = 520;

	private static final int MIN_DEPTH_FOR_AMBIENCE = 5;
	private static final int FULL_DEPTH_FOR_AMBIENCE = 20;

	private static final String[] LOOP_AMBIENCE_SOUNDS = {
		AmbianceSounds.UNDERWATER_AMBIENCE
	};

	private static final String[] ADDITION_SOUNDS = {
		AmbianceSounds.BUBBLES_1,
		AmbianceSounds.BUBBLES_2,
		AmbianceSounds.BUBBLES_3,
		AmbianceSounds.BUBBLES_4,
		AmbianceSounds.BUBBLES_5,
		AmbianceSounds.BUBBLES_6,
		AmbianceSounds.UNDERWATER_ANIMAL_1
	};

	private static final String[] RARE_SOUNDS = {
		AmbianceSounds.UNDERWATER_BASS_WHALE_1,
		AmbianceSounds.UNDERWATER_BASS_WHALE_2,
		AmbianceSounds.UNDERWATER_CRACKLES_1,
		AmbianceSounds.UNDERWATER_CRACKLES_2,
		AmbianceSounds.UNDERWATER_DRIPLETS_1,
		AmbianceSounds.UNDERWATER_DRIPLETS_2,
		AmbianceSounds.UNDERWATER_EARTH_CRACK,
		AmbianceSounds.UNDERWATER_ANIMAL_2
	};

	private static final String[] ULTRA_RARE_SOUNDS = {
		AmbianceSounds.UNDERWATER_DARK_1,
		AmbianceSounds.UNDERWATER_DARK_2,
		AmbianceSounds.UNDERWATER_DARK_3,
		AmbianceSounds.UNDERWATER_DARK_4
	};

	private static final String AMBIENCE_LOOP_ID = "betterthanambiance_underwater_ambience";

	private static final float FADE_IN_SPEED = 0.005f;
	private static final float FADE_OUT_SPEED = 0.02f;

	private Minecraft mc;
	private World world;
	private Player player;

	private boolean wasUnderwater = false;
	private int additionsCooldownTicks = 0;
	private int rareCooldownTicks = 0;
	private int ultraRareCooldownTicks = 0;
	private float ambienceFadeVolume = 0.0f;
	private float ambienceTargetVolume = 0.0f;
	private int eyeY = 0;

	private static void initSoundSystem() {
		if (reflectionInitialized) return;
		reflectionInitialized = true;
		try {
			Method getter = SoundEngine.class.getMethod("getSoundSystem");
			soundSystem = getter.invoke(null);
			if (soundSystem == null) {
				BetterThanAmbiance.LOGGER.warn("SoundEngine.getSoundSystem() returned null");
				return;
			}
			Class<?> ssClass = soundSystem.getClass();
			playingMethod = ssClass.getMethod("playing", String.class);
			stopMethod = ssClass.getMethod("stop", String.class);
			setVolumeMethod = ssClass.getMethod("setVolume", String.class, float.class);
			BetterThanAmbiance.LOGGER.info("Hooked into SoundSystem via getSoundSystem()");
		} catch (Exception e) {
			BetterThanAmbiance.LOGGER.warn("Failed to get SoundSystem: {}", e.getMessage());
		}
	}

	private static boolean isPlaying() {
		if (soundSystem == null || playingMethod == null) return false;
		try {
			return (Boolean) playingMethod.invoke(soundSystem, AMBIENCE_LOOP_ID);
		} catch (Exception e) {
			return false;
		}
	}

	private static void stopAmbience() {
		if (soundSystem == null || stopMethod == null) return;
		try {
			stopMethod.invoke(soundSystem, AMBIENCE_LOOP_ID);
		} catch (Exception e) {
		}
	}

	private static void setAmbienceVolume(float volume) {
		if (soundSystem == null || setVolumeMethod == null) return;
		try {
			setVolumeMethod.invoke(soundSystem, AMBIENCE_LOOP_ID, volume);
		} catch (Exception e) {
		}
	}

	@Override
	public void tick(AmbianceContext ctx) {
		this.mc = ctx.mc();
		this.world = ctx.world();
		this.player = ctx.player();
		this.eyeY = ctx.eyeY();
		tickInternal();
	}

	private void tickInternal() {
		if (!AmbianceOptions.underwaterEnabled()) {
			reset();
			return;
		}

		initSoundSystem();

		boolean underwater = isPlayerHeadUnderwater();
		if (!underwater) {
			if (wasUnderwater) {
				reset();
			}
			wasUnderwater = false;
			return;
		}

		if (!wasUnderwater) {
			additionsCooldownTicks = AmbianceRandom.betweenInclusive(ADDITIONS_INTERVAL_MIN_TICKS, ADDITIONS_INTERVAL_MAX_TICKS);
			rareCooldownTicks = AmbianceRandom.betweenInclusive(RARE_INTERVAL_MIN_TICKS, RARE_INTERVAL_MAX_TICKS);
			ultraRareCooldownTicks = AmbianceRandom.betweenInclusive(ULTRA_RARE_INTERVAL_MIN_TICKS, ULTRA_RARE_INTERVAL_MAX_TICKS);
			ambienceFadeVolume = 0.0f;
		}

		wasUnderwater = true;

		int surfaceY = getSurfaceY();
		int depth = surfaceY - eyeY;
		ambienceTargetVolume = calculateDepthVolume(depth);

		updateAmbienceLoop();

		if (additionsCooldownTicks-- <= 0) {
			if (RANDOM.nextFloat() < ADDITIONS_CHANCE) {
				playRandomFromGroup(ADDITION_SOUNDS, ambienceFadeVolume);
			}
			additionsCooldownTicks = AmbianceRandom.betweenInclusive(ADDITIONS_INTERVAL_MIN_TICKS, ADDITIONS_INTERVAL_MAX_TICKS);
		}

		if (rareCooldownTicks-- <= 0) {
			if (RANDOM.nextFloat() < RARE_CHANCE) {
				playRandomFromGroup(RARE_SOUNDS, ambienceFadeVolume);
			}
			rareCooldownTicks = AmbianceRandom.betweenInclusive(RARE_INTERVAL_MIN_TICKS, RARE_INTERVAL_MAX_TICKS);
		}

		if (ultraRareCooldownTicks-- <= 0) {
			if (RANDOM.nextFloat() < ULTRA_RARE_CHANCE) {
				playRandomFromGroup(ULTRA_RARE_SOUNDS, ambienceFadeVolume);
			}
			ultraRareCooldownTicks = AmbianceRandom.betweenInclusive(ULTRA_RARE_INTERVAL_MIN_TICKS, ULTRA_RARE_INTERVAL_MAX_TICKS);
		}
	}

	private void updateAmbienceLoop() {
		if (soundSystem == null) return;

		boolean playing = isPlaying();

		if (ambienceTargetVolume <= 0.01f) {
			if (playing) {
				ambienceFadeVolume -= FADE_OUT_SPEED;
				if (ambienceFadeVolume <= 0.0f) {
					ambienceFadeVolume = 0.0f;
					stopAmbience();
				} else {
					setAmbienceVolume(calculateFinalVolume());
				}
			}
			return;
		}

		if (ambienceFadeVolume < ambienceTargetVolume) {
			ambienceFadeVolume = Math.min(ambienceFadeVolume + FADE_IN_SPEED, ambienceTargetVolume);
		} else if (ambienceFadeVolume > ambienceTargetVolume) {
			ambienceFadeVolume = Math.max(ambienceFadeVolume - FADE_OUT_SPEED, ambienceTargetVolume);
		}

		if (!playing) {
			String sound = pickVorbisSoundOrNull(LOOP_AMBIENCE_SOUNDS);
			if (sound != null && ambienceFadeVolume > 0.05f) {
				SoundCategory category = AmbianceOptions.category(SoundCategory.WORLD_SOUNDS);
				mc.sndManager.playSoundWithIdAtPos(sound, category,
					(float) player.x, (float) player.y, (float) player.z,
					0.001f, 1.0f, AMBIENCE_LOOP_ID);
				setAmbienceVolume(calculateFinalVolume());
			}
		} else {
			setAmbienceVolume(calculateFinalVolume());
		}
	}

	private float calculateFinalVolume() {
		return getVolume(AmbianceSounds.UNDERWATER_AMBIENCE) * getUnderwaterVolumeMultiplier() * ambienceFadeVolume;
	}

	private static float calculateDepthVolume(int depth) {
		if (depth < MIN_DEPTH_FOR_AMBIENCE) {
			return 0.0f;
		}
		if (depth >= FULL_DEPTH_FOR_AMBIENCE) {
			return 1.0f;
		}
		return (float) (depth - MIN_DEPTH_FOR_AMBIENCE) / (float) (FULL_DEPTH_FOR_AMBIENCE - MIN_DEPTH_FOR_AMBIENCE);
	}

	private int getSurfaceY() {
		int x = (int) Math.floor(player.x);
		int z = (int) Math.floor(player.z);
		for (int y = world.getHeightBlocks() - 1; y >= 0; y--) {
			if (BlockTypeMappings.WATER_BLOCKS.contains(world.getBlockId(x, y, z))) {
				return y + 1;
			}
		}
		return eyeY;
	}

	private boolean isPlayerHeadUnderwater() {
		int x = (int) Math.floor(player.x);
		int z = (int) Math.floor(player.z);
		return BlockTypeMappings.WATER_BLOCKS.contains(world.getBlockId(x, eyeY, z));
	}

	private void playRandomFromGroup(String[] group, float depthMultiplier) {
		if (group.length == 0) {
			return;
		}

		String sound = pickVorbisSoundOrNull(group);
		if (sound == null) {
			return;
		}
		float volume = getVolume(sound) * getUnderwaterVolumeMultiplier() * depthMultiplier;
		if (volume <= 0.01f) {
			return;
		}

		SoundCategory category = AmbianceOptions.category(SoundCategory.WORLD_SOUNDS);
		mc.sndManager.playSoundAt(
			sound,
			category,
			(float) player.x,
			(float) player.y,
			(float) player.z,
			volume,
			1.0f
		);
	}

	private static String pickVorbisSoundOrNull(String[] group) {
		for (int attempt = 0; attempt < group.length; attempt++) {
			String sound = group[RANDOM.nextInt(group.length)];
			if (isSoundEventVorbis(sound)) {
				return sound;
			}
		}
		return null;
	}

	private static boolean isSoundEventVorbis(String soundEventId) {
		if (soundEventId == null) {
			return false;
		}
		Boolean cached = cachedVorbisAssets.get(soundEventId);
		if (cached != null) {
			return cached;
		}

		String assetPath = soundEventIdToAssetPath(soundEventId);
		boolean isVorbis = isAssetVorbis(assetPath);
		cachedVorbisAssets.put(soundEventId, isVorbis);

		if (!isVorbis && !Boolean.TRUE.equals(cachedVorbisWarnings.get(soundEventId))) {
			cachedVorbisWarnings.put(soundEventId, true);
			BetterThanAmbiance.LOGGER.warn("Skipping non-Vorbis OGG asset for {}: {}", soundEventId, assetPath);
		}

		return isVorbis;
	}

	private static String soundEventIdToAssetPath(String soundEventId) {
		int index = soundEventId.indexOf(':');
		String key = index >= 0 ? soundEventId.substring(index + 1) : soundEventId;
		return "/assets/" + BetterThanAmbiance.MOD_ID + "/sounds/" + key + ".ogg";
	}

	private static boolean isAssetVorbis(String classpathAssetPath) {
		try (InputStream in = UnderwaterLayer.class.getResourceAsStream(classpathAssetPath)) {
			if (in == null) {
				return false;
			}
			byte[] buffer = new byte[4096];
			int len = in.read(buffer);
			if (len <= 0) {
				return false;
			}
			for (int i = 0; i <= len - 6; i++) {
				if (buffer[i] == 'v'
					&& buffer[i + 1] == 'o'
					&& buffer[i + 2] == 'r'
					&& buffer[i + 3] == 'b'
					&& buffer[i + 4] == 'i'
					&& buffer[i + 5] == 's') {
					return true;
				}
			}
			return false;
		} catch (IOException e) {
			return false;
		}
	}

	private static float getVolume(String sound) {
		if (AmbianceSounds.UNDERWATER_AMBIENCE.equals(sound)) return 0.65f;

		if (AmbianceSounds.UNDERWATER_BASS_WHALE_1.equals(sound)) return 0.45f;
		if (AmbianceSounds.UNDERWATER_BASS_WHALE_2.equals(sound)) return 0.50f;

		if (AmbianceSounds.UNDERWATER_CRACKLES_1.equals(sound)) return 0.70f;

		if (AmbianceSounds.UNDERWATER_DRIPLETS_1.equals(sound)) return 0.50f;
		if (AmbianceSounds.UNDERWATER_DRIPLETS_2.equals(sound)) return 0.50f;

		if (AmbianceSounds.UNDERWATER_DARK_2.equals(sound)) return 0.70f;

		return 1.0f;
	}

	private float getUnderwaterVolumeMultiplier() {
		return AmbianceOptions.volume(AmbianceOptions.UNDERWATER_VOLUME);
	}

	@Override
	public void reset() {
		wasUnderwater = false;
		additionsCooldownTicks = 0;
		rareCooldownTicks = 0;
		ultraRareCooldownTicks = 0;
		ambienceFadeVolume = 0.0f;
		ambienceTargetVolume = 0.0f;

		stopAmbience();
	}
}
