package com.pasithea0.betterthanambiance.ambient.condition;

/**
 * A permitted span of a world value, as written in the engine files: {@code { "min": n, "max": n, "fade": n }}.
 *
 * <p>A missing bound is unbounded, so {@code { "max": 3 }} means "three or less" and {@code { "min": 0.1 }} means
 * "at least a tenth". Inside the span the value is fully accepted (1.0). Outside it the value falls linearly to 0
 * across {@code fade} units, and is 0 further out. Without a {@code fade} the edge is a hard cut. The result never
 * leaves 0..1, so a range can be multiplied into a condition chain directly.</p>
 *
 * <p>{@code ramp} inverts that inside behaviour: instead of "1 inside, 0 outside", the span becomes a linear ramp
 * from 0 at {@code min} to 1 at {@code max}. This is how a value that should get louder with distance is written,
 * such as underwater depth ({@code {"min": 5, "max": 20, "ramp": true}}).</p>
 */
public class Range {
	/** Lower bound, inclusive. Null means unbounded below. */
	public Double min;
	/** Upper bound, inclusive. Null means unbounded above. */
	public Double max;
	/** Width of the linear ramp outside a bound, in the units of the value. Null or 0 means a hard cut. */
	public Double fade;
	/** When true, the span is a ramp from 0 at min to 1 at max instead of a fully accepted interval. */
	public Boolean ramp;

	public Range() {
	}

	public Range(Double min, Double max, Double fade) {
		this.min = min;
		this.max = max;
		this.fade = fade;
	}

	public Range(Double min, Double max, Double fade, Boolean ramp) {
		this.min = min;
		this.max = max;
		this.fade = fade;
		this.ramp = ramp;
	}

	/** How much of the value is accepted: 1 inside the span, ramping to 0 outside it. */
	public double value(double v) {
		if (Boolean.TRUE.equals(ramp)) {
			return rampValue(v);
		}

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

	/** Linear 0..1 across [min, max]; a missing bound or an empty span makes the range a step at the upper bound. */
	private double rampValue(double v) {
		if (min == null || max == null || max <= min) {
			return max != null && v >= max ? 1.0 : 0.0;
		}
		double scaled = (v - min) / (max - min);
		if (scaled <= 0.0) {
			return 0.0;
		}
		return Math.min(scaled, 1.0);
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
