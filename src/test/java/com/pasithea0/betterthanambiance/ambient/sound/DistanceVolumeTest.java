package com.pasithea0.betterthanambiance.ambient.sound;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DistanceVolumeTest {
	private static final double EPSILON = 1.0e-9;

	@Test
	void aSoundAtTheEarKeepsItsFullVolume() {
		assertEquals(1.0, DistanceVolume.falloff(0.0), EPSILON);
	}

	@Test
	void theFalloffIsOneOverOnePlusTheDistance() {
		assertEquals(0.5, DistanceVolume.falloff(1.0), EPSILON);
		assertEquals(1.0 / 3.0, DistanceVolume.falloff(2.0), EPSILON);
		assertEquals(0.1, DistanceVolume.falloff(9.0), EPSILON);
	}

	@Test
	void aLongerDistanceIsAlwaysQuieter() {
		double previous = DistanceVolume.falloff(0.0);
		for (double distance = 1.0; distance <= 64.0; distance += 1.0) {
			double next = DistanceVolume.falloff(distance);
			assertTrue(next < previous, "distance " + distance);
			previous = next;
		}
	}

	@Test
	void anUnusableDistanceCountsAsAtTheEar() {
		assertEquals(1.0, DistanceVolume.falloff(-4.0), EPSILON);
		assertEquals(1.0, DistanceVolume.falloff(Double.NaN), EPSILON);
	}

	@Test
	void clampingKeepsAVolumeInsideTheMixerRange() {
		assertEquals(0.0, DistanceVolume.clamp(-0.5), EPSILON);
		assertEquals(0.35, DistanceVolume.clamp(0.35), EPSILON);
		assertEquals(1.0, DistanceVolume.clamp(1.5), EPSILON);
		assertEquals(0.0, DistanceVolume.clamp(Double.NaN), EPSILON);
	}

	@Test
	void atMultipliesThenClamps() {
		assertEquals(0.6, DistanceVolume.at(0.6, 0.0), EPSILON);
		assertEquals(0.2, DistanceVolume.at(0.6, 2.0), EPSILON);
		assertEquals(1.0, DistanceVolume.at(4.0, 0.0), EPSILON);
	}
}
