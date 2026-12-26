package com.pasithea0.betterthanambiance.ambient.environment;

import java.util.Locale;

/**
 * Season ids as the data files name them.
 *
 * <p>BTA reports a season id with the dimension in front, {@code overworld.fall}, and ships variants such as
 * {@code overworld.winter_endless} and {@code overworld.hell}. A region should say {@code seasons: ["fall"]} and not
 * carry that vocabulary around, so the id is reduced to the plain season word here, once.</p>
 */
public final class SeasonNames {
	/** A world without seasons, or a dimension whose season means nothing. */
	public static final String NONE = "none";

	private SeasonNames() {
	}

	/** Reduces a season id such as {@code overworld.fall} to {@code fall}; unknown ids become {@link #NONE}. */
	public static String normalize(String id) {
		if (id == null || id.isEmpty()) {
			return NONE;
		}
		String lower = id.toLowerCase(Locale.ROOT);
		if (lower.contains("winter")) {
			return "winter";
		}
		if (lower.contains("summer")) {
			return "summer";
		}
		if (lower.contains("spring")) {
			return "spring";
		}
		if (lower.contains("fall") || lower.contains("autumn")) {
			return "fall";
		}
		return NONE;
	}
}
