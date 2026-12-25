package com.pasithea0.betterthanambiance.underwater;

import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import com.pasithea0.betterthanambiance.core.AmbianceContext;
import com.pasithea0.betterthanambiance.core.AmbianceLayer;
import com.pasithea0.betterthanambiance.core.AmbianceRandom;
import com.pasithea0.betterthanambiance.sound.AmbianceSounds;
import com.pasithea0.betterthanambiance.sound.SoundSystemAccess;
import com.pasithea0.betterthanambiance.sound.VorbisCheck;
import net.minecraft.client.sound.SoundEngine;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;

import java.util.Arrays;
import java.util.Random;

/**
 * Underwater ambience: a looping bed whose volume follows how deep the player's head is, plus occasional one-shots.
 *
 * <p>Depth is measured at the player's eye: if the eye block is water, the depth is 1 plus the run of water blocks
 * directly above it, stopping at the first non-water block. That makes a body of water count as deep as the water
 * actually over the head, so a cave lake under the ocean is as deep as the lake, not as deep as the ocean above it.
 */
public final class UnderwaterLayer implements AmbianceLayer {
	private static final Random RANDOM = AmbianceRandom.RANDOM;

	private static final String LOOP_SOUND_ID = AmbianceSounds.UNDERWATER_AMBIENCE;
	private static final String LOOP_INSTANCE_ID = "betterthanambiance_underwater_ambience";
	private static final float LOOP_BASE_VOLUME = 0.65f;

	private static final float FADE_IN_SPEED = 0.005f;
	private static final float FADE_OUT_SPEED = 0.02f;

	/** Fade level above which the loop may be started. */
	private static final float START_THRESHOLD = 0.05f;
	/** Depth volume at or below which the loop fades out and stops. */
	private static final float TARGET_STOP_THRESHOLD = 0.01f;
	/** The volume the loop is started with, before the first setVolume arrives. */
	private static final float START_VOLUME = 0.001f;
	/** A one-shot quieter than this is not worth a sound channel. */
	private static final float MIN_AUDIBLE_VOLUME = 0.01f;

	private final int[] groupCooldowns = new int[UnderwaterSound.Group.values().length];

	private boolean wasUnderwater;
	private float ambienceFadeVolume;
	private float ambienceTargetVolume;

	@Override
	public void tick(AmbianceContext ctx) {
		if (!AmbianceOptions.underwaterEnabled()) {
			reset();
			return;
		}

		int depth = measureDepth(ctx);
		if (depth <= 0) {
			if (wasUnderwater) {
				reset();
			}
			return;
		}

		if (!wasUnderwater) {
			startCooldowns();
			ambienceFadeVolume = 0.0f;
			wasUnderwater = true;
		}

		ambienceTargetVolume = UnderwaterDepth.volumeForDepth(depth);
		updateAmbienceLoop(ctx);

		for (UnderwaterSound.Group group : UnderwaterSound.Group.values()) {
			tickGroup(ctx, group);
		}
	}

	@Override
	public void reset() {
		wasUnderwater = false;
		Arrays.fill(groupCooldowns, 0);
		ambienceFadeVolume = 0.0f;
		ambienceTargetVolume = 0.0f;

		SoundSystemAccess.stop(LOOP_INSTANCE_ID);
	}

	/**
	 * Depth in blocks, where 0 means the head is not in water. The eye block itself counts as the first block; the run
	 * of water above it is counted until the first block that is not water.
	 */
	private static int measureDepth(AmbianceContext ctx) {
		World world = ctx.world();
		int eyeY = ctx.eyeY();
		TilePos pos = new TilePos(ctx.blockX(), eyeY, ctx.blockZ());
		if (!isWater(world, pos)) {
			return 0;
		}
		return 1 + UnderwaterDepth.waterAbove(eyeY, world.getHeightBlocks(), y -> {
			pos.y = y;
			return isWater(world, pos);
		});
	}

	/**
	 * Water is recognised by block identity against the two fluid blocks, not by hardcoded ids, so a reshuffled block
	 * list cannot silently break the measurement. One reused {@link TilePos} keeps the per-block cost to a field write.
	 */
	private static boolean isWater(World world, TilePos pos) {
		Block<?> block = world.getBlockType(pos);
		return block != null && isWaterBlockId(block.id());
	}

