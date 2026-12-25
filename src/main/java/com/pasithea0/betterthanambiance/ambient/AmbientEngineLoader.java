package com.pasithea0.betterthanambiance.ambient;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.pasithea0.betterthanambiance.BetterThanAmbiance;
import com.pasithea0.betterthanambiance.ambient.block.BlockGroup;
import com.pasithea0.betterthanambiance.ambient.block.BlockGroups;
import com.pasithea0.betterthanambiance.ambient.region.Region;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads an engine, its blockgroups and its regions from a resource tree.
 *
 * <p>The tree is exactly the one described in {@code docs/ENGINE.md}:</p>
 * <pre>
 * ambient/config.json                      which engines exist, which is default
 * ambient/&lt;name&gt;/engine.json              the engine numbers and the file lists
 * ambient/&lt;name&gt;/blockgroups/&lt;group&gt;.json what each blockgroup contains
 * ambient/&lt;name&gt;/regions/&lt;region&gt;.json   one condition plus its sounds
 * </pre>
 *
 * <p>Files are listed explicitly rather than discovered by scanning a directory, so a typo or a forgotten file is a
 * {@link EngineLoadException} naming the file, never a definition that silently does not exist. Every message carries
 * the path it came from.</p>
 *
 * <p>{@link ResourceReader} exists so the loader can be tested against a fixture tree in memory, and so a future pack
 * could read the same files from a zip or a folder without touching this class.</p>
 */
public final class AmbientEngineLoader {
	private static final Gson GSON = new Gson();

	private static final String CONFIG_PATH = "ambient/config.json";
	private static final String RESOURCE_ROOT = "/assets/betterthanambiance/";
	private static final String MOD_ID = "betterthanambiance";

	/** Reader used in the game: resolves paths against the mod's own resource root. */
	private static final ResourceReader CLASSPATH = new ClasspathResourceReader();

	private AmbientEngineLoader() {
	}

	/** Reads one text file by its engine-relative path. */
	public interface ResourceReader {
		String read(String path) throws IOException;
	}

	/** Reads {@code /assets/betterthanambiance/<path>} from the classpath or the mod jar. */
	public static final class ClasspathResourceReader implements ResourceReader {
		@Override
		public String read(String path) throws IOException {
			String resource = RESOURCE_ROOT + path;
			try (InputStream in = AmbientEngineLoader.class.getResourceAsStream(resource)) {
				if (in == null) {
					throw new IOException("missing resource " + resource);
				}
				return new String(in.readAllBytes(), StandardCharsets.UTF_8);
			}
		}

		@Override
		public String toString() {
			return "classpath:" + RESOURCE_ROOT;
		}
	}

	/** The reader used in the game. */
	public static ResourceReader classpath() {
		return CLASSPATH;
	}

	/** Loads an engine from the mod's own resources. */
	public static AmbientEngine load(String name) throws EngineLoadException {
		return load(CLASSPATH, name);
	}

	/**
	 * Loads the named engine: config check, engine file, each listed blockgroup, each listed region. Nothing is
	 * silently skipped; the first problem aborts the load with a message naming the file.
	 */
	public static AmbientEngine load(ResourceReader reader, String name) throws EngineLoadException {
		if (reader == null) {
			throw new EngineLoadException("no resource reader was given");
		}
		if (name == null || name.isEmpty()) {
			throw new EngineLoadException("no engine name was given");
		}

		List<String> engines = validateConfig(reader, name);

		String enginePath = "ambient/" + name + "/engine.json";
		AmbientEngine engine = parse(reader, enginePath, AmbientEngine.class);

		List<BlockGroup> groups = new ArrayList<>();
		for (String groupName : engine.blockGroupFileNames()) {
			if (groupName == null || groupName.isEmpty()) {
				throw new EngineLoadException(enginePath + ": 'blockgroups' contains an empty entry");
			}
			String path = "ambient/" + name + "/blockgroups/" + groupName + ".json";
			JsonObject json = readJson(reader, path);
			try {
				groups.add(BlockGroup.parse(groupName, json));
			} catch (EngineLoadException e) {
				throw new EngineLoadException(path + ": " + e.getMessage(), e);
			}
		}
		BlockGroups blockGroups = new BlockGroups(groups);

		List<Region> regions = new ArrayList<>();
		for (String regionName : engine.regionFileNames()) {
			if (regionName == null || regionName.isEmpty()) {
				throw new EngineLoadException(enginePath + ": 'regions' contains an empty entry");
			}
			String path = "ambient/" + name + "/regions/" + regionName + ".json";
			Region region = parse(reader, path, Region.class);
			try {
				region.init(blockGroups);
			} catch (EngineLoadException e) {
				throw new EngineLoadException(path + ": " + e.getMessage(), e);
			}
			regions.add(region);
		}
		if (regions.isEmpty()) {
			throw new EngineLoadException(enginePath + ": lists no regions, so the engine would do nothing");
		}

		engine.bind(name, blockGroups, regions);
		logLoaded(engine, regions.size(), blockGroups.size());
		return engine;
	}

