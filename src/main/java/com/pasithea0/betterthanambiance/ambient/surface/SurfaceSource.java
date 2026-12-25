package com.pasithea0.betterthanambiance.ambient.surface;

import com.pasithea0.betterthanambiance.ambient.block.BlockGroup;
import com.pasithea0.betterthanambiance.core.AmbianceContext;

import java.util.List;

/**
 * Finds rained-on surfaces of one material near the player.
 *
 * <p>Only this scan knows which material a surface is made of, which is why a {@code surface} sound asks for it when it
 * is due rather than every tick.</p>
 */
public interface SurfaceSource {
	List<Surface> surfaces(AmbianceContext ctx, BlockGroup group, int radius);
}
