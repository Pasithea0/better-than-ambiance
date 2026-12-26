package com.pasithea0.betterthanambiance.ambient.condition;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.pasithea0.betterthanambiance.ambient.EngineLoadException;
import com.pasithea0.betterthanambiance.ambient.OptionLookup;
import com.pasithea0.betterthanambiance.ambient.block.BlockGroup;
import com.pasithea0.betterthanambiance.ambient.block.BlockGroups;
import com.pasithea0.betterthanambiance.ambient.environment.Environment;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConditionTest {
	private static final double EPSILON = 1.0e-9;

	private static final BlockGroups GROUPS = groups();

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

	private static BlockGroups groups() {
		try {
			BlockGroup stone = BlockGroup.parse("stone", json("{\"ids\": [10, 11]}"));
			BlockGroup water = BlockGroup.parse("water", json("{\"ids\": [270, 271]}"));
			return new BlockGroups(List.of(stone, water));
		} catch (EngineLoadException e) {
			throw new AssertionError("fixture blockgroups must parse", e);
		}
	}

	private static JsonObject json(String text) {
		return JsonParser.parseString(text).getAsJsonObject();
	}

	private static OptionLookup muting(String id) {
		return new OptionLookup() {
			@Override
			public float volume(String other) {
				return 1.0f;
			}

			@Override
			public boolean enabled(String other) {
				return !id.equals(other);
			}
		};
	}

	private static Condition ready(Condition condition) {
		try {
			condition.init(GROUPS);
		} catch (EngineLoadException e) {
			throw new AssertionError("condition should resolve", e);
		}
		return condition;
	}

	@Test
	void anEmptyConditionAcceptsEverything() {
		Selection selection = ready(new Condition()).evaluate(Environment.builder().build(), EVERYTHING_ON);

		assertNotNull(selection);
		assertEquals(1.0, selection.volume(), EPSILON);
	}

	@Test
	void alwaysSkipsEveryOtherTest() {
		Condition condition = new Condition();
		condition.always = true;
		condition.biomeType = "underground";
		condition.day = true;

		Selection selection = ready(condition).evaluate(Environment.builder().biomeType("surface").night(true).build(),
			EVERYTHING_ON);

		assertNotNull(selection);
		assertEquals(1.0, selection.volume(), EPSILON);
	}

	@Test
	void aDisabledMuteOptionFailsTheCondition() {
		Condition condition = new Condition();
		condition.muteOption = "betterthanambiance.underwaterEnabled";

		assertNull(ready(condition).evaluate(Environment.builder().build(),
			muting("betterthanambiance.underwaterEnabled")));
	}

	@Test
	void anEnabledMuteOptionLetsTheConditionPass() {
		Condition condition = new Condition();
		condition.muteOption = "betterthanambiance.underwaterEnabled";

		assertNotNull(ready(condition).evaluate(Environment.builder().build(), EVERYTHING_ON));
	}

	@Test
	void theWeatherMustMatch() {
		Condition rain = new Condition();
		rain.weather = new String[]{"rain"};

		assertNotNull(ready(rain).evaluate(Environment.builder().raining(true).build(), EVERYTHING_ON));
		assertNull(ready(rain).evaluate(Environment.builder().snowing(true).build(), EVERYTHING_ON));
	}

	@Test
	void stormOnlyPassesWhileStorming() {
		Condition storm = new Condition();
		storm.weather = new String[]{"storm"};

		assertNull(ready(storm).evaluate(Environment.builder().raining(true).build(), EVERYTHING_ON));
		assertNotNull(ready(storm).evaluate(Environment.builder().raining(true).storming(true).build(), EVERYTHING_ON));
	}

	@Test
	void clearNeedsEveryWeatherFlagOff() {
		Condition clear = new Condition();
		clear.weather = new String[]{"clear"};

		assertNotNull(ready(clear).evaluate(Environment.builder().build(), EVERYTHING_ON));
		assertNull(ready(clear).evaluate(Environment.builder().raining(true).build(), EVERYTHING_ON));
	}

	@Test
	void anyListedWeatherNameIsEnough() {
		Condition weather = new Condition();
		weather.weather = new String[]{"rain", "snow"};

		assertNotNull(ready(weather).evaluate(Environment.builder().snowing(true).build(), EVERYTHING_ON));
	}

	@Test
	void dayComparesAgainstNight() {
		Condition byDay = new Condition();
		byDay.day = true;

		assertNotNull(ready(byDay).evaluate(Environment.builder().night(false).build(), EVERYTHING_ON));
		assertNull(ready(byDay).evaluate(Environment.builder().night(true).build(), EVERYTHING_ON));

		Condition byNight = new Condition();
		byNight.day = false;

		assertNotNull(ready(byNight).evaluate(Environment.builder().night(true).build(), EVERYTHING_ON));
		assertNull(ready(byNight).evaluate(Environment.builder().night(false).build(), EVERYTHING_ON));
	}

	@Test
	void aRangeMultipliesIntoTheSelection() {
		Condition condition = new Condition();
		condition.weatherIntensity = new Range(0.2, null, 0.2);
		condition.volume = 0.5;

		Selection selection = ready(condition).evaluate(Environment.builder().weatherIntensity(0.1).build(),
			EVERYTHING_ON);

		assertNotNull(selection);
		assertEquals(0.25, selection.volume(), EPSILON);
	}

	@Test
	void aFeatureMustBePresent() {
		Condition condition = new Condition();
		condition.features = new FeatureRange[]{new FeatureRange("water", 0.05, null, null)};

		assertNotNull(ready(condition).evaluate(Environment.builder().feature("water", 0.3).build(), EVERYTHING_ON));
		assertNull(ready(condition).evaluate(Environment.builder().build(), EVERYTHING_ON));
	}

	@Test
	void aBadFeatureMustBeWeakEnough() {
		Condition condition = new Condition();
		condition.badFeatures = new FeatureRange[]{new FeatureRange("water", null, 0.2, 0.2)};

		assertNotNull(ready(condition).evaluate(Environment.builder().feature("water", 0.1).build(), EVERYTHING_ON));
		assertNull(ready(condition).evaluate(Environment.builder().feature("water", 0.6).build(), EVERYTHING_ON));
	}

	@Test
	void standingOnMatchesTheBlockBelowThePlayer() {
		Condition condition = new Condition();
		condition.standingOn = "stone";

		assertNotNull(ready(condition).evaluate(Environment.builder().standingOnBlockId(10).build(), EVERYTHING_ON));
		assertNull(ready(condition).evaluate(Environment.builder().standingOnBlockId(12).build(), EVERYTHING_ON));
		assertNull(ready(condition).evaluate(Environment.builder().standingOnBlockId(0).build(), EVERYTHING_ON));
	}

	@Test
	void aBiomeMatchesBySuffix() {
		Condition condition = new Condition();
		condition.biomes = new String[]{"plains"};

		Selection selection = ready(condition).evaluate(Environment.builder()
			.biomeVolume("minecraft:plains", 0.7)
			.build(), EVERYTHING_ON);

		assertNotNull(selection);
		assertEquals(0.7, selection.volume(), EPSILON);

		assertNull(ready(condition).evaluate(Environment.builder().biomeVolume("minecraft:desert", 0.7).build(),
			EVERYTHING_ON));
	}

	@Test
	void theHighestMatchingBiomeVolumeWins() {
		Condition condition = new Condition();
		condition.biomes = new String[]{"plains", "minecraft:plains"};

		Selection selection = ready(condition).evaluate(Environment.builder()
			.biomeVolume("minecraft:plains", 0.2)
			.biomeVolume("betterthanadventure:plains", 0.9)
			.build(), EVERYTHING_ON);

		assertNotNull(selection);
		assertEquals(0.9, selection.volume(), EPSILON);
	}

	@Test
	void aBadBiomeWithVolumeFailsTheCondition() {
		Condition condition = new Condition();
		condition.badBiomes = new String[]{"ocean"};

		assertNull(ready(condition).evaluate(Environment.builder().biomeVolume("minecraft:ocean", 0.3).build(),
			EVERYTHING_ON));
		assertNotNull(ready(condition).evaluate(Environment.builder().biomeVolume("minecraft:ocean", 0.0).build(),
			EVERYTHING_ON));
		assertNotNull(ready(condition).evaluate(Environment.builder().biomeVolume("minecraft:plains", 0.3).build(),
			EVERYTHING_ON));
	}

	@Test
	void aRangeThatFallsToZeroFailsTheCondition() {
		Condition condition = new Condition();
		condition.height = new Range(100.0, null, 10.0);

		assertNull(ready(condition).evaluate(Environment.builder().absoluteHeight(50).build(), EVERYTHING_ON));
	}

	@Test
	void everyRangeFieldIsTestedAgainstItsEnvironmentValue() {
		Condition condition = new Condition();
		condition.underwater = new Range(0.0, 0.0, null);
		condition.relativeHeight = new Range(1.0, 2.0, null);
		condition.light = new Range(0.0, 3.0, null);
		condition.blockLight = new Range(0.0, 3.0, null);
		condition.skyLight = new Range(0.0, 3.0, null);
		condition.air = new Range(0.5, null, null);
		condition.sky = new Range(0.5, null, null);
		condition.temperature = new Range(0.2, 1.0, null);

		Environment inside = Environment.builder()
			.underwater(0)
			.relativeHeight(1.5)
			.fullLight(2)
			.blockLight(2)
			.skyLight(2)
			.air(0.8)
			.sky(0.8)
			.temperature(0.6)
			.build();
		assertNotNull(ready(condition).evaluate(inside, EVERYTHING_ON));

		assertNull(ready(condition).evaluate(Environment.builder().underwater(3).relativeHeight(1.5).fullLight(2)
			.blockLight(2).skyLight(2).air(0.8).sky(0.8).temperature(0.6).build(), EVERYTHING_ON));
		assertNull(ready(condition).evaluate(Environment.builder().underwater(0).relativeHeight(0.0).fullLight(2)
			.blockLight(2).skyLight(2).air(0.8).sky(0.8).temperature(0.6).build(), EVERYTHING_ON));
	}

	@Test
	void theVolumeFieldMultipliesLast() {
		Condition condition = new Condition();
		condition.volume = 0.4;

		Selection selection = ready(condition).evaluate(Environment.builder().build(), EVERYTHING_ON);

		assertNotNull(selection);
		assertEquals(0.4, selection.volume(), EPSILON);
	}

	@Test
	void anUnknownFeatureGroupIsALoadError() {
		Condition condition = new Condition();
		condition.features = new FeatureRange[]{new FeatureRange("lava", 0.5, null, null)};

		assertThrows(EngineLoadException.class, () -> condition.init(GROUPS));
	}

	@Test
	void anUnknownStandingOnGroupIsALoadError() {
		Condition condition = new Condition();
		condition.standingOn = "lava";

		assertThrows(EngineLoadException.class, () -> condition.init(GROUPS));
	}

	@Test
	void anUnknownWeatherNameIsALoadError() {
		Condition condition = new Condition();
		condition.weather = new String[]{"fog"};

		assertThrows(EngineLoadException.class, () -> condition.init(GROUPS));
	}

	@Test
	void aSeasonGateOnlyAcceptsItsSeasons() {
		Condition condition = new Condition();
		condition.seasons = new String[]{"spring", "summer"};

		assertNotNull(condition.evaluate(Environment.builder().season("spring").build(), EVERYTHING_ON));
		assertNull(condition.evaluate(Environment.builder().season("winter").build(), EVERYTHING_ON),
			"winter must not pass a spring and summer gate");
	}

	@Test
	void anUnknownSeasonNameIsALoadError() {
		Condition condition = new Condition();
		condition.seasons = new String[]{"monsoon"};

		assertThrows(EngineLoadException.class, () -> condition.init(GROUPS));
	}

	@Test
	void aRoofGateSeparatesIndoorFromOutdoor() {
		Condition outside = new Condition();
		outside.roofed = false;

		assertNotNull(outside.evaluate(Environment.builder().roofed(false).build(), EVERYTHING_ON));
		assertNull(outside.evaluate(Environment.builder().roofed(true).build(), EVERYTHING_ON),
			"an outdoor only region must not play under a roof");
	}

	@Test
	void aBiomeCategoryGateOnlyAcceptsItsCategories() {
		Condition condition = new Condition();
		condition.biomeCategory = new String[]{"jungle"};

		assertNotNull(condition.evaluate(Environment.builder().biomeCategory("jungle").build(), EVERYTHING_ON));
		assertNull(condition.evaluate(Environment.builder().biomeCategory("desert").build(), EVERYTHING_ON),
			"jungle birds must not follow the player into a desert");
	}

	@Test
	void anUnknownBiomeCategoryIsALoadError() {
		Condition condition = new Condition();
		condition.biomeCategory = new String[]{"badlands"};

		assertThrows(EngineLoadException.class, () -> condition.init(GROUPS));
	}
}