	/**
	 * Logs the one startup line through the mod's own logger.
	 *
	 * <p>The reference is wrapped because loading the engine is unit tested in a plain JVM, where the mod initialiser
	 * never ran and touching it throws a {@link LinkageError}. Outside the game the same log4j logger is fetched by
	 * name instead, so the line is identical either way and a test does not depend on Minecraft.</p>
	 */
	private static void logLoaded(AmbientEngine engine, int regionCount, int blockGroupCount) {
		String format = "Loaded ambient engine '{}' v{}: {} regions, {} blockgroups";
		try {
			BetterThanAmbiance.LOGGER.info(format, engine.name(), engine.version(), regionCount, blockGroupCount);
		} catch (LinkageError e) {
			LoggerFactory.getLogger(MOD_ID).info(format, engine.name(), engine.version(), regionCount, blockGroupCount);
		}
	}

	private static List<String> validateConfig(ResourceReader reader, String name) throws EngineLoadException {
		JsonObject config = readJson(reader, CONFIG_PATH);
		List<String> engines = stringArray(config, "engines", CONFIG_PATH);
		if (engines.isEmpty()) {
			throw new EngineLoadException(CONFIG_PATH + ": 'engines' lists no engines");
		}
		if (!engines.contains(name)) {
			throw new EngineLoadException(CONFIG_PATH + ": engine '" + name + "' is not listed in 'engines' " + engines);
		}

		String defaultEngine = string(config, "default-engine", CONFIG_PATH);
		if (defaultEngine == null || defaultEngine.isEmpty()) {
			throw new EngineLoadException(CONFIG_PATH + ": no 'default-engine'");
		}
		if (!engines.contains(defaultEngine)) {
			throw new EngineLoadException(CONFIG_PATH + ": 'default-engine' names '" + defaultEngine
				+ "', which is not in 'engines' " + engines);
		}
		return engines;
	}

	private static JsonObject readJson(ResourceReader reader, String path) throws EngineLoadException {
		String text = readText(reader, path);
		try {
			JsonElement element = JsonParser.parseString(text);
			if (element == null || !element.isJsonObject()) {
				throw new EngineLoadException(path + ": expected a JSON object");
			}
			return element.getAsJsonObject();
		} catch (JsonParseException e) {
			throw new EngineLoadException(path + ": not valid JSON (" + e.getMessage() + ")", e);
		}
	}

	private static <T> T parse(ResourceReader reader, String path, Class<T> type) throws EngineLoadException {
		String text = readText(reader, path);
		try {
			T parsed = GSON.fromJson(text, type);
			if (parsed == null) {
				throw new EngineLoadException(path + ": file is empty");
			}
			return parsed;
		} catch (JsonParseException e) {
			throw new EngineLoadException(path + ": not valid JSON (" + e.getMessage() + ")", e);
		}
	}

	private static String readText(ResourceReader reader, String path) throws EngineLoadException {
		try {
			String text = reader.read(path);
			if (text == null) {
				throw new EngineLoadException("missing required file: " + path);
			}
			return text;
		} catch (IOException e) {
			throw new EngineLoadException("cannot read " + path + ": " + e.getMessage(), e);
		}
	}

	private static List<String> stringArray(JsonObject json, String key, String path) throws EngineLoadException {
		JsonArray array = json.getAsJsonArray(key);
		List<String> values = new ArrayList<>();
		if (array == null) {
			return values;
		}
		for (JsonElement element : array) {
			if (element == null || element.isJsonNull() || !element.isJsonPrimitive()
				|| !element.getAsJsonPrimitive().isString()) {
				throw new EngineLoadException(path + ": '" + key + "' has a non-string entry");
			}
			values.add(element.getAsString());
		}
		return values;
	}

	private static String string(JsonObject json, String key, String path) throws EngineLoadException {
		JsonElement element = json.get(key);
		if (element == null || element.isJsonNull()) {
			return null;
		}
		if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
			throw new EngineLoadException(path + ": '" + key + "' is not a string");
		}
		return element.getAsString();
	}
}