	/** Water blocks are the flowing and still fluid blocks registered in {@link Blocks#blocksList}. */
	private static boolean isWaterBlockId(int blockId) {
		if (blockId < 0 || blockId >= Blocks.blocksList.length) {
			return false;
		}
		Block<?> block = Blocks.blocksList[blockId];
		return block == Blocks.FLUID_WATER_FLOWING || block == Blocks.FLUID_WATER_STILL;
	}

	private void startCooldowns() {
		UnderwaterSound.Group[] groups = UnderwaterSound.Group.values();
		for (int index = 0; index < groups.length; index++) {
			groupCooldowns[index] = AmbianceRandom.betweenInclusive(groups[index].minIntervalTicks(), groups[index].maxIntervalTicks());
		}
	}

	private void updateAmbienceLoop(AmbianceContext ctx) {
		// Without a sound system the loop could be started but neither faded nor stopped, so it is not started at all.
		if (!SoundSystemAccess.available()) {
			return;
		}

		boolean playing = SoundSystemAccess.playing(LOOP_INSTANCE_ID);

		if (ambienceTargetVolume <= TARGET_STOP_THRESHOLD) {
			if (playing) {
				ambienceFadeVolume -= FADE_OUT_SPEED;
				if (ambienceFadeVolume <= 0.0f) {
					ambienceFadeVolume = 0.0f;
					SoundSystemAccess.stop(LOOP_INSTANCE_ID);
				} else {
					SoundSystemAccess.setVolume(LOOP_INSTANCE_ID, loopVolume());
				}
			}
			return;
		}

		ambienceFadeVolume = approach(ambienceFadeVolume, ambienceTargetVolume);

		if (playing) {
			SoundSystemAccess.setVolume(LOOP_INSTANCE_ID, loopVolume());
			return;
		}

		if (ambienceFadeVolume <= START_THRESHOLD) {
			return;
		}
		if (!VorbisCheck.isVorbisSoundEvent(LOOP_SOUND_ID)) {
			return;
		}
		SoundEngine soundEngine = ctx.mc().sndManager;
		if (soundEngine == null) {
			return;
		}

		soundEngine.playSoundWithIdAtPos(
			LOOP_SOUND_ID,
			AmbianceOptions.category(SoundCategory.WORLD_SOUNDS),
			(float) ctx.player().x, (float) ctx.player().y, (float) ctx.player().z,
			START_VOLUME, 1.0f, LOOP_INSTANCE_ID
		);
		SoundSystemAccess.setVolume(LOOP_INSTANCE_ID, loopVolume());
	}

	private float approach(float current, float target) {
		if (current < target) {
			return Math.min(current + FADE_IN_SPEED, target);
		}
		if (current > target) {
			return Math.max(current - FADE_OUT_SPEED, target);
		}
		return current;
	}

	private void tickGroup(AmbianceContext ctx, UnderwaterSound.Group group) {
		int index = group.ordinal();
		if (groupCooldowns[index]-- > 0) {
			return;
		}
		if (RANDOM.nextFloat() < group.chance()) {
			playRandomFromGroup(ctx, group);
		}
		groupCooldowns[index] = AmbianceRandom.betweenInclusive(group.minIntervalTicks(), group.maxIntervalTicks());
	}

	private void playRandomFromGroup(AmbianceContext ctx, UnderwaterSound.Group group) {
		UnderwaterSound sound = UnderwaterSound.random(group, RANDOM);
		if (sound == null) {
			return;
		}
		float volume = scaledVolume(sound.baseVolume(), ambienceFadeVolume);
		if (volume <= MIN_AUDIBLE_VOLUME) {
			return;
		}
		SoundEngine soundEngine = ctx.mc().sndManager;
		if (soundEngine == null) {
			return;
		}

		soundEngine.playSoundAt(
			sound.id(),
			AmbianceOptions.category(SoundCategory.WORLD_SOUNDS),
			(float) ctx.player().x, (float) ctx.player().y, (float) ctx.player().z,
			volume, 1.0f
		);
	}

	private float loopVolume() {
		return scaledVolume(LOOP_BASE_VOLUME, ambienceFadeVolume);
	}

	/** The one volume chain every underwater sound goes through: base mix, player option, then depth. */
	private static float scaledVolume(float baseVolume, float depthMultiplier) {
		return baseVolume * AmbianceOptions.volume(AmbianceOptions.UNDERWATER_VOLUME) * depthMultiplier;
	}
}
