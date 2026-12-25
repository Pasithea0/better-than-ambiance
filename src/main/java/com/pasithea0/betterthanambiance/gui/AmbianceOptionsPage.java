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
				.withComponent(new FloatOptionComponent(AmbianceOptions.NOTEBLOCK_MUFFLED_VOLUME)))
			.withComponent(new OptionsCategory("betterthanambiance.options.thunder")
				.withComponent(new BooleanOptionComponent(AmbianceOptions.THUNDER_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.THUNDER_VOLUME)))
			.withComponent(new OptionsCategory("betterthanambiance.options.crickets")
				.withComponent(new BooleanOptionComponent(AmbianceOptions.CRICKETS_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.CRICKETS_VOLUME)))
			.withComponent(new OptionsCategory("betterthanambiance.options.underwater")
				.withComponent(new BooleanOptionComponent(AmbianceOptions.UNDERWATER_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.UNDERWATER_VOLUME)))
			.withComponent(new OptionsCategory("betterthanambiance.options.ambience")
				.withComponent(new BooleanOptionComponent(AmbianceOptions.BIRDS_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.BIRDS_VOLUME))
				.withComponent(new BooleanOptionComponent(AmbianceOptions.CICADAS_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.CICADAS_VOLUME))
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
				.withComponent(new FloatOptionComponent(AmbianceOptions.WOLVES_VOLUME))
				.withComponent(new BooleanOptionComponent(AmbianceOptions.CAVE_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.CAVE_VOLUME))
				.withComponent(new BooleanOptionComponent(AmbianceOptions.WIND_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.WIND_VOLUME))
				.withComponent(new BooleanOptionComponent(AmbianceOptions.OCEAN_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.OCEAN_VOLUME))
				.withComponent(new BooleanOptionComponent(AmbianceOptions.SUSPENSE_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.SUSPENSE_VOLUME))
				.withComponent(new BooleanOptionComponent(AmbianceOptions.SPECIAL_ENABLED))
				.withComponent(new FloatOptionComponent(AmbianceOptions.SPECIAL_VOLUME))));
	}

	public static OptionsPage page() {
		return page;
	}

	public static ScreenOptions betterThanAmbianceOptionsScreen(final Screen parent) {
		return new ScreenOptions(parent, page);
	}
}
