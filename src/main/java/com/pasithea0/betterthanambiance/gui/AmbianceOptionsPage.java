package com.pasithea0.betterthanambiance.gui;

import com.pasithea0.betterthanambiance.ambient.Density;
import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.options.ScreenOptions;
import net.minecraft.client.gui.options.components.BooleanOptionComponent;
import net.minecraft.client.gui.options.components.FloatOptionComponent;
import net.minecraft.client.gui.options.components.OptionsCategory;
import net.minecraft.client.gui.options.data.OptionsPage;
import net.minecraft.client.gui.options.data.OptionsPages;
import net.minecraft.client.option.OptionFloat;
import net.minecraft.core.item.Items;

/**
 * The Better Than Ambiance page of the options screen.
 *
 * <p>The page is grouped by what the sounds belong to rather than by when they were added: weather, the
 * creatures that make the noise, water, caves and the special biomes. Every group opens with its on/off
 * toggle and follows with one volume slider per family, so a player who only wants birds can switch off the
 * rest without hunting through the list.</p>
 */
public final class AmbianceOptionsPage {
	private static OptionsPage page;

	private AmbianceOptionsPage() {
	}

	/** Re-reads every row from its option: a preset rewrites them all at once, so the page has to be told. */
	static void refresh(Minecraft client) {
		if (page != null && client != null) {
			page.initComponents(client);
		}
	}

	/** Adds the page to the options screen once; later calls are no-ops. */
	public static void register() {
		if (page != null) {
			return;
		}

		page = OptionsPages.register(new OptionsPage("betterthanambiance.options.title", Items.RECORD_WAIT.getDefaultStack())
			.withComponent(new OptionsCategory("betterthanambiance.options.preset")
				.withComponent(new PresetComponent(AmbianceOptions.PRESET)))
			.withComponent(
				new OptionsCategory("betterthanambiance.options.category")
					.withComponent(new BooleanOptionComponent(AmbianceOptions.USE_WEATHER_SOUNDS)))
			.withComponent(frequency())
			.withComponent(weather())
			.withComponent(creatures())
			.withComponent(new OptionsCategory("betterthanambiance.options.water")
				.withComponent(new BooleanOptionComponent(AmbianceOptions.UNDERWATER_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.UNDERWATER_VOLUME))
				.withComponent(new BooleanOptionComponent(AmbianceOptions.OCEAN_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.OCEAN_VOLUME)))
			.withComponent(new OptionsCategory("betterthanambiance.options.underground")
				.withComponent(new BooleanOptionComponent(AmbianceOptions.CAVE_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.CAVE_VOLUME))
				.withComponent(new BooleanOptionComponent(AmbianceOptions.SUSPENSE_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.SUSPENSE_VOLUME))));
	}

	/**
	 * The frequency rows, together at the top: each one is a multiplier on the gaps between sounds, so its category gets
	 * busier to the right and sparser to the left.
	 */
	private static OptionsCategory frequency() {
		return new OptionsCategory("betterthanambiance.options.frequency")
			.withComponent(frequency(AmbianceOptions.WEATHER_FREQUENCY))
			.withComponent(frequency(AmbianceOptions.CREATURES_FREQUENCY))
			.withComponent(frequency(AmbianceOptions.WATER_FREQUENCY))
			.withComponent(frequency(AmbianceOptions.CAVE_FREQUENCY));
	}

	/**
	 * One frequency row: a multiplier on the gaps between sounds, so the whole category gets busier to the right and
	 * sparser to the left.
	 */
	private static FloatOptionComponent frequency(OptionFloat option) {
		return new FloatOptionComponent(option, Density.SLOWEST, Density.FASTEST);
	}

	/** Rain with its per-material sliders, thunder, and the wind that comes with the weather. */
	private static OptionsCategory weather() {
		return new OptionsCategory("betterthanambiance.options.weather")
			.withComponent(new BooleanOptionComponent(AmbianceOptions.RAIN_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.METAL_RAIN_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.METAL_MUFFLED_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.GLASS_RAIN_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.GLASS_MUFFLED_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.FABRIC_RAIN_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.FABRIC_MUFFLED_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.STONE_RAIN_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.STONE_MUFFLED_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.WOOD_RAIN_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.WOOD_MUFFLED_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.PLASTIC_RAIN_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.PLASTIC_MUFFLED_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.LAVA_RAIN_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.LAVA_MUFFLED_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.FOLIAGE_RAIN_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.FOLIAGE_MUFFLED_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.WATER_RAIN_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.WATER_MUFFLED_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.NOTEBLOCK_RAIN_VOLUME))
			.withComponent(new FloatOptionComponent(AmbianceOptions.NOTEBLOCK_MUFFLED_VOLUME))
			.withComponent(new BooleanOptionComponent(AmbianceOptions.THUNDER_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.THUNDER_VOLUME))
			.withComponent(new BooleanOptionComponent(AmbianceOptions.WIND_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.WIND_VOLUME));
	}

	/** Everything that sings, chirps, calls or howls, in the order a player is likely to look for it. */
	private static OptionsCategory creatures() {
		return new OptionsCategory("betterthanambiance.options.creatures")
			.withComponent(new BooleanOptionComponent(AmbianceOptions.BIRDS_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.BIRDS_VOLUME))
			.withComponent(new BooleanOptionComponent(AmbianceOptions.CICADAS_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.CICADAS_VOLUME))
			.withComponent(new BooleanOptionComponent(AmbianceOptions.CRICKETS_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.CRICKETS_VOLUME))
			.withComponent(new BooleanOptionComponent(AmbianceOptions.CROWS_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.CROWS_VOLUME))
			.withComponent(new BooleanOptionComponent(AmbianceOptions.DOVES_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.DOVES_VOLUME))
			.withComponent(new BooleanOptionComponent(AmbianceOptions.FROGS_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.FROGS_VOLUME))
			.withComponent(new BooleanOptionComponent(AmbianceOptions.OWLS_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.OWLS_VOLUME))
			.withComponent(new BooleanOptionComponent(AmbianceOptions.SEAGULLS_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.SEAGULLS_VOLUME))
			.withComponent(new BooleanOptionComponent(AmbianceOptions.WHALES_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.WHALES_VOLUME))
			.withComponent(new BooleanOptionComponent(AmbianceOptions.WOLVES_ENABLED))
			.withComponent(new FloatOptionComponent(AmbianceOptions.WOLVES_VOLUME));
	}

	public static OptionsPage page() {
		return page;
	}

	public static ScreenOptions betterThanAmbianceOptionsScreen(final Screen parent) {
		return new ScreenOptions(parent, page);
	}
}
