package com.pasithea0.betterthanambiance.ambient.surface;

/**
 * One rained-on block face: where it is, what it is made of, and whether something covers it.
 *
 * <p>{@code covered} says the block is sheltered from the sky by the block above it, which selects a sound's muffled
 * files instead of its open ones.</p>
 */
public record Surface(int x, int y, int z, int blockId, boolean covered) {
}
