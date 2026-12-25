package com.pasithea0.betterthanambiance.ambient.environment;

/**
 * The air pocket arithmetic: the visited weight divided by the normalizer, plus the sky bonus, mapped through
 * {@code air-min} / {@code air-max}.
 *
 * <p>Free of Minecraft types so it can be tested without a world.</p>
 */
public final class AirMath {
	private AirMath() {
	}

	/**
	 * The air ratio of a fill: the weighted count of visited air positions over the weight of every position within
	 * {@code air-distance}. Zero when the normalizer is zero, so an empty band table cannot divide by nothing.
	 */
	public static double ratio(double visitedWeight, double normalizer) {
		if (normalizer <= 0.0) {
			return 0.0;
		}
		return visitedWeight / normalizer;
	}

	/**
	 * The bonus one visited position adds when it can see the sky:
	 * {@code (1 - (distance - airSkyDistance)) * airSkyWeight}, and nothing beyond {@code airSkyDistance}.
	 *
	 * <p>The contribution is therefore at least one weight per position, and grows by one weight for every block the
	 * position sits closer than the cutoff. A cramped cave scores nothing here because none of its positions see the
	 * sky, which is what makes the same filled volume read as air outdoors and as a crack underground.</p>
	 */
	public static double skyBonus(double distance, int airSkyDistance) {
		double value = 1.0 - (distance - (double) airSkyDistance);
		return value > 0.0 ? value : 0.0;
	}

	/** The raw air number: the volume ratio plus everything the sky bonus collected. */
	public static double raw(double ratio, double skyBonus) {
		return ratio + skyBonus;
	}

	/**
	 * Maps a raw air number onto 0..1 through {@code airMin} / {@code airMax}: 0 below the minimum, 1 above the
	 * maximum, linear between. An inverted or empty band turns into a step at the minimum.
	 */
	public static double value(double raw, double airMin, double airMax) {
		if (airMax > airMin) {
			return clamp01((raw - airMin) / (airMax - airMin));
		}
		return raw >= airMin ? 1.0 : 0.0;
	}

	/**
	 * The whole chain in one call: ratio, sky bonus, then the 0..1 mapping. This is what the scanner asks for once per
	 * slow tick.
	 */
	public static double value(double visitedWeight, double normalizer, double skyBonus, double airMin, double airMax) {
		return value(raw(ratio(visitedWeight, normalizer), skyBonus), airMin, airMax);
	}

	private static double clamp01(double value) {
		if (value <= 0.0) {
			return 0.0;
		}
		return value >= 1.0 ? 1.0 : value;
	}
}
