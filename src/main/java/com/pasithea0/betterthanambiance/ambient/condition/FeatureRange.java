package com.pasithea0.betterthanambiance.ambient.condition;

/**
 * A range applied to the strength of one blockgroup feature, as written in a condition:
 * {@code { "group": "water", "min": 0.05 }}.
 *
 * <p>The group name is resolved to a blockgroup when the condition is initialised; the class keeps the raw name so the
 * data files stay readable.</p>
 */
public class FeatureRange {
	/** Name of the blockgroup whose scanned strength this range applies to. */
	public String group;
	public Double min;
	public Double max;
	public Double fade;

	public FeatureRange() {
	}

	public FeatureRange(String group, Double min, Double max, Double fade) {
		this.group = group;
		this.min = min;
		this.max = max;
		this.fade = fade;
	}

	public String group() {
		return group;
	}

	/** The same bounds as a plain range, for evaluation. */
	public Range asRange() {
		return new Range(min, max, fade);
	}
}
