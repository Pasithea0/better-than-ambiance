package com.pasithea0.betterthanambiance.ambient.condition;

/**
 * The volume a condition chain yields, always inside 0..1.
 */
public record Selection(double volume) {
	public Selection {
		if (!(volume > 0.0)) {
			volume = 0.0;
		} else if (volume > 1.0) {
			volume = 1.0;
		}
	}

	public static Selection of(double volume) {
		return new Selection(volume);
	}
}
