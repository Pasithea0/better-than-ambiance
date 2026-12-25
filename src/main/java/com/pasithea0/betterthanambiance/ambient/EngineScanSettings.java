package com.pasithea0.betterthanambiance.ambient;

import java.util.List;

/**
 * The scan numbers the environment scanner needs, lifted out of the engine file so the scanner never sees the whole
 * definition.
 *
 * <p>Immutable and copied on the way out: the scanner can hand this to any thread without a lock.</p>
 */
public record EngineScanSettings(
	int averageHeightScanDistance,
	int averageHeightScanCount,
	int biomeScanDistance,
	int biomeScanCount,
	int airPocketCount,
	List<AirPocketGroup> airPocketGroups,
	int airDistance,
	int airSkyDistance,
	double airSkyWeight,
	double airMin,
	double airMax,
	double skyDistance,
	int skyMinCount,
	int skyMaxCount,
	List<String> biomeTypes,
	String defaultBiomeType
) {
	public EngineScanSettings {
		airPocketGroups = airPocketGroups != null ? List.copyOf(airPocketGroups) : List.of();
		biomeTypes = biomeTypes != null ? List.copyOf(biomeTypes) : List.of("surface");
		defaultBiomeType = defaultBiomeType != null ? defaultBiomeType : "surface";
	}

	/**
	 * One ring of the air pocket scan: positions up to {@code distance} blocks away count {@code weight} times, which
	 * turns a raw block count into a strength where nearby air matters more.
	 */
	public record AirPocketGroup(int distance, int weight) {
	}
}
