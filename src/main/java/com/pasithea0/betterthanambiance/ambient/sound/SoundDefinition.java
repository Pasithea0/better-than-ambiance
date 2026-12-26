package com.pasithea0.betterthanambiance.ambient.sound;

import com.google.gson.annotations.SerializedName;
import com.pasithea0.betterthanambiance.ambient.AmbientEngine;
import com.pasithea0.betterthanambiance.ambient.EngineLoadException;
import com.pasithea0.betterthanambiance.ambient.block.BlockGroup;
import com.pasithea0.betterthanambiance.ambient.block.BlockGroups;
import com.pasithea0.betterthanambiance.ambient.condition.Condition;
import com.pasithea0.betterthanambiance.ambient.condition.Range;

import java.util.Locale;

/**
 * One playable sound of a region, as written in a region file.
 *
 * <p>The definition says what to play and when; it holds no state. The sound layer owns one channel per definition and
 * fades that channel toward the volume the condition chain yields.</p>
 *
 * <p>A definition may have no open files at all as long as it has muffled ones: wood rain is silent on an exposed
 * surface and muffled under a roof, so {@link #hasUncoveredFiles()} tells the sound layer to skip the open state.</p>
 */
public final class SoundDefinition {
	public static final String POSITION_PLAYER = "player";
	public static final String POSITION_SURFACE = "surface";
	public static final String POSITION_NEARBY = "nearby";

	/** A one-shot that names no pause waits this long, so a due sound is re-checked once a second, not every tick. */
	private static final double ONE_SHOT_DEFAULT_PAUSE = 20.0;

	/** A sound with no per-sound fade falls back to the engine's default of 0.005 per tick. */
	private static final double DEFAULT_FADE = 0.005;

	public String name;
	public String[] files;
	public Muffled muffled;
	public Double volume;
	public Range pitch;
	@SerializedName("volume-option")
	public String volumeOption;
	@SerializedName("mute-option")
	public String muteOption;
	public String category;
	public String position;
	public String blocks;
	/**
	 * Ticks of silence after this sound ends. Naming no pause makes the sound continuous: the next file follows on the
	 * next tick, which is how the sea, the wind and the rain beds stay unbroken. {@code interval} is the old name and
	 * still parses.
	 */
	@SerializedName(value = "pause", alternate = {"interval"})
	public Range pause;
	public Double chance;
	public Boolean loop;
	public Integer transition;
	public Integer length;
	@SerializedName(value = "fade-in", alternate = {"fadeIn"})
	public Integer fadeIn;
	@SerializedName(value = "fade-out", alternate = {"fadeOut"})
	public Integer fadeOut;
	@SerializedName("distance-falloff")
	public Boolean distanceFalloff;
	public Integer offset;
	@SerializedName("fade-volume")
	public Double fadeVolume;
	@SerializedName("fade-in-volume")
	public Double fadeInVolume;
	@SerializedName("fade-out-volume")
	public Double fadeOutVolume;
	public Condition condition;

	private transient BlockGroup surfaceGroup;

	/** The muffled alternative of a sound, played when a positional surface is covered. */
	public static final class Muffled {
		public String[] files;
		@SerializedName("volume-option")
		public String volumeOption;

		public Muffled() {
		}

		public Muffled(String[] files, String volumeOption) {
			this.files = files;
			this.volumeOption = volumeOption;
		}

		public String[] files() {
			return files != null ? files.clone() : new String[0];
		}

		public String volumeOption() {
			return volumeOption;
		}
	}

	/**
	 * Validates the definition and resolves the blockgroup a surface sound lands on. Called once by the loader; every
	 * problem is reported instead of leaving a sound that can never play.
	 */
	public void init(BlockGroups groups) throws EngineLoadException {
		if (name == null || name.isEmpty()) {
			throw new EngineLoadException("a sound definition has no name");
		}
		if (!hasUncoveredFiles() && !hasMuffledFiles()) {
			throw new EngineLoadException("sound '" + name + "' has no files (and no muffled files)");
		}

		String where = positionName();
		if (!POSITION_PLAYER.equals(where) && !POSITION_SURFACE.equals(where) && !POSITION_NEARBY.equals(where)) {
			throw new EngineLoadException("sound '" + name + "' has unknown position '" + position
				+ "'; expected player, surface or nearby");
		}
		if (POSITION_SURFACE.equals(where) && !hasBlocks()) {
			throw new EngineLoadException("sound '" + name + "' has position surface but names no 'blocks' group");
		}

		if (hasBlocks()) {
			if (groups == null) {
				throw new EngineLoadException("sound '" + name + "' names blockgroup '" + blocks
					+ "', but no blockgroups were loaded");
			}
			BlockGroup group = groups.get(blocks);
			if (group == null) {
				throw new EngineLoadException("sound '" + name + "' names unknown blockgroup '" + blocks + "'");
			}
			surfaceGroup = group;
		} else {
			surfaceGroup = null;
		}

		if (condition != null) {
			condition.init(groups);
		}
	}

