package com.pasithea0.betterthanambiance.cricket;

import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import com.pasithea0.betterthanambiance.core.AmbianceContext;
import com.pasithea0.betterthanambiance.core.AmbianceLayer;
import com.pasithea0.betterthanambiance.sound.AmbianceSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sound.SoundEngine;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.tag.BlockTags;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.world.World;

/**
 * Cricket background loop when the player stands on a firefly-spawnable block in the dark.
 */
public final class CricketLayer implements AmbianceLayer {
	private static final int MAX_LIGHT_LEVEL = 3;
	private static final int BACKGROUND_COOLDOWN_TICKS = 200;

	private int backgroundCooldown = 0;

	private Minecraft mc;
	private World world;
	private Player player;

	@Override
	public void tick(AmbianceContext ctx) {
		this.mc = ctx.mc();
		this.world = ctx.world();
		this.player = ctx.player();
		tickInternal();
	}

	private void tickInternal() {
		int playerX = (int) Math.floor(player.x);
		int playerY = (int) Math.floor(player.y);
		int playerZ = (int) Math.floor(player.z);

		int blockUnderY = playerY - 1;
		int light = world.getFullBlockLightValue(playerX, playerY, playerZ);
		if (light > MAX_LIGHT_LEVEL) {
			backgroundCooldown = 0;
			return;
		}

		Block blockUnder = world.getBlock(playerX, blockUnderY, playerZ);
		if (blockUnder == null || !blockUnder.hasTag(BlockTags.FIREFLIES_CAN_SPAWN)) {
			return;
		}

		if (backgroundCooldown > 0) {
			backgroundCooldown--;
			return;
		}

		SoundEngine snd = mc.sndManager;
		if (snd != null) {
			float x = (float) player.x;
			float y = (float) player.y;
			float z = (float) player.z;

			float volumeScale = AmbianceOptions.volume(AmbianceOptions.CRICKETS_VOLUME);
			float volume = 0.4f * volumeScale;

			SoundCategory category = AmbianceOptions.category(SoundCategory.ENTITY_SOUNDS);

			snd.playSoundAt(AmbianceSounds.CRICKETS_BACKGROUND,
				category, x, y, z, volume, 1.0f);
		}
		backgroundCooldown = BACKGROUND_COOLDOWN_TICKS;
	}
}
