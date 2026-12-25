package com.pasithea0.betterthanambiance.ambient.environment;

/**
 * What the air pocket flood fill is allowed to walk through, kept free of Minecraft types so the rule can be tested
 * without a world.
 *
 * <p>The fill is looking for the hollow a player could breathe in. Air passes, and so does anything that neither
 * blocks motion nor holds a liquid: tall grass, flowers, torches, rails. A liquid does not pass. Water and lava never
 * block motion, so a motion test alone would walk straight through an ocean; stopping at the liquid face is what
 * keeps the fill measuring the pocket the player is in, and it is also what turns the liquid into a frontier block
 * the block features can count.</p>
 */
public final class AirPassability {
	private AirPassability() {
	}

	/** How a block reads to the fill, from the two material facts Minecraft exposes about it. */
	public enum Kind {
		/** No block at all. */
		AIR,
		/** A block that neither blocks motion nor holds a liquid: tall grass, flowers, torches, rails. */
		OPEN,
		/** A liquid, still or flowing: water, lava, acid. Swum through, but not breathed. */
		LIQUID,
		/** Anything that blocks motion. */
		SOLID
	}

	/**
	 * Classifies a block by whether it holds a liquid and whether it blocks motion. The liquid test wins over the
	 * motion test, because water and lava both report that they do not block motion.
	 */
	public static Kind classify(boolean liquid, boolean blocksMotion) {
		if (liquid) {
			return Kind.LIQUID;
		}
		return blocksMotion ? Kind.SOLID : Kind.OPEN;
	}

	/**
	 * Whether the fill may expand into this kind of block: only the ones a player could breathe in. A liquid is a
	 * face to stop at and count, never a way through.
	 */
	public static boolean passable(Kind kind) {
		return kind == Kind.AIR || kind == Kind.OPEN;
	}
}
