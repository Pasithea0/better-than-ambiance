package com.pasithea0.betterthanambiance.underwater;

import com.pasithea0.betterthanambiance.sound.AmbianceSounds;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The one-shot underwater sounds, each with the base volume it was mixed at and the group that schedules it.
 *
 * <p>The looping ambience bed is not part of this table: it is started once, kept alive by the layer and has its own
 * base volume there.
 */
public enum UnderwaterSound {
	BUBBLES_1(AmbianceSounds.BUBBLES_1, 1.0f, Group.ADDITION),
	BUBBLES_2(AmbianceSounds.BUBBLES_2, 1.0f, Group.ADDITION),
	BUBBLES_3(AmbianceSounds.BUBBLES_3, 1.0f, Group.ADDITION),
	BUBBLES_4(AmbianceSounds.BUBBLES_4, 1.0f, Group.ADDITION),
	BUBBLES_5(AmbianceSounds.BUBBLES_5, 1.0f, Group.ADDITION),
	BUBBLES_6(AmbianceSounds.BUBBLES_6, 1.0f, Group.ADDITION),
	UNDERWATER_ANIMAL_1(AmbianceSounds.UNDERWATER_ANIMAL_1, 1.0f, Group.ADDITION),

	BASS_WHALE_1(AmbianceSounds.UNDERWATER_BASS_WHALE_1, 0.45f, Group.RARE),
	BASS_WHALE_2(AmbianceSounds.UNDERWATER_BASS_WHALE_2, 0.50f, Group.RARE),
	CRACKLES_1(AmbianceSounds.UNDERWATER_CRACKLES_1, 0.70f, Group.RARE),
	CRACKLES_2(AmbianceSounds.UNDERWATER_CRACKLES_2, 1.0f, Group.RARE),
	DRIPLETS_1(AmbianceSounds.UNDERWATER_DRIPLETS_1, 0.50f, Group.RARE),
	DRIPLETS_2(AmbianceSounds.UNDERWATER_DRIPLETS_2, 0.50f, Group.RARE),
	EARTH_CRACK(AmbianceSounds.UNDERWATER_EARTH_CRACK, 1.0f, Group.RARE),
	UNDERWATER_ANIMAL_2(AmbianceSounds.UNDERWATER_ANIMAL_2, 1.0f, Group.RARE),

	DARK_1(AmbianceSounds.UNDERWATER_DARK_1, 1.0f, Group.ULTRA_RARE),
	DARK_2(AmbianceSounds.UNDERWATER_DARK_2, 0.70f, Group.ULTRA_RARE),
	DARK_3(AmbianceSounds.UNDERWATER_DARK_3, 1.0f, Group.ULTRA_RARE),
	DARK_4(AmbianceSounds.UNDERWATER_DARK_4, 1.0f, Group.ULTRA_RARE);

	private final String id;
	private final float baseVolume;
	private final Group group;

	UnderwaterSound(String id, float baseVolume, Group group) {
		this.id = id;
		this.baseVolume = baseVolume;
		this.group = group;
	}

	/** The sound event id, as declared in sounds.json. */
	public String id() {
		return id;
	}

	/** The mixed volume of this sound, before the option and the depth are applied. */
	public float baseVolume() {
		return baseVolume;
	}

	public Group group() {
		return group;
	}

	/** Every sound scheduled by a group, in declaration order. */
	public static List<UnderwaterSound> of(Group group) {
		return Grouped.BY_GROUP.get(group);
	}

	/** A uniformly random sound of a group, or null when the group is empty. */
	public static UnderwaterSound random(Group group, Random random) {
		List<UnderwaterSound> sounds = of(group);
		if (sounds == null || sounds.isEmpty()) {
			return null;
		}
		return sounds.get(random.nextInt(sounds.size()));
	}

	/**
	 * How often a group is allowed to fire and the quiet gap between attempts, in ticks. The chance is rolled once per
	 * cooldown expiry, so it is the probability that a given attempt actually plays something.
	 */
	public enum Group {
		ADDITION(0.70f, 80, 140),
		RARE(0.09f, 160, 260),
		ULTRA_RARE(0.01f, 320, 520);

		private final float chance;
		private final int minIntervalTicks;
		private final int maxIntervalTicks;

		Group(float chance, int minIntervalTicks, int maxIntervalTicks) {
			this.chance = chance;
			this.minIntervalTicks = minIntervalTicks;
			this.maxIntervalTicks = maxIntervalTicks;
		}

		public float chance() {
			return chance;
		}

		public int minIntervalTicks() {
			return minIntervalTicks;
		}

		public int maxIntervalTicks() {
			return maxIntervalTicks;
		}
	}

	/** Grouped view, built once after the constants exist. */
	private static final class Grouped {
		private static final Map<Group, List<UnderwaterSound>> BY_GROUP = build();

		private static Map<Group, List<UnderwaterSound>> build() {
			Map<Group, List<UnderwaterSound>> mutable = new EnumMap<>(Group.class);
			for (Group group : Group.values()) {
				mutable.put(group, new ArrayList<>());
			}
			for (UnderwaterSound sound : UnderwaterSound.values()) {
				mutable.get(sound.group).add(sound);
			}
			Map<Group, List<UnderwaterSound>> frozen = new EnumMap<>(Group.class);
			for (Map.Entry<Group, List<UnderwaterSound>> entry : mutable.entrySet()) {
				frozen.put(entry.getKey(), List.copyOf(entry.getValue()));
			}
			return frozen;
		}
	}
}
