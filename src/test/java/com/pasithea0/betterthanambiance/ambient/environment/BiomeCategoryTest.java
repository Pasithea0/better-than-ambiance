package com.pasithea0.betterthanambiance.ambient.environment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The category decides which animals a biome gets, so a mis-mapped key puts rainforest birds in a sand sea. These are
 * the real registry keys BTA 8.0.1 ships.
 */
class BiomeCategoryTest {
	@Test
	void overworldBiomesLandInTheRightCategory() {
		assertEquals(BiomeCategory.JUNGLE, BiomeCategory.fromKey("minecraft:overworld.rainforest"));
		assertEquals(BiomeCategory.JUNGLE, BiomeCategory.fromKey("minecraft:overworld.legacy_rainforest"));
		assertEquals(BiomeCategory.DESERT, BiomeCategory.fromKey("minecraft:overworld.desert"));
		assertEquals(BiomeCategory.DESERT, BiomeCategory.fromKey("minecraft:overworld.legacy_desert"));
		assertEquals(BiomeCategory.FOREST, BiomeCategory.fromKey("minecraft:overworld.forest"));
		assertEquals(BiomeCategory.FOREST, BiomeCategory.fromKey("minecraft:overworld.birch_forest"));
		assertEquals(BiomeCategory.FOREST, BiomeCategory.fromKey("minecraft:overworld.seasonal_forest"));
		assertEquals(BiomeCategory.SWAMP, BiomeCategory.fromKey("minecraft:overworld.swampland_muddy"));
		assertEquals(BiomeCategory.TAIGA, BiomeCategory.fromKey("minecraft:overworld.taiga"));
		assertEquals(BiomeCategory.TAIGA, BiomeCategory.fromKey("minecraft:overworld.boreal_forest"));
		assertEquals(BiomeCategory.SNOW, BiomeCategory.fromKey("minecraft:overworld.tundra"));
		assertEquals(BiomeCategory.SNOW, BiomeCategory.fromKey("minecraft:overworld.glacier"));
		assertEquals(BiomeCategory.PLAINS, BiomeCategory.fromKey("minecraft:overworld.plains"));
		assertEquals(BiomeCategory.PLAINS, BiomeCategory.fromKey("minecraft:overworld.grasslands"));
		assertEquals(BiomeCategory.PLAINS, BiomeCategory.fromKey("minecraft:overworld.meadow"));
		assertEquals(BiomeCategory.SAVANNA, BiomeCategory.fromKey("minecraft:overworld.savanna"));
		assertEquals(BiomeCategory.SAVANNA, BiomeCategory.fromKey("minecraft:overworld.outback"));
	}

	@Test
	void theNetherWinsOverItsFakeDesert() {
		assertEquals(BiomeCategory.NETHER, BiomeCategory.fromKey("minecraft:nether.old_world_desert"));
		assertEquals(BiomeCategory.NETHER, BiomeCategory.fromKey("minecraft:nether.volcanic_islands"));
	}

	@Test
	void unknownAndMissingKeysAreOther() {
		assertEquals(BiomeCategory.OTHER, BiomeCategory.fromKey(null));
		assertEquals(BiomeCategory.OTHER, BiomeCategory.fromKey(""));
		assertEquals(BiomeCategory.OTHER, BiomeCategory.fromKey("someothermod:sky_islands"));
	}
}
