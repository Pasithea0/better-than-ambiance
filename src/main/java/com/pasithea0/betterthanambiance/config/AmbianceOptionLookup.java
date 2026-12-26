package com.pasithea0.betterthanambiance.config;

import com.pasithea0.betterthanambiance.ambient.Density;
import com.pasithea0.betterthanambiance.ambient.OptionLookup;
import net.minecraft.client.option.OptionBoolean;
import net.minecraft.client.option.OptionFloat;

/**
 * Answers the engine's option ids from the mod's own settings, so conditions can ask for a volume or a toggle without
 * knowing about Minecraft option types.
 *
 * <p>An id that names no option answers with the neutral value, the same as {@link AmbianceOptions#floatOption} and
 * {@link AmbianceOptions#booleanOption} do.</p>
 */
public final class AmbianceOptionLookup implements OptionLookup {
	public static final AmbianceOptionLookup INSTANCE = new AmbianceOptionLookup();

	@Override
	public float volume(String id) {
		OptionFloat option = AmbianceOptions.floatOption(id);
		return option != null ? option.value : 1.0f;
	}

	@Override
	public boolean enabled(String id) {
		OptionBoolean option = AmbianceOptions.booleanOption(id);
		return option == null || option.value;
	}

	@Override
	public float frequency(String id) {
		OptionFloat option = AmbianceOptions.floatOption(id);
		return option != null ? option.value : Density.NORMAL;
	}
}
