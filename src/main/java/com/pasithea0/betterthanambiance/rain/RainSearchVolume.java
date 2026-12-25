package com.pasithea0.betterthanambiance.rain;

/**
 * The block volume around the player that rain surfaces are searched in: a sphere, boundary inclusive.
 *
 * <p>Pure arithmetic and no Minecraft types, so the search volume can be tested without a world.</p>
 */
public final class RainSearchVolume {
	/** Radius of the search sphere, in blocks, around the player. */
	public static final int RADIUS = 6;

	private RainSearchVolume() {
	}

	/** True when the offset from the centre of the volume lies inside the sphere. */
	public static boolean contains(int dx, int dy, int dz) {
		return dx * dx + dy * dy + dz * dz <= RADIUS * RADIUS;
	}
}
