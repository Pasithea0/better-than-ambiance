package com.pasithea0.betterthanambiance.ambient.environment;

/**
 * The sky counter arithmetic: how much one sky-seeing position contributes, and how the counter becomes a 0..1 value.
 *
 * <p>Free of Minecraft types so it can be tested without a world.</p>
 */
public final class SkyMath {
	private SkyMath() {
	}

	/**
	 * The contribution of one sky-seeing position at {@code distance} from the eye: {@code skyDistance - distance},
	 * and nothing at all when that would not be positive. Positions closer to the eye therefore speak louder about how
	 * open the place is, and positions outside the scan radius say nothing.
	 */
	public static double contribution(double skyDistance, double distance) {
		double value = skyDistance - distance;
		return value > 0.0 ? value : 0.0;
	}

	/**
	 * Maps a sky counter onto 0..1: 0 at or below {@code minCount}, 1 at or above {@code maxCount}, linear between. An
	 * inverted or empty band turns into a step at {@code minCount}.
	 */
	public static double value(double counter, double minCount, double maxCount) {
		if (maxCount > minCount) {
			double scaled = (counter - minCount) / (maxCount - minCount);
			return clamp01(scaled);
		}
		return counter >= minCount ? 1.0 : 0.0;
	}

	private static double clamp01(double value) {
		if (value <= 0.0) {
			return 0.0;
		}
		return value >= 1.0 ? 1.0 : value;
	}
}
