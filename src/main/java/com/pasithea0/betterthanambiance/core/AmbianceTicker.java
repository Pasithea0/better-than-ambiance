package com.pasithea0.betterthanambiance.core;

import com.pasithea0.betterthanambiance.cricket.CricketLayer;
import com.pasithea0.betterthanambiance.rain.RainLayer;
import com.pasithea0.betterthanambiance.thunder.ThunderLayer;
import com.pasithea0.betterthanambiance.underwater.UnderwaterLayer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.world.World;

import java.util.List;

/**
 * Ticks every ambience layer, in a fixed order, once per client tick.
 */
public final class AmbianceTicker {
	private static final List<AmbianceLayer> LAYERS = List.of(
		new RainLayer(),
		new UnderwaterLayer(),
		new ThunderLayer(),
		new CricketLayer()
	);

	private static World lastWorld;

	private AmbianceTicker() {
	}

	public static void tick(Minecraft mc) {
		if (mc == null || mc.currentWorld == null || mc.thePlayer == null) {
			resetAll();
			return;
		}

		if (mc.isGamePaused) {
			resetAll();
			return;
		}

		World world = mc.currentWorld;
		if (world != lastWorld) {
			resetAll();
			lastWorld = world;
		}

		AmbianceContext ctx = new AmbianceContext(mc, world, mc.thePlayer);
		for (AmbianceLayer layer : LAYERS) {
			layer.tick(ctx);
		}
	}

	private static void resetAll() {
		for (AmbianceLayer layer : LAYERS) {
			layer.reset();
		}
	}
}
