package com.pasithea0.betterthanambiance.ambient.environment;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One immutable snapshot of everything the engine reads from the world.
 *
 * <p>Conditions are evaluated against this and nothing else, so they can be unit tested without a world. The scanner
 * builds it; the sound layer never touches the world to decide anything.</p>
 *
 * <p>The component order is the contract the scanner and the conditions share. {@code biomeVolumes} holds one volume
 * per biome the scan found around the player, keyed by biome registry key, and {@code features} holds the scanned
 * strength of each blockgroup feature keyed by blockgroup name.</p>
 */
public record Environment(
	int dimensionId,
	long worldTime,
	boolean night,
	boolean raining,
	boolean snowing,
	boolean storming,
	double weatherIntensity,
	int underwater,
	int absoluteHeight,
	double averageHeight,
	double relativeHeight,
	double relativeMinHeight,
	double relativeMaxHeight,
	int fullLight,
	int blockLight,
	int skyLight,
	double temperature,
	double air,
	double sky,
	/** True when a solid roof sits just above the eye, which is what makes an indoor place read as indoor. */
	boolean roofed,
	/** The season id from the world's season manager: spring, summer, fall, winter, or none for a world without seasons. */
	String season,
	/** The category of the dominant scanned biome. */
	String biomeCategory,
	String biomeType,
	int standingOnBlockId,
	Map<String, Double> biomeVolumes,
	Map<String, Double> features
) {
	public Environment {
		biomeType = biomeType != null ? biomeType : "surface";
		season = season != null ? season : "none";
		biomeCategory = biomeCategory != null ? biomeCategory : "other";
		biomeVolumes = immutable(biomeVolumes);
		features = immutable(features);
	}

	private static Map<String, Double> immutable(Map<String, Double> source) {
		if (source == null || source.isEmpty()) {
			return Map.of();
		}
		Map<String, Double> copy = new LinkedHashMap<>(source);
		return Collections.unmodifiableMap(copy);
	}

	/** The scanned volume of one blockgroup feature; 0 when the scan found none. */
	public double feature(String group) {
		Double value = features.get(group);
		return value != null ? value : 0.0;
	}

	public static Builder builder() {
		return new Builder();
	}

	/**
	 * Mutable builder for {@link Environment}. Every setter returns the builder, every component defaults to 0, false
	 * or an empty map, and the biome type defaults to {@code surface}.
	 */
	public static final class Builder {
		private int dimensionId;
		private long worldTime;
		private boolean night;
		private boolean raining;
		private boolean snowing;
		private boolean storming;
		private double weatherIntensity;
		private int underwater;
		private int absoluteHeight;
		private double averageHeight;
		private double relativeHeight;
		private double relativeMinHeight;
		private double relativeMaxHeight;
		private int fullLight;
		private int blockLight;
		private int skyLight;
		private double temperature;
		private double air;
		private double sky;
		private boolean roofed;
		private String season = "none";
		private String biomeCategory = "other";
		private String biomeType = "surface";
		private int standingOnBlockId;
		private Map<String, Double> biomeVolumes = Map.of();
		private Map<String, Double> features = Map.of();

		private Builder() {
		}

		public Builder dimensionId(int value) {
			this.dimensionId = value;
			return this;
		}

		public Builder worldTime(long value) {
			this.worldTime = value;
			return this;
		}

		public Builder night(boolean value) {
			this.night = value;
			return this;
		}

		public Builder raining(boolean value) {
			this.raining = value;
			return this;
		}

		public Builder snowing(boolean value) {
			this.snowing = value;
			return this;
		}

		public Builder storming(boolean value) {
			this.storming = value;
			return this;
		}

		public Builder weatherIntensity(double value) {
			this.weatherIntensity = value;
			return this;
		}

		public Builder underwater(int value) {
			this.underwater = value;
			return this;
		}

		public Builder absoluteHeight(int value) {
			this.absoluteHeight = value;
			return this;
		}

		public Builder averageHeight(double value) {
			this.averageHeight = value;
			return this;
		}

		public Builder relativeHeight(double value) {
			this.relativeHeight = value;
			return this;
		}

		public Builder relativeMinHeight(double value) {
			this.relativeMinHeight = value;
			return this;
		}

		public Builder relativeMaxHeight(double value) {
			this.relativeMaxHeight = value;
			return this;
		}

		public Builder fullLight(int value) {
			this.fullLight = value;
			return this;
		}

		public Builder blockLight(int value) {
			this.blockLight = value;
			return this;
		}

		public Builder skyLight(int value) {
			this.skyLight = value;
			return this;
		}

		public Builder temperature(double value) {
			this.temperature = value;
			return this;
		}

		public Builder air(double value) {
			this.air = value;
			return this;
		}

		public Builder sky(double value) {
			this.sky = value;
			return this;
		}

		public Builder roofed(boolean value) {
			this.roofed = value;
			return this;
		}

		public Builder season(String value) {
			this.season = value;
			return this;
		}

		public Builder biomeCategory(String value) {
			this.biomeCategory = value;
			return this;
		}

		public Builder biomeType(String value) {
			this.biomeType = value;
			return this;
		}

		public Builder standingOnBlockId(int value) {
			this.standingOnBlockId = value;
			return this;
		}

		public Builder biomeVolumes(Map<String, Double> value) {
			this.biomeVolumes = value;
			return this;
		}

		public Builder features(Map<String, Double> value) {
			this.features = value;
			return this;
		}

		/** Adds or replaces one biome volume, for tests that only care about a single biome. */
		public Builder biomeVolume(String key, double volume) {
			Map<String, Double> updated = new LinkedHashMap<>(biomeVolumes);
			updated.put(key, volume);
			this.biomeVolumes = updated;
			return this;
		}

		/** Adds or replaces one feature strength, for tests that only care about a single feature. */
		public Builder feature(String group, double strength) {
			Map<String, Double> updated = new LinkedHashMap<>(features);
			updated.put(group, strength);
			this.features = updated;
			return this;
		}

		public Environment build() {
			return new Environment(dimensionId, worldTime, night, raining, snowing, storming, weatherIntensity,
				underwater, absoluteHeight, averageHeight, relativeHeight, relativeMinHeight, relativeMaxHeight,
				fullLight, blockLight, skyLight, temperature, air, sky, roofed, season, biomeCategory, biomeType,
				standingOnBlockId, biomeVolumes, features);
		}
	}
}
