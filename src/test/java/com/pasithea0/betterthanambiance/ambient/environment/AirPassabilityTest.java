package com.pasithea0.betterthanambiance.ambient.environment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The breathing rule the flood fill reads off a block's material. A liquid stops the fill so its face can be counted
 * as a block feature; a plant or a torch lets the fill through; rock is a face like any other.
 *
 * <p>The two facts are injected rather than read from a block, so the table runs without a Minecraft class: water and
 * lava both report {@code blocksMotion() == false} and {@code isLiquid() == true}, which is exactly the pair that used
 * to let the fill walk through an ocean.</p>
 */
class AirPassabilityTest {
	/** One row of the table: what the material says, and whether the fill may expand into such a block. */
	private static void assertRow(boolean liquid, boolean blocksMotion, boolean passable, String what) {
		assertEquals(passable, AirPassability.passable(AirPassability.classify(liquid, blocksMotion)), what);
	}

	@Test
	void airAndTheBlocksAPlayerCanStandInAreWalkedThrough() {
		assertTrue(AirPassability.passable(AirPassability.Kind.AIR), "no block at all is the pocket itself");
		assertRow(false, false, true, "tall grass, a flower, a torch or a rail");
		assertEquals(AirPassability.Kind.OPEN, AirPassability.classify(false, false));
	}

	@Test
	void stillAndFlowingWaterStopsTheFill() {
		assertRow(true, false, false, "still water");
		assertRow(true, false, false, "flowing water");
		assertEquals(AirPassability.Kind.LIQUID, AirPassability.classify(true, false));
	}

	@Test
	void lavaStopsTheFillTheSameWayWaterDoes() {
		assertRow(true, false, false, "still lava");
		assertRow(true, false, false, "flowing lava");
	}

	@Test
	void aLiquidIsNeverAWayThroughWhateverItsMotionSays() {
		assertRow(true, true, false, "a liquid that blocks motion");
		assertEquals(AirPassability.Kind.LIQUID, AirPassability.classify(true, true));
	}

	@Test
	void solidRockIsAFaceAndNotAWayThrough() {
		assertRow(false, true, false, "stone");
		assertEquals(AirPassability.Kind.SOLID, AirPassability.classify(false, true));
	}

	@Test
	void onlyAirAndOpenBlocksArePassable() {
		for (AirPassability.Kind kind : AirPassability.Kind.values()) {
			boolean expected = kind == AirPassability.Kind.AIR || kind == AirPassability.Kind.OPEN;
			assertEquals(expected, AirPassability.passable(kind), kind.name());
		}
		assertFalse(AirPassability.passable(null), "a kind that is not there is not a way through");
	}
}
