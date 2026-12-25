package com.pasithea0.betterthanambiance.rain;

import net.minecraft.core.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the blocks around the player that rain is currently hitting.
 *
 * <p>One pass over the columns in range: each column asks the world for its top solid block exactly once, then the block
 * just below that surface is mapped to a {@link RainMaterial}. Columns whose square horizontal distance already exceeds
 * the search sphere are skipped before the world is touched at all.</p>
 */
public final class RainSurfaceScanner {
	private RainSurfaceScanner() {
	}

	/** A block rain is hitting, and what it sounds like. */
	public record Surface(RainMaterial material, int x, int y, int z) {
	}

	/**
	 * All rained-on surfaces within {@link RainSearchVolume#RADIUS} of the given block position, at most one per column.
	 */
	public static List<Surface> scan(World world, int centerX, int centerY, int centerZ) {
		List<Surface> surfaces = new ArrayList<>();

		for (int x = centerX - RainSearchVolume.RADIUS; x <= centerX + RainSearchVolume.RADIUS; x++) {
			int dx = x - centerX;
			for (int z = centerZ - RainSearchVolume.RADIUS; z <= centerZ + RainSearchVolume.RADIUS; z++) {
				int dz = z - centerZ;

				// The vertical offset can only make the distance larger, so a column outside the sphere holds nothing.
				if (dx * dx + dz * dz > RainSearchVolume.RADIUS * RainSearchVolume.RADIUS) {
					continue;
				}

				int surfaceY = world.findTopSolidBlock(x, z);
				if (surfaceY <= 0) {
					continue;
				}

				int y = surfaceY - 1;
				if (!RainSearchVolume.contains(dx, y - centerY, dz)) {
					continue;
				}

				if (!world.canBlockBeRainedOn(x, surfaceY, z)) {
					continue;
				}

				RainMaterial material = BlockRainMaterials.materialOf(world.getBlockId(x, y, z));
				if (material != null) {
					surfaces.add(new Surface(material, x, y, z));
				}
			}
		}

		return surfaces;
	}
}
