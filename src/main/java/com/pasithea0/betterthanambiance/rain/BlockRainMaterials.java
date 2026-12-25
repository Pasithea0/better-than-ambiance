package com.pasithea0.betterthanambiance.rain;

import com.pasithea0.betterthanambiance.BetterThanAmbiance;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;

import java.util.HashMap;
import java.util.Map;

/**
 * Which blocks sound like which {@link RainMaterial}.
 *
 * <p>Keyed by block instance rather than by block id: ids are only used to find the block, never to recognise it, so a
 * block keeps its material even if a future version renumbers it. Every entry carries the id the table used when it was
 * written; a mismatch is logged and the entry dropped instead of mis-sounding a block.</p>
 */
public final class BlockRainMaterials {
	private BlockRainMaterials() {
	}

	/** Rain material of the block with this id, or null when it makes no rain sound. */
	public static RainMaterial materialOf(int blockId) {
		if (blockId <= 0 || blockId >= Blocks.blocksList.length) {
			return null;
		}
		Block<?> block = Blocks.blocksList[blockId];
		if (block == null) {
			return null;
		}
		return Holder.MATERIALS.get(block);
	}

	private static final class Holder {
		private static final Map<Block<?>, RainMaterial> MATERIALS = build();
	}

	private static Map<Block<?>, RainMaterial> build() {
		Map<Block<?>, RainMaterial> materials = new HashMap<>();

		// Metal: block of iron, gold, steel.
		put(materials, RainMaterial.METAL, 431, Blocks.BLOCK_IRON);
		put(materials, RainMaterial.METAL, 432, Blocks.BLOCK_GOLD);
		put(materials, RainMaterial.METAL, 437, Blocks.BLOCK_STEEL);

		// Glass: ice, glass, tinted glass, reinforced glass.
		put(materials, RainMaterial.GLASS, 730, Blocks.ICE);
		put(materials, RainMaterial.GLASS, 190, Blocks.GLASS);
		put(materials, RainMaterial.GLASS, 191, Blocks.GLASS_TINTED);
		put(materials, RainMaterial.GLASS, 192, Blocks.GLASS_STEEL);

		// Fabric: wool, the four lamps, paper wall.
		put(materials, RainMaterial.FABRIC, 110, Blocks.WOOL);
		put(materials, RainMaterial.FABRIC, 850, Blocks.LAMP_IDLE);
		put(materials, RainMaterial.FABRIC, 851, Blocks.LAMP_ACTIVE);
		put(materials, RainMaterial.FABRIC, 852, Blocks.LAMP_INVERTED_IDLE);
		put(materials, RainMaterial.FABRIC, 853, Blocks.LAMP_INVERTED_ACTIVE);
		put(materials, RainMaterial.FABRIC, 910, Blocks.PAPER_WALL);

		// Foliage: oak, retro, pine, birch, cherry, eucalyptus, shrub, flowering cherry, cacao, thorn, palm leaves.
		put(materials, RainMaterial.FOLIAGE, 290, Blocks.LEAVES_OAK);
		put(materials, RainMaterial.FOLIAGE, 291, Blocks.LEAVES_OAK_RETRO);
		put(materials, RainMaterial.FOLIAGE, 292, Blocks.LEAVES_PINE);
		put(materials, RainMaterial.FOLIAGE, 293, Blocks.LEAVES_BIRCH);
		put(materials, RainMaterial.FOLIAGE, 294, Blocks.LEAVES_CHERRY);
		put(materials, RainMaterial.FOLIAGE, 295, Blocks.LEAVES_EUCALYPTUS);
		put(materials, RainMaterial.FOLIAGE, 296, Blocks.LEAVES_SHRUB);
		put(materials, RainMaterial.FOLIAGE, 297, Blocks.LEAVES_CHERRY_FLOWERING);
		put(materials, RainMaterial.FOLIAGE, 298, Blocks.LEAVES_CACAO);
		put(materials, RainMaterial.FOLIAGE, 299, Blocks.LEAVES_THORN);
		put(materials, RainMaterial.FOLIAGE, 300, Blocks.LEAVES_PALM);

		// Water: flowing, still.
		put(materials, RainMaterial.WATER, 270, Blocks.FLUID_WATER_FLOWING);
		put(materials, RainMaterial.WATER, 271, Blocks.FLUID_WATER_STILL);

		// Lava: flowing, still, magma, the netherrack cobbles, nether coal ore, block of nether coal, wet pumice.
		put(materials, RainMaterial.LAVA, 272, Blocks.FLUID_LAVA_FLOWING);
		put(materials, RainMaterial.LAVA, 273, Blocks.FLUID_LAVA_STILL);
		put(materials, RainMaterial.LAVA, 801, Blocks.MAGMA);
		// The block the table used to call "igneous cobbled netherrack" is plain cobbled netherrack in BTA 8,
		// and the old id 801 now belongs to magma. 800 is the block this entry was always meant to name.
		put(materials, RainMaterial.LAVA, 800, Blocks.COBBLE_NETHERRACK);
		put(materials, RainMaterial.LAVA, 802, Blocks.COBBLE_NETHERRACK_CRYSTALLINE);
		put(materials, RainMaterial.LAVA, 420, Blocks.ORE_NETHERCOAL_NETHERRACK);
		put(materials, RainMaterial.LAVA, 436, Blocks.BLOCK_NETHER_COAL);
		put(materials, RainMaterial.LAVA, 233, Blocks.PUMICE_WET);

		put(materials, RainMaterial.NOTEBLOCK, 530, Blocks.NOTEBLOCK);

		// Wood: plank, painted wood, wooden slab, wooden stairs, the eight logs.
		put(materials, RainMaterial.WOOD, 50, Blocks.PLANKS_OAK);
		put(materials, RainMaterial.WOOD, 51, Blocks.PLANKS_OAK_PAINTED);
		put(materials, RainMaterial.WOOD, 140, Blocks.SLAB_PLANKS_OAK);
		put(materials, RainMaterial.WOOD, 160, Blocks.STAIRS_PLANKS_OAK);
		put(materials, RainMaterial.WOOD, 280, Blocks.LOG_OAK);
		put(materials, RainMaterial.WOOD, 281, Blocks.LOG_PINE);
		put(materials, RainMaterial.WOOD, 282, Blocks.LOG_BIRCH);
		put(materials, RainMaterial.WOOD, 283, Blocks.LOG_CHERRY);
		put(materials, RainMaterial.WOOD, 284, Blocks.LOG_EUCALYPTUS);
		put(materials, RainMaterial.WOOD, 285, Blocks.LOG_OAK_MOSSY);
		put(materials, RainMaterial.WOOD, 286, Blocks.LOG_THORN);
		put(materials, RainMaterial.WOOD, 287, Blocks.LOG_PALM);

		// Stone: cobblestone, mossy cobblestone, cobbled basalt, cobbled limestone, cobbled granite.
		put(materials, RainMaterial.STONE, 10, Blocks.COBBLE_STONE);
		put(materials, RainMaterial.STONE, 11, Blocks.COBBLE_STONE_MOSSY);
		put(materials, RainMaterial.STONE, 12, Blocks.COBBLE_BASALT);
		put(materials, RainMaterial.STONE, 13, Blocks.COBBLE_LIMESTONE);
		put(materials, RainMaterial.STONE, 14, Blocks.COBBLE_GRANITE);

		// Plastic, thin metal and thin fabric have no blocks yet.
		return Map.copyOf(materials);
	}

	private static void put(Map<Block<?>, RainMaterial> materials, RainMaterial material, int legacyId, Block<?> block) {
		if (block == null) {
			return;
		}
		if (block.id() != legacyId) {
			BetterThanAmbiance.LOGGER.warn(
				"Rain material for block id {} is now id {}; dropping it", legacyId, block.id());
			return;
		}
		materials.put(block, material);
	}
}
