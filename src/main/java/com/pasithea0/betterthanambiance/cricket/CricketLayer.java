package com.pasithea0.betterthanambiance.cricket;

import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import com.pasithea0.betterthanambiance.core.AmbianceContext;
import com.pasithea0.betterthanambiance.core.AmbianceLayer;
import com.pasithea0.betterthanambiance.sound.AmbianceSounds;
import net.minecraft.client.sound.SoundEngine;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.tag.BlockTags;
import net.minecraft.core.sound.SoundCategory;

/**
 * Cricket background loop when the player stands on a firefly-spawnable block in the dark.
 */
public final class CricketLayer implements AmbianceLayer {
	private static final int MAX_LIGHT_LEVEL = 3;
	private static final int BACKGROUND_COOLDOWN_TICKS = 200;
	private static final float BASE_VOLUME = 0.4f;

	private int backgroundCooldown = 0;

	@Override
	public void tick(AmbianceContext ctx) {
		int light = ctx.world().getFullBlockLightValue(ctx.blockX(), ctx.blockY(), ctx.blockZ());
		if (light > MAX_LIGHT_LEVEL) {
			backgroundCooldown = 0;
			return;
		}

		Block<?> blockUnder = ctx.world().getBlock(ctx.blockX(), ctx.blockY() - 1, ctx.blockZ());
		if (blockUnder == null || !blockUnder.hasTag(BlockTags.FIREFLIES_CAN_SPAWN)) {
			return;
		}

		if (backgroundCooldown > 0) {
			backgroundCooldown--;
			return;
		}

		SoundEngine snd = ctx.mc().sndManager;
		if (snd != null) {
			float x = (float) ctx.player().x;
			float y = (float) ctx.player().y;
			float z = (float) ctx.player().z;

			float volume = BASE_VOLUME * AmbianceOptions.volume(AmbianceOptions.CRICKETS_VOLUME);
			SoundCategory category = AmbianceOptions.category(SoundCategory.ENTITY_SOUNDS);

			snd.playSoundAt(AmbianceSounds.CRICKETS_BACKGROUND, category, x, y, z, volume, 1.0f);
		}
		backgroundCooldown = BACKGROUND_COOLDOWN_TICKS;
	}
}
