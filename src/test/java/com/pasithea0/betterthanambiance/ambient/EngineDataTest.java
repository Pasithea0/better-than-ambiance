package com.pasithea0.betterthanambiance.ambient;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.pasithea0.betterthanambiance.ambient.condition.Condition;
import com.pasithea0.betterthanambiance.ambient.condition.FeatureRange;
import com.pasithea0.betterthanambiance.ambient.region.Region;
import com.pasithea0.betterthanambiance.ambient.sound.SoundDefinition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Validates the shipped engine data without building the engine.
 *
 * <p>Nothing here calls {@link AmbientEngine#load(String)} or any {@code init}: both resolve {@code Blocks} constants by
 * reflection, and a plain JVM test must not load Minecraft. The files are read from the classpath and parsed with Gson
 * alone, so the test checks the contract between the data and the loader rather than the loader itself.</p>
 *
 * <p>Blockgroup files are checked as raw JSON for the same reason: {@link com.pasithea0.betterthanambiance.ambient.block.BlockGroup#parse}
 * is the only reader that understands them, and it resolves {@code Blocks} and {@code BlockTags} field names. Their
 * shape is asserted instead — at least one of {@code ids}, {@code blocks} or {@code tags}, with entries of the right
 * type.</p>
 */
class EngineDataTest {
	private static final String AMBIENT_ROOT = "/assets/betterthanambiance/ambient/";
	private static final String SOUNDS_JSON = "/assets/betterthanambiance/sounds/sounds.json";
	private static final String OPTION_IDS_CLASS = "com.pasithea0.betterthanambiance.config.OptionIds";
	private static final String MOD_PREFIX = "betterthanambiance:";

	private static final Set<String> POSITIONS = Set.of("player", "surface", "nearby");

	private static final Gson GSON = new Gson();

	private static String engineName;
	private static AmbientEngine engine;
	private static List<String> blockGroupNames;
	private static Map<String, Region> regions;
	private static Map<String, JsonObject> blockGroups;
	private static Set<String> soundIds;
	private static Set<String> optionIds;

	@BeforeAll
	static void readTheShippedFiles() throws IOException, ReflectiveOperationException {
		JsonObject config = parseObject(AMBIENT_ROOT + "config.json");

		JsonElement defaultEngine = config.get("default-engine");
		assertNotNull(defaultEngine, AMBIENT_ROOT + "config.json has no 'default-engine'");
		engineName = defaultEngine.getAsString();

		engine = GSON.fromJson(read(AMBIENT_ROOT + engineName + "/engine.json"), AmbientEngine.class);
		assertNotNull(engine, "engine.json for '" + engineName + "' parsed to nothing");

		blockGroupNames = List.copyOf(engine.blockGroupFileNames());
		blockGroups = new LinkedHashMap<>();
		for (String name : blockGroupNames) {
			blockGroups.put(name, parseObject(AMBIENT_ROOT + engineName + "/blockgroups/" + name + ".json"));
		}

		regions = new LinkedHashMap<>();
		for (String name : engine.regionFileNames()) {
			Region region = GSON.fromJson(read(AMBIENT_ROOT + engineName + "/regions/" + name + ".json"), Region.class);
			assertNotNull(region, "region file '" + name + "' parsed to nothing");
			regions.put(name, region);
		}

		soundIds = parseObject(SOUNDS_JSON).keySet();
		optionIds = optionIds();
	}

	@Test
	void theEngineListsAtLeastOneRegion() {
		assertNotNull(engine.name(), "engine.json has no 'name'");
		assertFalse(engine.regionFileNames().isEmpty(), "engine.json lists no regions, so the engine would do nothing");
		assertEquals(engine.regionFileNames().size(), regions.size(), "a listed region file did not parse");
	}

	@Test
	void theEngineListsHaveNoDuplicates() {
		assertNoDuplicates(blockGroupNames, "blockgroups");
		assertNoDuplicates(engine.regionFileNames(), "regions");
	}

	@Test
	void everyRegionHasANameAndAtLeastOneSound() {
		for (Map.Entry<String, Region> entry : regions.entrySet()) {
			Region region = entry.getValue();
			String where = "regions/" + entry.getKey() + ".json";

			assertNotNull(region.name(), where + " has no 'name'");
			assertFalse(region.name().isEmpty(), where + " has an empty 'name'");
			assertEquals(entry.getKey(), region.name(), where + " declares a different name than its file");

			SoundDefinition[] sounds = region.sounds();
			assertTrue(sounds.length > 0, where + " has no sounds");
			for (SoundDefinition sound : sounds) {
				assertNotNull(sound, where + " has a null sound");
				assertNotNull(sound.name(), where + " has a sound without a 'name'");
				assertFalse(sound.name().isEmpty(), where + " has a sound with an empty 'name'");
			}
		}
	}

	@Test
	void everySoundHasFiles() {
		for (Map.Entry<String, Region> entry : regions.entrySet()) {
			Region region = entry.getValue();
			for (SoundDefinition sound : region.sounds()) {
				String where = region.name() + "/" + sound.name();
				boolean hasFiles = sound.files().length > 0;
				boolean hasMuffled = sound.hasMuffledFiles();

				assertTrue(hasFiles || hasMuffled, where + " has neither 'files' nor 'muffled.files'");
			}
		}
	}

	@Test
	void everySoundHasAKnownPosition() {
		for (Map.Entry<String, Region> entry : regions.entrySet()) {
			Region region = entry.getValue();
			for (SoundDefinition sound : region.sounds()) {
				String where = region.name() + "/" + sound.name();

				assertTrue(POSITIONS.contains(sound.position()),
					where + " has position '" + sound.position() + "', expected one of " + POSITIONS);
				if (sound.isSurface()) {
					assertTrue(sound.hasBlocks(), where + " is a surface sound but names no 'blocks' group");
				}
			}
		}
	}

	@Test
	void everySoundBlockGroupIsListedInTheEngine() {
		for (Map.Entry<String, Region> entry : regions.entrySet()) {
			Region region = entry.getValue();
			for (SoundDefinition sound : region.sounds()) {
				if (!sound.hasBlocks()) {
					continue;
				}
				String where = region.name() + "/" + sound.name();

				assertTrue(blockGroupNames.contains(sound.blocks()),
					where + " names blockgroup '" + sound.blocks() + "', which engine.json does not list");
			}
		}
	}

	@Test
	void everyConditionGroupIsListedInTheEngine() {
		for (Map.Entry<String, Region> entry : regions.entrySet()) {
			Region region = entry.getValue();
			assertGroupNames(region.condition(), "region " + region.name());
			for (SoundDefinition sound : region.sounds()) {
				assertGroupNames(sound.condition(), "sound " + region.name() + "/" + sound.name());
			}
		}
	}

	@Test
	void everyFileIdExistsInSoundsJson() {
		for (Map.Entry<String, Region> entry : regions.entrySet()) {
			Region region = entry.getValue();
			for (SoundDefinition sound : region.sounds()) {
				String where = region.name() + "/" + sound.name();
				for (String file : sound.files()) {
					assertKnownSoundId(file, where);
				}
				if (sound.hasMuffledFiles()) {
					for (String file : sound.muffled().files()) {
						assertKnownSoundId(file, where + " (muffled)");
					}
				}
			}
		}
	}

	@Test
	void everyOptionInTheDataIsDeclaredInOptionIds() {
		assertFalse(optionIds.isEmpty(), "OptionIds declares no ids");

		for (Map.Entry<String, Region> entry : regions.entrySet()) {
			Region region = entry.getValue();
			String where = "region " + region.name();

			assertOption(region.condition() != null ? region.condition().muteOption : null, where + " condition");

			for (SoundDefinition sound : region.sounds()) {
				String soundWhere = region.name() + "/" + sound.name();
				assertOption(sound.volumeOption(), soundWhere + " volume-option");
				assertOption(sound.muteOption(), soundWhere + " mute-option");
				if (sound.muffled() != null) {
					assertOption(sound.muffled().volumeOption(), soundWhere + " muffled volume-option");
				}
				if (sound.condition() != null) {
					assertOption(sound.condition().muteOption, soundWhere + " condition mute-option");
				}
			}
		}
	}

	@Test
	void everyBlockGroupFileDeclaresBlocks() {
		assertFalse(blockGroupNames.isEmpty(), "engine.json lists no blockgroups");

		for (Map.Entry<String, JsonObject> entry : blockGroups.entrySet()) {
			String where = "blockgroups/" + entry.getKey() + ".json";
			JsonObject group = entry.getValue();

			boolean declared = declaresNumbers(group, "ids", where)
				|| declaresStrings(group, "blocks", where)
				|| declaresStrings(group, "tags", where);
			assertTrue(declared, where + " gives none of 'ids', 'blocks' or 'tags'");
		}
	}

	// --- helpers -------------------------------------------------------------------------------------------------

	private static void assertGroupNames(Condition condition, String where) {
		if (condition == null) {
			return;
		}

		if (condition.standingOn != null && !condition.standingOn.isEmpty()) {
			assertTrue(blockGroupNames.contains(condition.standingOn),
				where + " names blockgroup '" + condition.standingOn + "' in 'standing-on', which engine.json does not list");
		}
		assertFeatureGroups(condition.features, where + " 'features'");
		assertFeatureGroups(condition.badFeatures, where + " 'bad-features'");
	}

	private static void assertFeatureGroups(FeatureRange[] ranges, String where) {
		if (ranges == null) {
			return;
		}
		for (FeatureRange range : ranges) {
			assertNotNull(range, where + " has a null entry");
			assertNotNull(range.group, where + " has an entry without a group name");
			assertTrue(blockGroupNames.contains(range.group),
				where + " names blockgroup '" + range.group + "', which engine.json does not list");
		}
	}

	private static void assertKnownSoundId(String file, String where) {
		assertNotNull(file, where + " has a null file id");
		assertTrue(file.startsWith(MOD_PREFIX), where + " names '" + file + "', which is not in the mod namespace");
		String key = file.substring(MOD_PREFIX.length());
		assertTrue(soundIds.contains(key), where + " names sound event '" + key + "', which sounds.json does not declare");
	}

	private static void assertOption(String option, String where) {
		if (option == null) {
			return;
		}
		assertTrue(optionIds.contains(option), where + " is '" + option + "', which OptionIds does not declare");
	}

	private static void assertNoDuplicates(List<String> names, String key) {
		Set<String> unique = new LinkedHashSet<>(names);
		assertEquals(names.size(), unique.size(), "engine.json lists a duplicate in '" + key + "': " + names);
	}

	/** True when the key is an array of numbers with at least one entry; every entry is type checked on the way. */
	private static boolean declaresNumbers(JsonObject json, String key, String where) {
		JsonArray array = array(json, key, where);
		if (array == null) {
			return false;
		}
		for (JsonElement element : array) {
			assertTrue(element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber(),
				where + " has a non-numeric entry in '" + key + "'");
		}
		return array.size() > 0;
	}

	/** True when the key is an array of strings with at least one entry; every entry is type checked on the way. */
	private static boolean declaresStrings(JsonObject json, String key, String where) {
		JsonArray array = array(json, key, where);
		if (array == null) {
			return false;
		}
		for (JsonElement element : array) {
			assertTrue(element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString(),
				where + " has a non-string entry in '" + key + "'");
		}
		return array.size() > 0;
	}

	private static JsonArray array(JsonObject json, String key, String where) {
		JsonElement element = json.get(key);
		assertTrue(element == null || element.isJsonArray(), where + " has a non-array '" + key + "'");
		return element != null ? element.getAsJsonArray() : null;
	}

	/** Reads the option ids off {@code OptionIds} reflectively, so no Minecraft option type is loaded. */
	private static Set<String> optionIds() throws ReflectiveOperationException {
		Class<?> optionIdsClass = Class.forName(OPTION_IDS_CLASS);
		Set<String> ids = new LinkedHashSet<>();
		for (Field field : optionIdsClass.getDeclaredFields()) {
			int modifiers = field.getModifiers();
			if (!Modifier.isStatic(modifiers) || !Modifier.isFinal(modifiers) || !Modifier.isPublic(modifiers)) {
				continue;
			}
			if (field.getType() != String.class) {
				continue;
			}
			ids.add((String) field.get(null));
		}
		return ids;
	}

	private static JsonObject parseObject(String path) throws IOException {
		JsonElement parsed = JsonParser.parseString(read(path));
		assertTrue(parsed.isJsonObject(), path + " is not a JSON object");
		return parsed.getAsJsonObject();
	}

	private static String read(String path) throws IOException {
		try (InputStream in = EngineDataTest.class.getResourceAsStream(path)) {
			assertNotNull(in, "missing classpath resource " + path);
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}
