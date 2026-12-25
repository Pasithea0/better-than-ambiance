package com.pasithea0.betterthanambiance.gui;

import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.options.ScreenOptions;
import net.minecraft.client.gui.options.components.BooleanOptionComponent;
import net.minecraft.client.gui.options.components.FloatOptionComponent;
import net.minecraft.client.gui.options.components.OptionsCategory;
import net.minecraft.client.gui.options.data.OptionsPage;
import net.minecraft.client.gui.options.data.OptionsPages;
import net.minecraft.core.item.Items;

/**
 * The Better Than Ambiance page of the options screen.
 */
public final class AmbianceOptionsPage {
	private static OptionsPage page;

	private AmbianceOptionsPage() {
	}

	/** Adds the page to the options screen once; later calls are no-ops. */
	public static void register() {
		if (page != null) {
			return;
		}

		page = OptionsPages.register(new OptionsPage("betterthanambiance.options.title", Items.RECORD_WAIT.getDefaultStack())
			.withComponent(
				new OptionsCategory("betterthanambiance.options.category")
					.withComponent(new BooleanOptionComponent(AmbianceOptions.USE_WEATHER_SOUNDS)))
			.withComponent(new OptionsCategory("betterthanambiance.options.materials")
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
				.withComponent(new FloatOptionComponent(AmbianceOptions.NOTEBLOCK_MUFFLED_VOLUME)))
			.withComponent(new OptionsCategory("betterthanambiance.options.thunder")
				.withComponent(new FloatOptionComponent(AmbianceOptions.THUNDER_VOLUME)))
			.withComponent(new OptionsCategory("betterthanambiance.options.underwater")
				.withComponent(new BooleanOptionComponent(AmbianceOptions.UNDERWATER_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.UNDERWATER_VOLUME)))
			.withComponent(new OptionsCategory("betterthanambiance.options.crickets")
				.withComponent(new FloatOptionComponent(AmbianceOptions.CRICKETS_VOLUME))));
	}

	public static OptionsPage page() {
		return page;
	}

	public static ScreenOptions betterThanAmbianceOptionsScreen(final Screen parent) {
		return new ScreenOptions(parent, page);
	}
}
