package com.pasithea0.betterthanambiance.ambient.sound;

import com.google.gson.Gson;
import com.pasithea0.betterthanambiance.ambient.region.Region;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the {@link SoundDefinition} getters the sound channel depends on against the engine files that ship in the jar.
 *
 * <p>The region files are parsed straight with Gson, so no blockgroup is resolved and no Minecraft class is loaded: this
 * is a test of the contract between the data and the channel, not of the loader.</p>
 */
class SoundDefinitionJsonTest {
	private static final double EPSILON = 1.0e-9;

	private static final String REGION_ROOT = "/assets/betterthanambiance/ambient/bta/regions/";

	private static final Gson GSON = new Gson();

	private static Region region(String name) {
		String resource = REGION_ROOT + name + ".json";
		try (InputStream in = SoundDefinitionJsonTest.class.getResourceAsStream(resource)) {
			assertNotNull(in, "the mod does not ship " + resource);
			return GSON.fromJson(new String(in.readAllBytes(), StandardCharsets.UTF_8), Region.class);
		} catch (IOException e) {
			throw new AssertionError("cannot read " + resource, e);
		}
	}

	private static SoundDefinition sound(String regionName, String soundName) {
		for (SoundDefinition sound : region(regionName).sounds()) {
			if (soundName.equals(sound.name())) {
				return sound;
			}
		}
		throw new AssertionError("region '" + regionName + "' has no sound '" + soundName + "'");
	}

	@Test
	void theRainMetalSoundKeepsTheFieldsTheChannelPlays() {
		SoundDefinition sound = sound("rain", "rain_metal");

		assertEquals("betterthanambiance:rain_sounds_metal", sound.files()[0]);
		assertTrue(sound.hasUncoveredFiles());
		assertTrue(sound.hasMuffledFiles());
		assertEquals("betterthanambiance:rain_sounds_metal_muffled", sound.muffled().files()[0]);
		assertEquals("betterthanambiance.metalMuffledVolume", sound.muffled().volumeOption());
		assertEquals("surface", sound.position());
		assertTrue(sound.isSurface());
		assertEquals("metal", sound.blocks());
		assertEquals(0.6, sound.volume(), EPSILON);
		assertEquals(25.0, sound.pause().min, EPSILON);
		assertEquals(40.0, sound.pause().max, EPSILON);
		assertEquals(0.8, sound.pitch().min, EPSILON);
		assertEquals(1.2, sound.pitch().max, EPSILON);
		assertEquals("betterthanambiance.metalRainVolume", sound.volumeOption());
		assertEquals(1.0, sound.chance(), EPSILON);
		assertEquals("world", sound.category(), "a sound without a category is a world sound");
		assertFalse(sound.loop());
		assertTrue(sound.distanceFalloff());
	}

	@Test
	void theWoodRainSoundNamesOnlyMuffledFiles() {
		SoundDefinition sound = sound("rain", "rain_wood");

		assertFalse(sound.hasUncoveredFiles(), "wood rain has no open-air file");
		assertEquals(0, sound.files().length);
		assertTrue(sound.hasMuffledFiles());
		assertEquals("wood", sound.blocks());
	}

	@Test
	void theThunderSoundsAreNearbyOneShotsWithTheirOwnSpread() {
		SoundDefinition close = sound("thunder", "thunder_close");
		SoundDefinition distant = sound("thunder", "thunder_distant");

		assertTrue(close.isNearby());
		assertEquals(16, close.offset());
		assertEquals(48, distant.offset());
		assertEquals(600.0, close.pause().min, EPSILON);
		assertEquals(4000.0, close.pause().max, EPSILON);
		assertEquals(0.6, close.chance(), EPSILON);
		assertEquals(0.4, distant.chance(), EPSILON);
		// One sound event per spread: sounds.json groups the five close files and the three distant ones under
		// 'thunder_close' and 'thunder_distant', so the engine asks for the event, not for a file index.
		assertEquals(1, close.files().length);
		assertEquals(1, distant.files().length);
		assertEquals(0.9, close.pitch().min, EPSILON);
		assertEquals(1.1, close.pitch().max, EPSILON);
		assertNull(close.muffled(), "a nearby sound never has a muffled state");
		// thunder.json turns the falloff off: a distant clap is meant to be quieter by its offset, not by 1/(1+d)
		// a second time, which cost the close sound almost all of its volume.
		assertFalse(close.distanceFalloff());
		assertFalse(distant.distanceFalloff());
	}

	@Test
	void theUnderwaterBedLoopsAndCarriesTheMuteOption() {
		SoundDefinition bed = sound("underwater", "underwater_ambience");

		assertTrue(bed.loop());
		assertEquals("player", bed.position());
		assertEquals(0.65, bed.volume(), EPSILON);
		assertEquals("betterthanambiance.underwaterVolume", bed.volumeOption());
		assertEquals("betterthanambiance.underwaterEnabled", bed.muteOption());
		assertEquals(1, bed.files().length);
	}

