package com.pasithea0.betterthanambiance;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.sound.SoundTypes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import turniplabs.halplibe.HalpLibe;
import turniplabs.halplibe.event.defs.CommonEvents;
import turniplabs.halplibe.util.dependency.Key;

/**
 * Common (client and server) entrypoints of Better Than Ambiance.
 *
 * <p>This class deliberately does not implement HalpLibe's {@code RecipeEntrypoint}. That interface's
 * {@code initNamespaces()} is invoked on launch, on server start and on every server join, and the obvious
 * implementation calls {@code I18n.initialize(MOD_ID)}, which replaces the global language with a pack that does not
 * exist and resets the player's language to English. Nothing here needs a namespace hook: {@code HalpLibe.registerMod}
 * already adds this namespace, and the default language loads our {@code en_US} file from the jar.</p>
 */
public class BetterThanAmbiance implements ModInitializer {
	public static final String MOD_ID = HalpLibe.registerMod("betterthanambiance", true);
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		CommonEvents.BEFORE_GAME_START.listen(Key.of(MOD_ID), () -> SoundTypes.loadSoundsJson(MOD_ID));
		LOGGER.info("Better Than Ambiance mod initialized.");
	}
}
