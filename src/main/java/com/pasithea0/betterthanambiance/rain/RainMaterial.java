package com.pasithea0.betterthanambiance.rain;

import com.pasithea0.betterthanambiance.sound.AmbianceSounds;

/**
 * What a block sounds like when rain hits it, uncovered or shielded by a block of the same family.
 *
 * <p>Pure data: no Minecraft types and no options, so it loads in a plain JVM. The volume options are looked up by
 * {@link #family()}, which folds the thin variants onto the family that owns their settings.</p>
 */
public enum RainMaterial {
	METAL(AmbianceSounds.RAIN_SOUNDS_METAL, AmbianceSounds.RAIN_SOUNDS_METAL_MUFFLED),
	/** Thin metal (bars, mesh, trapdoors): only audible when something shields it. */
	METAL_THIN(null, AmbianceSounds.RAIN_SOUNDS_METAL_THIN),
	GLASS(AmbianceSounds.RAIN_SOUNDS_GLASS, AmbianceSounds.RAIN_SOUNDS_GLASS_MUFFLED),
	FABRIC(AmbianceSounds.RAIN_SOUNDS_FABRIC, AmbianceSounds.RAIN_SOUNDS_FABRIC_MUFFLED),
	/** Thin fabric (paper wall): only audible when something shields it. */
	FABRIC_THIN(null, AmbianceSounds.RAIN_SOUNDS_FABRIC_THIN),
	FOLIAGE(AmbianceSounds.RAIN_SOUNDS_FOLIAGE, AmbianceSounds.RAIN_SOUNDS_FOLIAGE),
	WATER(AmbianceSounds.RAIN_SOUNDS_WATER, AmbianceSounds.RAIN_SOUNDS_WATER),
	LAVA(AmbianceSounds.RAIN_SOUNDS_LAVA, AmbianceSounds.RAIN_SOUNDS_LAVA),
	NOTEBLOCK(AmbianceSounds.RAIN_SOUNDS_NOTEBLOCK, AmbianceSounds.RAIN_SOUNDS_NOTEBLOCK),
	STONE(AmbianceSounds.RAIN_SOUNDS_STONE, AmbianceSounds.RAIN_SOUNDS_STONE_MUFFLED),
	/** Wood is only audible when something shields it. */
	WOOD(null, AmbianceSounds.RAIN_SOUNDS_WOOD_MUFFLED),
	PLASTIC(AmbianceSounds.RAIN_SOUNDS_PLASTIC, AmbianceSounds.RAIN_SOUNDS_PLASTIC);

	private final String uncoveredSound;
	private final String coveredSound;

	RainMaterial(String uncoveredSound, String coveredSound) {
		this.uncoveredSound = uncoveredSound;
		this.coveredSound = coveredSound;
	}

	/** Sound when rain falls straight onto this material, or null when it makes none. */
	public String uncoveredSound() {
		return uncoveredSound;
	}

	/** Sound when a block of the same family shields this material from the sky, or null when it makes none. */
	public String coveredSound() {
		return coveredSound;
	}

	/** Sound for this material in the given state; null means "silent in that state". */
	public String soundFor(boolean covered) {
		return covered ? coveredSound : uncoveredSound;
	}

	/** The material whose volume options this one uses: thin variants report their base family. */
	public RainMaterial family() {
		return switch (this) {
			case METAL_THIN -> METAL;
			case FABRIC_THIN -> FABRIC;
			default -> this;
		};
	}

	/** True when this material has a distinct sound for the shielded state. */
	public boolean hasCoveredVariant() {
		return coveredSound != null && !coveredSound.equals(uncoveredSound);
	}
}
