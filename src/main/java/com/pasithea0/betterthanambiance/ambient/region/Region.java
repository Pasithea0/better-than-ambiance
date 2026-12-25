package com.pasithea0.betterthanambiance.ambient.region;

import com.pasithea0.betterthanambiance.ambient.EngineLoadException;
import com.pasithea0.betterthanambiance.ambient.OptionLookup;
import com.pasithea0.betterthanambiance.ambient.block.BlockGroups;
import com.pasithea0.betterthanambiance.ambient.condition.Condition;
import com.pasithea0.betterthanambiance.ambient.condition.Selection;
import com.pasithea0.betterthanambiance.ambient.environment.Environment;
import com.pasithea0.betterthanambiance.ambient.sound.SoundDefinition;

/**
 * One named group of sounds under one condition: rain, thunder, crickets, underwater.
 *
 * <p>The region's condition decides whether the whole region plays, and its volume multiplies into every sound of the
 * region. A sound may carry a condition of its own, which is ANDed with the region's.</p>
 */
public final class Region {
	private String name;
	private Integer priority;
	private Condition condition;
	private SoundDefinition[] sounds;

	/**
	 * Validates the region and initialises its condition and every sound. A region with no name or no sounds is a load
	 * error, so a file that silently does nothing cannot ship.
	 */
	public void init(BlockGroups groups) throws EngineLoadException {
		if (name == null || name.isEmpty()) {
			throw new EngineLoadException("a region file has no name");
		}
		if (sounds == null || sounds.length == 0) {
			throw new EngineLoadException("region '" + name + "' has no sounds");
		}
		if (condition != null) {
			condition.init(groups);
		}
		for (int index = 0; index < sounds.length; index++) {
			SoundDefinition sound = sounds[index];
			if (sound == null) {
				throw new EngineLoadException("region '" + name + "' has a null entry at sounds[" + index + "]");
			}
			try {
				sound.init(groups);
			} catch (EngineLoadException e) {
				throw new EngineLoadException("region '" + name + "': " + e.getMessage(), e);
			}
		}
	}

	public String name() {
		return name;
	}

	/** Higher priority wins when two regions overlap; 0 by default. */
	public int priority() {
		return priority != null ? priority : 0;
	}

	/** The region condition, or null when the region always applies. */
	public Condition condition() {
		return condition;
	}

	public boolean hasCondition() {
		return condition != null;
	}

	/** The region's sounds, in file order. */
	public SoundDefinition[] sounds() {
		return sounds != null ? sounds.clone() : new SoundDefinition[0];
	}

	/**
	 * Evaluates the region condition: the region volume when it applies, null when it does not. A region without a
	 * condition applies at full volume.
	 */
	public Selection evaluate(Environment env, OptionLookup options) {
		if (condition == null) {
			return Selection.of(1.0);
		}
		return condition.evaluate(env, options);
	}

	@Override
	public String toString() {
		return "Region[" + name + ", priority " + priority() + "]";
	}
}
