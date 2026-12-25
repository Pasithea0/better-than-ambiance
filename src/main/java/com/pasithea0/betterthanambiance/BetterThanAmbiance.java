package com.pasithea0.betterthanambiance;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.sound.SoundTypes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import turniplabs.halplibe.HalpLibe;
import turniplabs.halplibe.util.GameStartEntrypoint;
import turniplabs.halplibe.util.RecipeEntrypoint;

/**
 * Common (client and server) entrypoints of Better Than Ambiance.
 */
public class BetterThanAmbiance implements ModInitializer, RecipeEntrypoint, GameStartEntrypoint {
	public static final String MOD_ID = HalpLibe.registerMod("betterthanambiance", true);
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Better Than Ambiance mod initialized.");
	}

	@Override
	public void onRecipesReady() {
	}

	@Override
	public void initNamespaces() {
		// NOTE: Do NOT call I18n.initialize(MOD_ID) here. initialize(String) REPLACES the global
		// I18n instance with one built for the given "language code". Since "betterthanambiance" is
		// not a real language pack id, LanguageSeeker.seek() returns null and the game falls back to
		// Language.Default (English). HalpLibe's "recipesReady" entrypoint invokes initNamespaces()
		// on game launch, on server start, AND on every server join (PacketHandlerClient.handleLogin),
		// so the player's selected language was reset to default at each of those points.
		// The mod's translations are already wired correctly with no code here: HalpLibe.registerMod()
		// adds this namespace to Registries.NAMESPACES, and Language.Default.loadNamespace() loads
		// assets/betterthanambiance/lang/en_US/*.lang from this jar automatically.
	}

	@Override
	public void beforeGameStart() {
		SoundTypes.loadSoundsJson(MOD_ID);
	}

	@Override
	public void afterGameStart() {
	}
}
