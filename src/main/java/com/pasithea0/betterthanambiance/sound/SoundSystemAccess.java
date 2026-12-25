package com.pasithea0.betterthanambiance.sound;

import com.pasithea0.betterthanambiance.BetterThanAmbiance;
import net.minecraft.client.sound.SoundEngine;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The only place in the mod that talks to paulscode's {@code SoundSystem}.
 *
 * <p>paulscode is not on the compile classpath (the legacy client jar collides with the deobfuscated Minecraft
 * classes), so {@code playing(String)}, {@code stop(String)} and {@code setVolume(String, float)} have to be reached
 * through reflection. Every call here resolves the sound system afresh from
 * {@code SoundEngine.getSoundSystem()} and then looks the three methods up once per sound system <em>instance</em>.
 * That way the new engine Minecraft creates on {@code forceReload()} is picked up without a restart, and a resolver
 * failure never latches: the next tick that sees a usable engine simply works.
 *
 * <p>Nothing here throws. A sound system that is not there yet (audio still initialising, or a reload in progress) is a
 * silent no-op, so the caller can poll every tick. A genuine failure is logged once per distinct failure.
 */
public final class SoundSystemAccess {
	private static final String GETTER_NAME = "getSoundSystem";
	private static final String PLAYING_NAME = "playing";
	private static final String STOP_NAME = "stop";
	private static final String SET_VOLUME_NAME = "setVolume";

	/**
	 * Reflective handles per sound system instance. The key is the instance itself: paulscode's {@code SoundSystem}
	 * does not override {@code equals}/{@code hashCode}, so a {@link WeakHashMap} keys on identity and lets engines
	 * from earlier reloads be collected.
	 */
	private static final Map<Object, Handles> HANDLES = Collections.synchronizedMap(new WeakHashMap<>());

	/** Failure keys already logged, so a broken engine cannot flood the log once per tick. */
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	private static volatile Method soundSystemGetter;

	private SoundSystemAccess() {
	}

	/** True when the reflective calls resolved, i.e. volume and stop requests can be delivered right now. */
	public static boolean available() {
		Object soundSystem = soundSystem();
		return soundSystem != null && handlesFor(soundSystem).isUsable();
	}

	public static boolean playing(String soundId) {
		if (soundId == null) {
			return false;
		}
		Object soundSystem = soundSystem();
		if (soundSystem == null) {
			return false;
		}
		Method playing = handlesFor(soundSystem).playing();
		if (playing == null) {
			return false;
		}
		try {
			return Boolean.TRUE.equals(playing.invoke(soundSystem, soundId));
		} catch (ReflectiveOperationException | RuntimeException e) {
			warnOnce(PLAYING_NAME, "SoundSystem.playing(String)", e);
			return false;
		}
	}

	public static void stop(String soundId) {
		if (soundId == null) {
			return;
		}
		Object soundSystem = soundSystem();
		if (soundSystem == null) {
			return;
		}
		Method stop = handlesFor(soundSystem).stop();
		if (stop == null) {
			return;
		}
		try {
			stop.invoke(soundSystem, soundId);
		} catch (ReflectiveOperationException | RuntimeException e) {
			warnOnce(STOP_NAME, "SoundSystem.stop(String)", e);
		}
	}

	public static void setVolume(String soundId, float volume) {
		if (soundId == null) {
			return;
		}
		Object soundSystem = soundSystem();
		if (soundSystem == null) {
			return;
		}
		Method setVolume = handlesFor(soundSystem).setVolume();
		if (setVolume == null) {
			return;
		}
		try {
			setVolume.invoke(soundSystem, soundId, volume);
		} catch (ReflectiveOperationException | RuntimeException e) {
			warnOnce(SET_VOLUME_NAME, "SoundSystem.setVolume(String, float)", e);
		}
	}

	/** The engine currently behind {@code SoundEngine.getSoundSystem()}, or null when there is none. */
	private static Object soundSystem() {
		Method getter = soundSystemGetter;
		if (getter == null) {
			try {
				getter = SoundEngine.class.getMethod(GETTER_NAME);
			} catch (NoSuchMethodException | RuntimeException e) {
				warnOnce(GETTER_NAME, "SoundEngine.getSoundSystem()", e);
				return null;
			}
			soundSystemGetter = getter;
		}
		try {
			return getter.invoke(null);
		} catch (ReflectiveOperationException | RuntimeException e) {
			warnOnce(GETTER_NAME + ":invoke", "SoundEngine.getSoundSystem()", e);
			return null;
		}
	}

	private static Handles handlesFor(Object soundSystem) {
		Handles cached = HANDLES.get(soundSystem);
		if (cached != null) {
			return cached;
		}
		Handles bound = bind(soundSystem);
		HANDLES.put(soundSystem, bound);
		return bound;
	}

	private static Handles bind(Object soundSystem) {
		Class<?> type = soundSystem.getClass();
		Method playing = find(type, "playing(String)", String.class);
		Method stop = find(type, "stop(String)", String.class);
		Method setVolume = find(type, "setVolume(String, float)", String.class, float.class);
		return new Handles(playing, stop, setVolume);
	}

	private static Method find(Class<?> type, String signature, Class<?>... parameterTypes) {
		String name = signature.substring(0, signature.indexOf('('));
		try {
			return type.getMethod(name, parameterTypes);
		} catch (NoSuchMethodException | RuntimeException e) {
			warnOnce(name, "SoundSystem." + signature, e);
			return null;
		}
	}

	private static void warnOnce(String key, String call, Exception error) {
		if (!WARNED.add(key)) {
			return;
		}
		BetterThanAmbiance.LOGGER.warn("Sound system reflection failed: {} ({})", call, String.valueOf(error), error);
	}

	/** The three reflective methods, or nulls when the lookups failed. */
	private record Handles(Method playing, Method stop, Method setVolume) {
		boolean isUsable() {
			return playing != null && stop != null && setVolume != null;
		}
	}
}
