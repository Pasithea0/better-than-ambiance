package com.pasithea0.betterthanambiance.ambient.surface;

/**
 * The geometry of the rain surface search: which columns are near enough to be looked at, and which blocks are close
 * enough to be heard.
 *
 * <p>Free of Minecraft types so the volume can be tested without a world. The search is a sphere around the player's
 * eye, boundary inclusive, like the old {@code RainSearchVolume} it replaces; the difference is the centre, which is
 * the eye rather than the player's feet, so a surface just under the player's feet is measured from where they hear it
 * rather than from where they stand.</p>
 */
public final class SurfaceScan {
	private SurfaceScan() {
	}

	/**
	 * True when a column's horizontal offset is close enough to hold a surface in the search sphere. The column's
	 * top solid block is only looked up when this passes, so the corners of the square never touch the world.
	 */
	public static boolean columnInRange(int dx, int dz, int radius) {
		int reach = Math.max(radius, 0);
		return dx * dx + dz * dz <= reach * reach;
	}

	/**
	 * True when the block at the offset from the eye lies inside the search sphere. A vertical offset can only make
	 * the distance larger, so this is the test that decides whether the block below a column's surface is in earshot.
	 */
	public static boolean withinRadius(int dx, int dy, int dz, int radius) {
		int reach = Math.max(radius, 0);
		return dx * dx + dy * dy + dz * dz <= reach * reach;
	}
}
