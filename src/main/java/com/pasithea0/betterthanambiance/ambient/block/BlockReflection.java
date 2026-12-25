package com.pasithea0.betterthanambiance.ambient.block;

import com.pasithea0.betterthanambiance.ambient.EngineLoadException;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Resolves block constants and tags by reflection, so the engine model carries no Minecraft imports and can be loaded
 * and tested in a plain JVM.
 *
 * <p>Nothing here touches Minecraft until a blockgroup file actually names a {@code blocks} or {@code tags} entry, and
 * Minecraft's own classes are looked up by name at that moment. That is why loading an engine is not part of mod
 * initialisation: {@code Blocks} has not been filled in yet then. The runtime loads the engine on the first client
 * tick instead.</p>
 */
final class BlockReflection {
	private static final String BLOCKS_CLASS = "net.minecraft.core.block.Blocks";
	private static final String BLOCK_CLASS = "net.minecraft.core.block.Block";
	private static final String BLOCK_TAGS_CLASS = "net.minecraft.core.block.tag.BlockTags";
	private static final String TAG_CLASS = "net.minecraft.core.data.tag.Tag";

	private BlockReflection() {
	}

	/** Id of the block held by a {@code Blocks} field, by field name. */
	static int blockId(String fieldName, String group) throws EngineLoadException {
		Object block = blocksField(fieldName, group);
		try {
			return idOf(block);
		} catch (ReflectiveOperationException e) {
			throw new EngineLoadException(
				"blockgroup '" + group + "' cannot read the id of Blocks." + fieldName, e);
		}
	}

	/** Every block id in the given {@code BlockTags} tag, in {@code Blocks.blocksList} order. */
	static int[] tagBlockIds(String tagName, String group) throws EngineLoadException {
		Class<?> tagClass = loadClass(TAG_CLASS, group, "tags");
		Object tag = staticField(BLOCK_TAGS_CLASS, tagName, group, "tags");

		Object blocksList = staticField(BLOCKS_CLASS, "blocksList", group, "tags");
		if (!(blocksList instanceof Object[] blocks)) {
			throw new EngineLoadException("Blocks.blocksList is not an array; cannot expand tag '" + tagName
				+ "' for blockgroup '" + group + "'");
		}

		Method contains = membershipMethod(tagClass, group, tagName);
		List<Integer> ids = new ArrayList<>();
		try {
			for (Object block : blocks) {
				if (block == null) {
					continue;
				}
				Object member = contains.invoke(block, tag);
				if (Boolean.TRUE.equals(member)) {
					ids.add(idOf(block));
				}
			}
		} catch (ReflectiveOperationException e) {
			throw new EngineLoadException(
				"blockgroup '" + group + "' cannot expand tag '" + tagName + "'", e);
		}

		int[] resolved = new int[ids.size()];
		for (int index = 0; index < ids.size(); index++) {
			resolved[index] = ids.get(index);
		}
		return resolved;
	}

	private static Object blocksField(String fieldName, String group) throws EngineLoadException {
		Object block = staticField(BLOCKS_CLASS, fieldName, group, "blocks");
		if (block == null) {
			throw new EngineLoadException("blockgroup '" + group + "' names Blocks." + fieldName + ", which is null");
		}
		return block;
	}

	private static Object staticField(String className, String fieldName, String group, String key) throws EngineLoadException {
		Class<?> owner = loadClass(className, group, key);
		try {
			Field field = owner.getField(fieldName);
			return field.get(null);
		} catch (NoSuchFieldException e) {
			throw new EngineLoadException(
				"blockgroup '" + group + "' names unknown " + key + " entry '" + fieldName + "' in " + className, e);
		} catch (ReflectiveOperationException e) {
			throw new EngineLoadException(
				"blockgroup '" + group + "' cannot read " + className + "." + fieldName, e);
		}
	}

	private static Method membershipMethod(Class<?> tagClass, String group, String tagName) throws EngineLoadException {
		Class<?> blockClass = loadClass(BLOCK_CLASS, group, "tags");
		try {
			return blockClass.getMethod("isIn", tagClass);
		} catch (NoSuchMethodException ignored) {
			// Older BTA called the same test hasTag; accept either name.
			try {
				return blockClass.getMethod("hasTag", tagClass);
			} catch (NoSuchMethodException e) {
				throw new EngineLoadException(
					"blockgroup '" + group + "' cannot match tag '" + tagName + "': Block has no isIn/hasTag", e);
			}
		}
	}

	private static int idOf(Object block) throws ReflectiveOperationException {
		Method id = block.getClass().getMethod("id");
		return ((Number) id.invoke(block)).intValue();
	}

	private static Class<?> loadClass(String className, String group, String key) throws EngineLoadException {
		try {
			return Class.forName(className);
		} catch (ClassNotFoundException e) {
			throw new EngineLoadException(
				"blockgroup '" + group + "' uses '" + key + "', but " + className + " is not on the classpath", e);
		}
	}
}