	public String name() {
		return name;
	}

	public String[] files() {
		return files != null ? files.clone() : new String[0];
	}

	/** True when the sound has open-air files; false for a muffled-only sound such as wood rain. */
	public boolean hasUncoveredFiles() {
		return files != null && files.length > 0;
	}

	/** True when the sound has muffled files to fall back to under a cover. */
	public boolean hasMuffledFiles() {
		return muffled != null && muffled.files != null && muffled.files.length > 0;
	}

	public Muffled muffled() {
		return muffled;
	}

	public double volume() {
		return volume != null ? volume : 1.0;
	}

	public Range pitch() {
		return pitch;
	}

	public String volumeOption() {
		return volumeOption;
	}

	public String muteOption() {
		return muteOption;
	}

	public String category() {
		return category != null ? category : "world";
	}

	/** One of {@code player}, {@code surface}, {@code nearby}. */
	public String position() {
		return positionName();
	}

	private String positionName() {
		return position != null ? position.toLowerCase(Locale.ROOT) : POSITION_PLAYER;
	}

	public boolean isSurface() {
		return POSITION_SURFACE.equals(positionName());
	}

	public boolean isNearby() {
		return POSITION_NEARBY.equals(positionName());
	}

	public String blocks() {
		return blocks;
	}

	public boolean hasBlocks() {
		return blocks != null && !blocks.isEmpty();
	}

	/** The blockgroup a surface sound must land on, or null for the other positions. */
	public BlockGroup surfaceGroup() {
		return surfaceGroup;
	}

	/** The declared pause, or null when the sound is continuous. */
	public Range pause() {
		return pause;
	}

	/**
	 * The gap the channel schedules once this sound ends. A declared pause wins. A sound with a length and no pause is
	 * continuous, so the next file starts on the following tick. A one-shot with no pause waits a second, because a
	 * due one-shot whose position has nowhere to land would otherwise retry on every tick.
	 */
	public Range waitTime() {
		if (pause != null) {
			return pause;
		}
		double gap = length() > 0 ? 0.0 : ONE_SHOT_DEFAULT_PAUSE;
		return new Range(gap, gap, null);
	}

	public double chance() {
		return chance != null ? chance : 1.0;
	}

	public boolean loop() {
		return loop != null && loop;
	}

	public int transition() {
		return transition != null ? transition : 0;
	}

	/**
	 * Ticks a managed clip runs for before the engine fades it out, or 0 for a fire-and-forget one-shot.
	 *
	 * <p>A sound with a length is played as one managed clip at a time through the sound bank's loop playback: it
	 * fades in, holds its target volume and is stopped at this length. A sound without one keeps the plain one-shot
	 * path, which is what the short calls (a single drop, a thunder clap) rely on. A {@code loop} sound ignores this:
	 * the looping bed path takes precedence.</p>
	 */
	public int length() {
		return length != null ? Math.max(length, 0) : 0;
	}

	/** Ticks a managed clip spends fading in from silence; 0 starts it at its target volume. */
	public int fadeIn() {
		return fadeIn != null ? Math.max(fadeIn, 0) : 0;
	}

	/** Ticks a managed clip spends fading out over the end of its length; 0 cuts it when the length runs out. */
	public int fadeOut() {
		return fadeOut != null ? Math.max(fadeOut, 0) : 0;
	}

	public boolean distanceFalloff() {
		return distanceFalloff == null || distanceFalloff;
	}

	public int offset() {
		return offset != null ? offset : 0;
	}

	/** Per-tick fade override for both directions, or null to use the engine default. */
	public Double fadeVolume() {
		return fadeVolume;
	}

	public Double fadeInVolume() {
		return fadeInVolume;
	}

	public Double fadeOutVolume() {
		return fadeOutVolume;
	}

	public Condition condition() {
		return condition;
	}

	/** Per-tick fade used while fading in: sound override, then shared override, then the engine default. */
	public double fadeIn(AmbientEngine engine) {
		return fade(fadeInVolume, engine);
	}

	/** Per-tick fade used while fading out: sound override, then shared override, then the engine default. */
	public double fadeOut(AmbientEngine engine) {
		return fade(fadeOutVolume, engine);
	}

	private double fade(Double specific, AmbientEngine engine) {
		if (specific != null) {
			return specific;
		}
		if (fadeVolume != null) {
			return fadeVolume;
		}
		return engine != null ? engine.fadeVolume() : DEFAULT_FADE;
	}

	@Override
	public String toString() {
		return "SoundDefinition[" + name + ", " + positionName() + "]";
	}
}
