package com.pasithea0.betterthanambiance.client;

import com.pasithea0.betterthanambiance.BetterThanAmbiance;
import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import com.pasithea0.betterthanambiance.gui.AmbianceOptionsPage;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.sound.SoundRepository;
import turniplabs.halplibe.event.defs.ClientEvents;
import turniplabs.halplibe.util.dependency.Key;

/**
 * Client-only entrypoints of Better Than Ambiance.
 *
 * <p>Options are registered on {@code beforeClientStart}, which HalpLibe emits at the head of
 * {@code Minecraft.startGame()}: after the block and item registries exist, and before {@code GameSettings} is loaded,
 * so the values stored in {@code options.txt} are applied to our fields. The options page is built on
 * {@code afterClientStart} because an {@code OptionsPage} translates its title immediately, and the language is not
 * available earlier.</p>
 */
public class BetterThanAmbianceClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientEvents.BEFORE_CLIENT_START.listen(Key.of(BetterThanAmbiance.MOD_ID), () -> {
			SoundRepository.namespaceAdded(BetterThanAmbiance.MOD_ID);
			AmbianceOptions.register();
			BetterThanAmbiance.LOGGER.info("Better Than Ambiance client initialized.");
		});

		ClientEvents.AFTER_CLIENT_START.listen(Key.of(BetterThanAmbiance.MOD_ID), () -> {
			AmbianceOptionsPage.register();
			BetterThanAmbiance.LOGGER.info("Better Than Ambiance: {} options registered, options page registered",
				AmbianceOptions.optionCount());
		});
	}
}
