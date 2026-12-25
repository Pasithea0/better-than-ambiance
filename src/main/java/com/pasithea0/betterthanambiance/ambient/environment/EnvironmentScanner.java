package com.pasithea0.betterthanambiance.ambient.environment;

import com.pasithea0.betterthanambiance.core.AmbianceContext;

/**
 * Builds the {@link Environment} snapshot. Implemented by the world-aware scanner, which is the only part of the engine
 * that reads blocks.
 *
 * <p>A slow tick runs the expensive scans (air pockets, sky, average height, biome samples, block features) and a fast
 * tick refreshes the cheap values (weather, depth, light), reusing the previous snapshot's scan results.</p>
 */
public interface EnvironmentScanner {
	Environment scan(AmbianceContext ctx, Environment previous, boolean slowTick);
}
