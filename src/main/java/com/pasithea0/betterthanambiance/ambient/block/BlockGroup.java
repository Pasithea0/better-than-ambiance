package com.pasithea0.betterthanambiance.ambient.block;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.pasithea0.betterthanambiance.ambient.EngineLoadException;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A named set of block ids, the unit conditions and surface sounds talk about: "metal", "foliage", "firefly".
 *
 * <p>A group is written as any union of three keys: {@code ids} (raw numbers, for blocks without a constant or from
 * another mod), {@code blocks} ({@code Blocks} field names) and {@code tags} ({@code BlockTags} field names). The
 * blocks and tags keys are resolved by reflection and only touched when a file actually names one, so a definition
 * that lists ids alone never looks at Minecraft at all.</p>
 */
public final class BlockGroup {
	private final String name;
	private final int[] ids;
	private final Set<Integer> idLookup;

	/** Builds a group straight from ids, without a data file. */
	public BlockGroup(String name, int[] ids) {
		if (name == null || name.isEmpty()) {
			throw new IllegalArgumentException("a blockgroup needs a name");
		}
		if (ids == null || ids.length == 0) {
			throw new IllegalArgumentException("blockgroup '" + name + "' has no ids");
		}
		this.name = name;
		this.ids = ids.clone();
		this.idLookup = new LinkedHashSet<>();
		for (int id : this.ids) {
			this.idLookup.add(id);
		}
	}

	public static BlockGroup parse(String name, JsonObject json) throws EngineLoadException {
		if (json == null) {
			throw new EngineLoadException("blockgroup '" + name + "' is empty");
		}

		Set<Integer> collected = new LinkedHashSet<>();

		JsonArray rawIds = json.getAsJsonArray("ids");
		if (rawIds != null) {
			for (JsonElement element : rawIds) {
				if (element == null || element.isJsonNull()) {
					throw new EngineLoadException("blockgroup '" + name + "' has a null entry in 'ids'");
				}
				collected.add(element.getAsInt());
			}
		}

		JsonArray blocks = json.getAsJsonArray("blocks");
		if (blocks != null) {
			for (JsonElement element : blocks) {
				String field = asName(element, name, "blocks");
				collected.add(BlockReflection.blockId(field, name));
			}
		}

		JsonArray tags = json.getAsJsonArray("tags");
		if (tags != null) {
			for (JsonElement element : tags) {
				String field = asName(element, name, "tags");
				for (int id : BlockReflection.tagBlockIds(field, name)) {
					collected.add(id);
				}
			}
		}

		if (collected.isEmpty()) {
			throw new EngineLoadException(
				"blockgroup '" + name + "' resolves no blocks; give at least one of ids, blocks or tags");
		}

		int[] resolved = new int[collected.size()];
		int index = 0;
		for (int id : collected) {
			resolved[index++] = id;
		}
		return new BlockGroup(name, resolved);
	}

	private static String asName(JsonElement element, String group, String key) throws EngineLoadException {
		if (element == null || element.isJsonNull() || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
			throw new EngineLoadException("blockgroup '" + group + "' has a non-string entry in '" + key + "'");
		}
		return element.getAsString();
	}

	public String name() {
		return name;
	}

	/** The member ids, in the order the file named them. */
	public int[] ids() {
		return ids.clone();
	}

	public boolean contains(int blockId) {
		return idLookup.contains(blockId);
	}

	public int size() {
		return ids.length;
	}

	@Override
	public String toString() {
		return "BlockGroup[" + name + ", " + ids.length + " ids]";
	}
}
