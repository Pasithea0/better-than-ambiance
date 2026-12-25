package com.pasithea0.betterthanambiance.core;

import net.minecraft.client.Minecraft;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;

/**
 * Everything a layer needs to run one tick: the client, the world it is showing and the player it belongs to.
 */
public record AmbianceContext(Minecraft mc, World world, Player player) {
	/** Vanilla eye offset above the player's feet, in blocks. */
	public static final double EYE_HEIGHT = 1.62;

	public int blockX() {
		return (int) Math.floor(player.x);
	}

	public int blockY() {
		return (int) Math.floor(player.y);
	}

	public int blockZ() {
		return (int) Math.floor(player.z);
	}

	public int eyeY() {
		return (int) Math.floor(player.y + EYE_HEIGHT);
	}
}
