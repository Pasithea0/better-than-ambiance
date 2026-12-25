package com.pasithea0.betterthanambiance.ambient.sound;

/**
 * The distance term of a positional sound's volume, with no Minecraft types so it can be tested directly.
 *
 * <p>A sound played a few blocks away from the ear is quieter than the same sound played at the ear. The falloff is
 * {@code 1 / (1 + distance)}: exactly 1 at zero blocks, a half at one block, a tenth at nine. That is the curve the old
 * rain layer used, and it is the one {@code distance-falloff} names in the engine files.</p>
 */
public final class DistanceVolume {
	public static final double MIN = 0.0;
	public static final double MAX = 1.0;

	private DistanceVolume() {
	}

	/**
	 * The multiplier for a sound played {@code distance} blocks away.
	 *
	 * <p>A zero, negative or unusable distance counts as zero blocks, so a missing position can only ever make a sound
	 * as loud as a sound played at the ear, never louder.</p>
	 */
	public static double falloff(double distance) {
		if (!(distance > 0.0)) {
			return 1.0;
		}
		return 1.0 / (1.0 + distance);
	}

	/** Clamps a volume into the 0..1 range the sound engine accepts, treating an unusable number as silence. */
	public static double clamp(double volume) {
		if (!(volume > MIN)) {
			return MIN;
		}
		return Math.min(volume, MAX);
	}

	/** A volume multiplied by the falloff for a distance, then clamped. */
	public static double at(double volume, double distance) {
		return clamp(volume * falloff(distance));
	}
}
