package com.pasithea0.betterthanambiance.ambient.block;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.pasithea0.betterthanambiance.ambient.EngineLoadException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlockGroupTest {
	private static JsonObject json(String text) {
		return JsonParser.parseString(text).getAsJsonObject();
	}

	@Test
	void idsAreTakenAsTheyAre() throws EngineLoadException {
		BlockGroup group = BlockGroup.parse("stone", json("{\"ids\": [10, 11, 12]}"));

		assertEquals("stone", group.name());
		assertEquals(3, group.size());
		assertTrue(group.contains(10));
		assertTrue(group.contains(12));
		assertFalse(group.contains(13));
	}

	@Test
	void idsAreUnionedAndDuplicatesCollapse() throws EngineLoadException {
		BlockGroup group = BlockGroup.parse("stone", json("{\"ids\": [10, 11, 10, 11, 12]}"));

		assertEquals(3, group.size());
		assertTrue(group.contains(10));
		assertTrue(group.contains(12));
	}

	@Test
	void aGroupWithoutIdsIsALoadError() {
		assertThrows(EngineLoadException.class, () -> BlockGroup.parse("stone", json("{}")));
		assertThrows(EngineLoadException.class, () -> BlockGroup.parse("stone", json("{\"ids\": []}")));
	}

	@Test
	void aNullBodyIsALoadError() {
		assertThrows(EngineLoadException.class, () -> BlockGroup.parse("stone", null));
	}

	@Test
	void theIdArrayIsACopy() throws EngineLoadException {
		BlockGroup group = BlockGroup.parse("stone", json("{\"ids\": [10]}"));
		int[] ids = group.ids();
		ids[0] = 99;

		assertTrue(group.contains(10));
	}

	@Test
	void blockGroupsLookUpByNameAndBlock() throws EngineLoadException {
		BlockGroups groups = new BlockGroups(List.of(
			BlockGroup.parse("stone", json("{\"ids\": [10, 11]}")),
			BlockGroup.parse("water", json("{\"ids\": [270]}"))));

		assertEquals(2, groups.size());
		assertEquals(List.of("stone", "water"), groups.names());
		assertTrue(groups.contains("stone", 11));
		assertFalse(groups.contains("stone", 270));
		assertTrue(groups.contains("water", 270));
		assertFalse(groups.contains("lava", 270));
		assertNull(groups.get("lava"));
	}
}
