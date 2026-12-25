package com.pasithea0.betterthanambiance.ambient.condition;

/**
 * A permitted span of a world value, as written in the engine files: {@code { "min": n, "max": n, "fade": n }}.
 *
 * <p>A missing bound is unbounded, so {@code { "max": 3 }} means "three or less" and {@code { "min": 0.1 }} means
 * "at least a tenth". Inside the span the value is fully accepted (1.0). Outside it the value falls linearly to 0
 * across {@code fade} units, and is 0 further out. Without a {@code fade} the edge is a hard cut. The result never
 * leaves 0..1, so a range can be multiplied into a condition chain directly.</p>
 */
public class Range {
	/** Lower bound, inclusive. Null means unbounded below. */
	public Double min;
	/** Upper bound, inclusive. Null means unbounded above. */
	public Double max;
	/** Width of the linear ramp outside a bound, in the units of the value. Null or 0 means a hard cut. */
	public Double fade;

	public Range() {
	}

	public Range(Double min, Double max, Double fade) {
		this.min = min;
		this.max = max;
		this.fade = fade;
	}

	/** How much of the value is accepted: 1 inside the span, ramping to 0 outside it. */
	public double value(double v) {
		double accepted = 1.0;

		if (min != null && v < min) {
			accepted = Math.min(accepted, ramp(min - v));
		}
		if (max != null && v > max) {
			accepted = Math.min(accepted, ramp(v - max));
		}

		if (accepted < 0.0) {
			return 0.0;
		}
		return Math.min(accepted, 1.0);
	}

	/** True when both bounds are absent, so every value is accepted. */
	public boolean isUnbounded() {
		return min == null && max == null;
	}

	private double ramp(double outside) {
		if (fade == null || fade <= 0.0) {
			return 0.0;
		}
		return Math.max(0.0, 1.0 - outside / fade);
	}
}
