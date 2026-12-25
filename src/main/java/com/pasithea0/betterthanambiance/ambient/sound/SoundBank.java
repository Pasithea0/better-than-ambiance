package com.pasithea0.betterthanambiance.ambient.sound;

import com.pasithea0.betterthanambiance.BetterThanAmbiance;
import com.pasithea0.betterthanambiance.sound.SoundSystemAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sound.SoundEngine;
import net.minecraft.core.sound.SoundCategory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The playback adapter of the ambient engine: the one class that hands a sound to Minecraft's sound engine.
 *
 * <p>Nothing above this class knows about {@code SoundEngine}. A channel asks for a loop or a one-shot at a position and
 * this class deals with the three ways that can fail: no client, no sound engine yet (audio still starting, or a reload
 * in progress), and an engine that throws. All three are a silent no-op, so a channel can poll every sound tick without
 * a null check of its own, and no exception ever reaches the caller.</p>
 *
 * <p>Loops are played under an instance id ({@code betterthanambiance:<region>.<sound>}) so they can be faded and
 * stopped afterwards through {@link SoundSystemAccess}. A loop is only started when that reflective access works; an
 * id is always stoppable, so nothing else has to be true first.</p>
 */
public final class SoundBank {
	/** Prefix of every instance id the engine creates. */
	public static final String INSTANCE_PREFIX = "betterthanambiance:";

	/** Failure keys already reported, so a broken engine cannot flood the log once per sound tick. */
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	/** Mirrors {@code AmbientRuntime}'s debug switch so a tuned engine can be watched play by play. */
	private static final boolean DEBUG = Boolean.getBoolean("betterthanambiance.debug");

	private final Minecraft mc;

	/** A bank bound to one client; everything it plays is resolved through that client's sound engine. */
	public SoundBank(Minecraft mc) {
		this.mc = mc;
	}

	/**
	 * The stable instance id of one sound of one region: {@code betterthanambiance:<region>.<sound>}. Two channels that
	 * play the same definition share an id, which is what lets a restarted loop replace the one already running.
	 */
	public static String instanceId(String regionName, String soundName) {
		return INSTANCE_PREFIX + regionName + "." + soundName;
	}

	/** True when a loop with this instance id is playing. False when the sound system cannot answer. */
	public boolean playing(String instanceId) {
		if (instanceId == null) {
			return false;
		}
		try {
			return SoundSystemAccess.playing(instanceId);
		} catch (RuntimeException e) {
			report("playing", instanceId, e);
			return false;
		}
	}

	/**
	 * Starts a loop at {@code startVolume}, under {@code instanceId}, at the sound's own pitch. The caller raises the
	 * volume with {@link #setVolume} from the next tick on, which is how a bed fades in: 0.001 is quiet enough that the
	 * first audible step is the caller's, not the mixer's.
	 */
	public void playLoop(String instanceId, String soundId, SoundCategory category, float x, float y, float z,
		float startVolume) {
		playLoop(instanceId, soundId, category, x, y, z, startVolume, 1.0f);
	}

	/**
	 * Starts a loop at {@code startVolume} and {@code pitch}: the managed clip path samples a pitch once, when the clip
	 * starts, so a clip keeps the pitch it began at for its whole length instead of drifting.
	 */
	public void playLoop(String instanceId, String soundId, SoundCategory category, float x, float y, float z,
		float startVolume, float pitch) {
		if (instanceId == null || soundId == null) {
			return;
		}
		try {
			SoundEngine engine = engine();
			if (engine == null) {
				return;
			}
			if (!SoundSystemAccess.available()) {
				// A loop we cannot address afterwards could neither be faded nor stopped, so it is not started at all.
				return;
			}
			// No Ogg sniffing here: a sound event can map to many files (the imported library shares events across
			// dozens of clips), so there is no single path to check. An instance id is always stoppable, and a clip
			// that fails to decode simply never reports as playing.
			if (DEBUG) {
				BetterThanAmbiance.LOGGER.info("Ambient loop start {} ({}) volume={}", soundId, instanceId, startVolume);
			}
			engine.playSoundWithIdAtPos(soundId, categoryOf(category), x, y, z,
				(float) DistanceVolume.clamp(startVolume), clampPitch(pitch), instanceId);
		} catch (RuntimeException e) {
			report("playLoop", soundId, e);
		}
	}

	/** Sets the volume of a playing loop. A loop that is not playing ignores it. */
	public void setVolume(String instanceId, float volume) {
		if (instanceId == null) {
			return;
		}
		try {
			SoundSystemAccess.setVolume(instanceId, (float) DistanceVolume.clamp(volume));
		} catch (RuntimeException e) {
			report("setVolume", instanceId, e);
		}
	}

	/** Stops a playing loop, at whatever volume it had reached. */
	public void stop(String instanceId) {
		if (instanceId == null) {
			return;
		}
		try {
			SoundSystemAccess.stop(instanceId);
		} catch (RuntimeException e) {
			report("stop", instanceId, e);
		}
	}

	/** Plays one shot at a position, without an instance id: the mixer owns it and it ends on its own. */
	public void playOneShot(String soundId, SoundCategory category, float x, float y, float z, float volume,
		float pitch) {
		if (soundId == null) {
			return;
		}
		try {
			SoundEngine engine = engine();
			if (engine == null) {
				return;
			}
			float clamped = (float) DistanceVolume.clamp(volume);
			if (DEBUG) {
				BetterThanAmbiance.LOGGER.info("Ambient play {} at {}/{}/{} volume={} pitch={}",
					soundId, Math.round(x), Math.round(y), Math.round(z), clamped, pitch);
			}
			engine.playSoundAt(soundId, categoryOf(category), x, y, z, clamped, clampPitch(pitch));
		} catch (RuntimeException e) {
			report("playOneShot", soundId, e);
		}
	}

	/** The sound engine of this bank's client, or null when there is no client or no engine yet. */
	private SoundEngine engine() {
		Minecraft client = mc;
		if (client == null) {
			return null;
		}
		try {
			return client.sndManager;
		} catch (RuntimeException e) {
			report("sndManager", "client", e);
			return null;
		}
	}

	private static SoundCategory categoryOf(SoundCategory category) {
		return category != null ? category : SoundCategory.WORLD_SOUNDS;
	}

	/** paulscode accepts 0.5..2.0 only; anything else is clamped so a data file cannot silence or detune a sound. */
	private static float clampPitch(float pitch) {
		if (!(pitch > 0.0f)) {
			return 1.0f;
		}
		return Math.min(Math.max(pitch, 0.5f), 2.0f);
	}

	private static void report(String call, String subject, RuntimeException error) {
		if (!WARNED.add(call + ":" + subject)) {
			return;
		}
		BetterThanAmbiance.LOGGER.warn("Sound playback failed: {} for {} ({})", call, subject, String.valueOf(error), error);
	}
}
