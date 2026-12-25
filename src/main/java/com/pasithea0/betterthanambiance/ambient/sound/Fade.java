package com.pasithea0.betterthanambiance.ambient.sound;

/**
 * The per-tick volume fade maths a looping channel uses, with no Minecraft types so it can be tested directly.
 *
 * <p>A fade takes one step of {@code fadeIn} per tick while the target is above the current level, and one step of
 * {@code fadeOut} per tick while it is below. A step that would overshoot snaps to the target instead, so a level
 * always arrives exactly on the target rather than oscillating around it.</p>
 *
 * <p>{@link #AUDIBLE} is the level at or below which a channel is treated as silent: a loop that faded down to it is
 * stopped rather than left running at a volume nobody can hear.</p>
 */
public final class Fade {
	/** A volume at or below this is inaudible, and a loop at this level is stopped. */
	public static final double AUDIBLE = 0.01;

	private Fade() {
	}

	/**
	 * One tick of a fade from {@code current} toward {@code target}.
	 *
	 * <p>Both levels are clamped to 0..1 first, so a data file cannot push a volume outside the mixer's range. A step of
	 * zero means "no fade at all": the level jumps to the target, which is what a definition that sets a zero fade
	 * asks for.</p>
	 */
	public static double advance(double current, double target, double fadeIn, double fadeOut) {
		double goal = DistanceVolume.clamp(target);
		double level = DistanceVolume.clamp(current);

		if (level < goal) {
			return approach(level, goal, fadeIn);
		}
		if (level > goal) {
			return approachDown(level, goal, fadeOut);
		}
		return goal;
	}

	/** True when a volume is louder than the audible threshold. */
	public static boolean audible(double volume) {
		return volume > AUDIBLE;
	}

	private static double approach(double level, double goal, double step) {
		if (!(step > 0.0)) {
			return goal;
		}
		double next = level + step;
		return next < goal ? next : goal;
	}

	private static double approachDown(double level, double goal, double step) {
		if (!(step > 0.0)) {
			return goal;
		}
		double next = level - step;
		return next > goal ? next : goal;
	}
}
