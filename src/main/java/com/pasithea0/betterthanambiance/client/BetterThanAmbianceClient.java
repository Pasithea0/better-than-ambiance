package com.pasithea0.betterthanambiance.client;

import com.pasithea0.betterthanambiance.BetterThanAmbiance;
import com.pasithea0.betterthanambiance.config.AmbianceOptions;
import com.pasithea0.betterthanambiance.gui.AmbianceOptionsPage;
import net.minecraft.client.sound.SoundRepository;
import turniplabs.halplibe.util.ClientStartEntrypoint;
import turniplabs.halplibe.util.OptionsInitEntrypoint;

/**
 * Client-only entrypoints of Better Than Ambiance.
 */
public class BetterThanAmbianceClient implements ClientStartEntrypoint, OptionsInitEntrypoint {
	@Override
	public void beforeClientStart() {
		SoundRepository.namespaceAdded(BetterThanAmbiance.MOD_ID);
		BetterThanAmbiance.LOGGER.info("Better Than Ambiance client initialized.");
	}

	@Override
	public void afterClientStart() {
		AmbianceOptionsPage.register();
		BetterThanAmbiance.LOGGER.info("Better Than Ambiance: {} options registered, options page registered",
			AmbianceOptions.optionCount());
	}

	@Override
	public void initOptions() {
		AmbianceOptions.register();
		AmbianceOptionsPage.register();
	}
}
