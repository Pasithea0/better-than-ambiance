package com.pasithea0.betterthanambiance.ambient.block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every blockgroup of one engine, keyed by the name the data files use.
 */
public final class BlockGroups {
	private final Map<String, BlockGroup> byName;

	public BlockGroups(List<BlockGroup> groups) {
		Map<String, BlockGroup> resolved = new LinkedHashMap<>();
		for (BlockGroup group : groups) {
			BlockGroup previous = resolved.put(group.name(), group);
			if (previous != null) {
				throw new IllegalArgumentException("duplicate blockgroup name: " + group.name());
			}
		}
		this.byName = Collections.unmodifiableMap(resolved);
	}

	/** The group with this name, or null when no such group was loaded. */
	public BlockGroup get(String name) {
		return name != null ? byName.get(name) : null;
	}

	/** True when the named group was loaded and holds this block id. */
	public boolean contains(String name, int blockId) {
		BlockGroup group = get(name);
		return group != null && group.contains(blockId);
	}

	/** Group names, in load order. */
	public List<String> names() {
		return new ArrayList<>(byName.keySet());
	}

	public int size() {
		return byName.size();
	}
}
