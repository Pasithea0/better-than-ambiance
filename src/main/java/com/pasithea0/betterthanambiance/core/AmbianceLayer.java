package com.pasithea0.betterthanambiance.core;

/**
 * One source of ambience. Layers are ticked once per client tick from {@link AmbianceTicker}.
 */
public interface AmbianceLayer {
	void tick(AmbianceContext ctx);

	/**
	 * Drops any pending state. Called when the game is paused, when there is no world or player, and when the
	 * world changes.
	 */
	default void reset() {
	}
}
