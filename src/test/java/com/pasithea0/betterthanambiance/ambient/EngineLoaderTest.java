package com.pasithea0.betterthanambiance.ambient;

import com.pasithea0.betterthanambiance.ambient.condition.Selection;
import com.pasithea0.betterthanambiance.ambient.environment.Environment;
import com.pasithea0.betterthanambiance.ambient.region.Region;
import com.pasithea0.betterthanambiance.ambient.sound.SoundDefinition;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EngineLoaderTest {
	private static final double EPSILON = 1.0e-9;

	private static final OptionLookup EVERYTHING_ON = new OptionLookup() {
		@Override
		public float volume(String id) {
			return 1.0f;
		}

		@Override
		public boolean enabled(String id) {
			return true;
		}
	};

	/** Reads the fixture tree that mirrors {@code assets/betterthanambiance/ambient}. */
	private static final AmbientEngineLoader.ResourceReader FIXTURE = new AmbientEngineLoader.ResourceReader() {
		@Override
		public String read(String path) throws IOException {
			String relative = path.startsWith("ambient/") ? path.substring("ambient/".length()) : path;
			try (InputStream in = EngineLoaderTest.class.getResourceAsStream("/ambient-fixture/" + relative)) {
				if (in == null) {
					throw new IOException("missing fixture " + path);
				}
				return new String(in.readAllBytes(), StandardCharsets.UTF_8);
			}
		}
	};

	@Test
	void theFixtureEngineLoads() throws EngineLoadException {
		AmbientEngine engine = AmbientEngineLoader.load(FIXTURE, "test");

		assertEquals("test", engine.name());
		assertEquals(3, engine.version());
		assertEquals(1, engine.regions().size());
		assertEquals(1, engine.blockGroups().size());
	}

	@Test
	void missingNumbersFallBackToTheDocumentedDefaults() throws EngineLoadException {
		AmbientEngine engine = AmbientEngineLoader.load(FIXTURE, "test");

		assertEquals(20, engine.environmentTickTime());
		assertEquals(4, engine.soundTickTime());
		assertEquals(0.005, engine.fadeVolume(), EPSILON);
		assertEquals(0.005, engine.fadePitch(), EPSILON);

		EngineScanSettings scan = engine.scan();
		assertEquals(2, scan.averageHeightScanDistance());
		assertEquals(5, scan.averageHeightScanCount());
		assertEquals(5, scan.biomeScanDistance());
		assertEquals(3, scan.biomeScanCount());
		assertEquals(8000, scan.airPocketCount());
		assertEquals(40, scan.airDistance());
		assertEquals(13, scan.airSkyDistance());
		assertEquals(50.0, scan.airSkyWeight(), EPSILON);
		assertEquals(0.01, scan.airMin(), EPSILON);
		assertEquals(0.07, scan.airMax(), EPSILON);
		assertEquals(20.0, scan.skyDistance(), EPSILON);
		assertEquals(20, scan.skyMinCount());
		assertEquals(100, scan.skyMaxCount());
		assertEquals(List.of("surface", "underground"), scan.biomeTypes());
		assertEquals("surface", scan.defaultBiomeType());
	}

	@Test
	void airPocketGroupsKeepTheirOrderAndNumbers() throws EngineLoadException {
		List<EngineScanSettings.AirPocketGroup> groups = AmbientEngineLoader.load(FIXTURE, "test").scan().airPocketGroups();

		assertEquals(2, groups.size());
		assertEquals(4, groups.get(0).distance());
		assertEquals(10, groups.get(0).weight());
		assertEquals(8, groups.get(1).distance());
		assertEquals(1, groups.get(1).weight());
	}

	@Test
	void theBlockGroupHoldsItsIds() throws EngineLoadException {
		AmbientEngine engine = AmbientEngineLoader.load(FIXTURE, "test");

		assertTrue(engine.blockGroups().contains("stone", 10));
		assertTrue(engine.blockGroups().contains("stone", 11));
		assertFalse(engine.blockGroups().contains("stone", 12));
		assertEquals(2, engine.blockGroups().get("stone").size());
		assertEquals(List.of("stone"), engine.blockGroups().names());
	}

	@Test
	void regionAndSoundFieldsAreRead() throws EngineLoadException {
		Region region = AmbientEngineLoader.load(FIXTURE, "test").regions().get(0);

		assertEquals("base", region.name());
		assertEquals(2, region.priority());
		assertNotNull(region.condition());
		assertEquals("betterthanambiance.underwaterEnabled", region.condition().muteOption);
		assertEquals(2, region.sounds().length);
	}

	@Test
	void anOpenSurfaceSoundReadsEveryField() throws EngineLoadException {
		SoundDefinition sound = AmbientEngineLoader.load(FIXTURE, "test").regions().get(0).sounds()[0];

		assertEquals("stone_drip", sound.name());
		assertTrue(sound.isSurface());
		assertEquals("surface", sound.position());
		assertEquals("stone", sound.blocks());
		assertEquals("betterthanambiance:rain_sounds_stone", sound.files()[0]);
		assertTrue(sound.hasUncoveredFiles());
		assertTrue(sound.hasMuffledFiles());
		assertEquals("betterthanambiance:rain_sounds_stone_muffled", sound.muffled().files()[0]);
		assertEquals("betterthanambiance.stoneMuffledVolume", sound.muffled().volumeOption());
		assertEquals(0.6, sound.volume(), EPSILON);
		assertEquals(25.0, sound.pause().min, EPSILON);
		assertEquals(40.0, sound.pause().max, EPSILON);
		assertEquals(0.8, sound.pitch().min, EPSILON);
		assertEquals(1.2, sound.pitch().max, EPSILON);
		assertFalse(sound.distanceFalloff());
		assertEquals("world", sound.category());
		assertEquals("betterthanambiance.stoneRainVolume", sound.volumeOption());
		assertEquals(1.0, sound.chance(), EPSILON);
		assertFalse(sound.loop());
		assertEquals(0, sound.transition());
		assertEquals(0, sound.offset());
		assertTrue(sound.surfaceGroup().contains(10));
	}

	@Test
	void aMuffledOnlySoundLoadsWithoutOpenFiles() throws EngineLoadException {
		SoundDefinition sound = AmbientEngineLoader.load(FIXTURE, "test").regions().get(0).sounds()[1];

		assertEquals("wood_drip", sound.name());
		assertFalse(sound.hasUncoveredFiles());
		assertTrue(sound.hasMuffledFiles());
		assertEquals(0, sound.files().length);
		// A one-shot without a pause is due immediately and re-checked once a second.
		assertNull(sound.pause());
		assertEquals(20.0, sound.waitTime().min, EPSILON);
		assertEquals(20.0, sound.waitTime().max, EPSILON);
	}

	@Test
	void fadesFallBackToTheEngineDefault() throws EngineLoadException {
		AmbientEngine engine = AmbientEngineLoader.load(FIXTURE, "test");
		SoundDefinition sound = engine.regions().get(0).sounds()[0];

		assertEquals(engine.fadeVolume(), sound.fadeIn(engine), EPSILON);
		assertEquals(engine.fadeVolume(), sound.fadeOut(engine), EPSILON);
	}

	@Test
	void theRegionConditionDrivesTheRegion() throws EngineLoadException {
		Region region = AmbientEngineLoader.load(FIXTURE, "test").regions().get(0);

		Environment inside = Environment.builder()
			.raining(true)
			.weatherIntensity(0.5)
			.biomeType("surface")
			.standingOnBlockId(10)
			.build();

		Selection selection = region.evaluate(inside, EVERYTHING_ON);
		assertNotNull(selection);
		assertEquals(1.0, selection.volume(), EPSILON);

		assertNull(region.evaluate(Environment.builder().standingOnBlockId(0).build(), EVERYTHING_ON));
	}

	@Test
	void aListedButMissingRegionFileIsALoadError() {
		Map<String, String> files = new HashMap<>();
		files.put("ambient/config.json", "{\"default-engine\": \"test\", \"engines\": [\"test\"]}");
		files.put("ambient/test/engine.json",
			"{\"name\": \"test\", \"blockgroups\": [], \"regions\": [\"base\", \"gone\"]}");
		files.put("ambient/test/regions/base.json",
			"{\"name\": \"base\", \"sounds\": [{\"name\": \"x\", \"files\": [\"betterthanambiance:rain_light_1\"]}]}");

		EngineLoadException error = assertThrows(EngineLoadException.class,
			() -> AmbientEngineLoader.load(new MapReader(files), "test"));

		assertTrue(error.getMessage().contains("gone"), error.getMessage());
	}

	@Test
	void anEngineThatIsNotListedInTheConfigIsALoadError() {
		EngineLoadException error = assertThrows(EngineLoadException.class,
			() -> AmbientEngineLoader.load(FIXTURE, "absent"));

		assertTrue(error.getMessage().contains("absent"), error.getMessage());
	}

	@Test
	void aMissingEngineFileIsALoadError() {
		Map<String, String> files = new HashMap<>();
		files.put("ambient/config.json", "{\"default-engine\": \"test\", \"engines\": [\"test\"]}");

		assertThrows(EngineLoadException.class, () -> AmbientEngineLoader.load(new MapReader(files), "test"));
	}

	@Test
	void aRegionWithoutSoundsIsALoadError() {
		Map<String, String> files = new HashMap<>();
		files.put("ambient/config.json", "{\"default-engine\": \"test\", \"engines\": [\"test\"]}");
		files.put("ambient/test/engine.json", "{\"name\": \"test\", \"blockgroups\": [], \"regions\": [\"base\"]}");
		files.put("ambient/test/regions/base.json", "{\"name\": \"base\", \"sounds\": []}");

		assertThrows(EngineLoadException.class, () -> AmbientEngineLoader.load(new MapReader(files), "test"));
	}

	@Test
	void aSoundNamingAnUnknownBlockGroupIsALoadError() {
		Map<String, String> files = new HashMap<>();
		files.put("ambient/config.json", "{\"default-engine\": \"test\", \"engines\": [\"test\"]}");
		files.put("ambient/test/engine.json", "{\"name\": \"test\", \"blockgroups\": [], \"regions\": [\"base\"]}");
		files.put("ambient/test/regions/base.json", "{\"name\": \"base\", \"sounds\": "
			+ "[{\"name\": \"x\", \"files\": [\"betterthanambiance:rain_light_1\"], \"position\": \"surface\", "
			+ "\"blocks\": \"lava\"}]}");

		EngineLoadException error = assertThrows(EngineLoadException.class,
			() -> AmbientEngineLoader.load(new MapReader(files), "test"));

		assertTrue(error.getMessage().contains("lava"), error.getMessage());
	}

	@Test
	void aSoundNamingAnUnknownPositionIsALoadError() {
		Map<String, String> files = new HashMap<>();
		files.put("ambient/config.json", "{\"default-engine\": \"test\", \"engines\": [\"test\"]}");
		files.put("ambient/test/engine.json", "{\"name\": \"test\", \"blockgroups\": [], \"regions\": [\"base\"]}");
		files.put("ambient/test/regions/base.json", "{\"name\": \"base\", \"sounds\": "
			+ "[{\"name\": \"x\", \"files\": [\"betterthanambiance:rain_light_1\"], \"position\": \"moon\"}]}");

		assertThrows(EngineLoadException.class, () -> AmbientEngineLoader.load(new MapReader(files), "test"));
	}

	@Test
	void aRegionWithoutANameIsALoadError() {
		Map<String, String> files = new HashMap<>();
		files.put("ambient/config.json", "{\"default-engine\": \"test\", \"engines\": [\"test\"]}");
		files.put("ambient/test/engine.json", "{\"name\": \"test\", \"blockgroups\": [], \"regions\": [\"base\"]}");
		files.put("ambient/test/regions/base.json",
			"{\"sounds\": [{\"name\": \"x\", \"files\": [\"betterthanambiance:rain_light_1\"]}]}");

		assertThrows(EngineLoadException.class, () -> AmbientEngineLoader.load(new MapReader(files), "test"));
	}

	private record MapReader(Map<String, String> files) implements AmbientEngineLoader.ResourceReader {
		@Override
		public String read(String path) throws IOException {
			String text = files.get(path);
			if (text == null) {
				throw new IOException("no such fixture file " + path);
			}
			return text;
		}
	}
}
