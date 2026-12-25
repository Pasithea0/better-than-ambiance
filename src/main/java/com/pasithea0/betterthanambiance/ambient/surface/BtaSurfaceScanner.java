package com.pasithea0.betterthanambiance.ambient.surface;

import com.pasithea0.betterthanambiance.ambient.block.BlockGroup;
import com.pasithea0.betterthanambiance.core.AmbianceContext;
import net.minecraft.core.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the rained-on blocks of one material near the player.
 *
 * <p>This is the port of {@code RainSurfaceScanner} into the engine: one pass over the columns of a square of
 * {@code radius}, each asking the world for its top solid block exactly once. A column is dropped as soon as its
 * square offset leaves the search sphere, so the world is touched only for columns that can hold a surface within
 * earshot. The block below the surface is then read once and matched against the group the sound asked for.</p>
 *
 * <p>{@code covered} is a property of the player, not of the surface: the scan walks the player's own column from the
 * eye to the sky once and reports whether anything in it belongs to the same group. A sound whose group covers the
 * player uses its muffled files, which is how the old rain layer chose between the open and the muffled variants.</p>
 *
 * <p>Called from the client thread when a {@code surface} sound is due, never every tick. Holds no state.</p>
 */
public final class BtaSurfaceScanner implements SurfaceSource {
	@Override
	public List<Surface> surfaces(AmbianceContext ctx, BlockGroup group, int radius) {
		List<Surface> surfaces = new ArrayList<>();
		if (group == null || radius < 0) {
			return surfaces;
		}

		World world = ctx.world();
		int centreX = ctx.blockX();
		int centreY = ctx.eyeY();
		int centreZ = ctx.blockZ();

		boolean covered = isCovered(world, group, centreX, centreY, centreZ);

		for (int x = centreX - radius; x <= centreX + radius; x++) {
			int dx = x - centreX;
			for (int z = centreZ - radius; z <= centreZ + radius; z++) {
				int dz = z - centreZ;

				// The block below the surface can only be farther away than the column itself, so a column outside the
				// horizontal radius holds nothing and is skipped before the world is touched.
				if (!SurfaceScan.columnInRange(dx, dz, radius)) {
					continue;
				}

				int surfaceY = world.findTopSolidBlock(x, z);
				if (surfaceY <= 0) {
					continue;
				}

				int y = surfaceY - 1;
				if (!SurfaceScan.withinRadius(dx, y - centreY, dz, radius)) {
					continue;
				}

				if (!world.canBlockBeRainedOn(x, surfaceY, z)) {
					continue;
				}

				int blockId = world.getBlockId(x, y, z);
				if (!group.contains(blockId)) {
					continue;
				}

				surfaces.add(new Surface(x, y, z, blockId, covered));
			}
		}

		return surfaces;
	}

	/**
	 * Whether the player's own column, from the eye up to the top solid block, holds a block of this group. Read once
	 * per scan: the answer cannot change between the columns of one pass.
	 */
	private static boolean isCovered(World world, BlockGroup group, int x, int eyeY, int z) {
		int top = world.findTopSolidBlock(x, z);
		if (top <= eyeY) {
			return false;
		}

		int highest = Math.min(top, world.getHeightBlocks() - 1);
		for (int y = eyeY; y <= highest; y++) {
			if (group.contains(world.getBlockId(x, y, z))) {
				return true;
			}
		}

		return false;
	}
}