	@Test
	void theUnderwaterOneShotsCarryIntervalsAndChances() {
		SoundDefinition bubbles = sound("underwater", "underwater_bubbles");
		SoundDefinition rare = sound("underwater", "underwater_rare");

		assertFalse(bubbles.loop());
		assertEquals(80.0, bubbles.pause().min, EPSILON);
		assertEquals(140.0, bubbles.pause().max, EPSILON);
		assertEquals(0.7, bubbles.chance(), EPSILON);
		assertEquals(7, bubbles.files().length);
		assertEquals(160.0, rare.pause().min, EPSILON);
		assertEquals(0.09, rare.chance(), EPSILON);
		assertEquals("betterthanambiance.underwaterEnabled", rare.muteOption());
	}

	@Test
	void theCricketsSoundIsAFixedIntervalOneShotWithoutAPitch() {
		SoundDefinition crickets = sound("crickets", "crickets_background");

		assertFalse(crickets.loop());
		assertEquals(200.0, crickets.pause().min, EPSILON);
		assertEquals(200.0, crickets.pause().max, EPSILON);
		assertEquals(1.0, crickets.chance(), EPSILON);
		assertEquals(0.4, crickets.volume(), EPSILON);
		assertEquals("betterthanambiance.cricketsVolume", crickets.volumeOption());
		assertNull(crickets.pitch(), "no pitch range means the channel plays at 1.0");
		assertEquals(0, crickets.offset());
	}

	@Test
	void aManagedClipParsesItsLengthAndFades() {
		SoundDefinition sound = GSON.fromJson("{\"name\": \"clip\", \"files\": [\"betterthanambiance:bubbles_1\"],"
			+ " \"length\": 2400, \"fade-in\": 40, \"fade-out\": 60}", SoundDefinition.class);

		assertEquals(2400, sound.length());
		assertEquals(40, sound.fadeIn());
		assertEquals(60, sound.fadeOut());
	}

	@Test
	void theCamelCaseFadeSpellingsAreAcceptedToo() {
		SoundDefinition sound = GSON.fromJson("{\"name\": \"clip\", \"files\": [\"betterthanambiance:bubbles_1\"],"
			+ " \"length\": 1200, \"fadeIn\": 20, \"fadeOut\": 30}", SoundDefinition.class);

		assertEquals(1200, sound.length());
		assertEquals(20, sound.fadeIn());
		assertEquals(30, sound.fadeOut());
	}

	@Test
	void aDefinitionWithoutALengthKeepsTheFireAndForgetOneShot() {
		SoundDefinition sound = GSON.fromJson(
			"{\"name\": \"bare\", \"files\": [\"betterthanambiance:bubbles_1\"]}", SoundDefinition.class);

		assertEquals(0, sound.length(), "no length means a one-shot, not a zero-tick clip");
		assertEquals(0, sound.fadeIn());
		assertEquals(0, sound.fadeOut());
	}

	@Test
	void aNegativeLengthOrFadeIsTreatedAsNone() {
		SoundDefinition sound = GSON.fromJson("{\"name\": \"clip\", \"files\": [\"betterthanambiance:bubbles_1\"],"
			+ " \"length\": -5, \"fade-in\": -2, \"fade-out\": -3}", SoundDefinition.class);

		assertEquals(0, sound.length());
		assertEquals(0, sound.fadeIn());
		assertEquals(0, sound.fadeOut());
	}

	@Test
	void aBareDefinitionFallsBackToTheDocumentedDefaults() {
		SoundDefinition sound = GSON.fromJson(
			"{\"name\": \"bare\", \"files\": [\"betterthanambiance:bubbles_1\"]}", SoundDefinition.class);

		assertEquals("world", sound.category());
		assertEquals("player", sound.position());
		assertFalse(sound.loop());
		assertEquals(1.0, sound.volume(), EPSILON);
		assertEquals(1.0, sound.chance(), EPSILON);
		assertEquals(0, sound.offset());
		assertTrue(sound.distanceFalloff());
		assertNull(sound.pause(), "a bare definition names no pause");
		assertEquals(20.0, sound.waitTime().min, EPSILON, "a one-shot with no pause retries once a second");
		assertEquals(20.0, sound.waitTime().max, EPSILON);
	}

	@Test
	void aSoundWithALengthAndNoPauseIsContinuous() {
		SoundDefinition bed = GSON.fromJson(
			"{\"name\": \"ocean\", \"length\": 400, \"files\": [\"betterthanambiance:ocean_1\"]}",
			SoundDefinition.class);

		assertNull(bed.pause());
		assertEquals(0.0, bed.waitTime().min, EPSILON, "a bed follows its last file on the next tick");
		assertEquals(0.0, bed.waitTime().max, EPSILON);
	}

	@Test
	void theOldIntervalNameStillParsesAsPause() {
		SoundDefinition sound = GSON.fromJson(
			"{\"name\": \"owl\", \"interval\": {\"min\": 200, \"max\": 700}, \"files\": [\"betterthanambiance:owl_1\"]}",
			SoundDefinition.class);

		assertNotNull(sound.pause());
		assertEquals(200.0, sound.pause().min, EPSILON);
		assertEquals(700.0, sound.pause().max, EPSILON);
	}
}
