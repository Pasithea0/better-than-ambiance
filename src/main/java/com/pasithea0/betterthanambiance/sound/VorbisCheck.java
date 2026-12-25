package com.pasithea0.betterthanambiance.sound;

import com.pasithea0.betterthanambiance.BetterThanAmbiance;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Guards the one sound the mod plays as a loop.
 *
 * <p>paulscode only decodes Ogg Vorbis, and a loop that fails to decode is both silent and unstoppable, so the loop
 * asset is sniffed before it is started. The result is cached per classpath path and a bad file is reported once.
 * One-shot sounds are played through the sound engine as-is and are not checked here.
 */
public final class VorbisCheck {
	private static final int HEADER_BYTES = 4096;
	private static final byte[] VORBIS_SIGNATURE = {'v', 'o', 'r', 'b', 'i', 's'};

	private static final Map<String, Boolean> BY_PATH = new ConcurrentHashMap<>();
	private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

	private VorbisCheck() {
	}

	/** True when the asset behind a sound event is an Ogg Vorbis file the sound system can decode. */
	public static boolean isVorbisSoundEvent(String soundEventId) {
		if (soundEventId == null) {
			return false;
		}
		return isVorbisAsset(assetPathFor(soundEventId));
	}

	/** True when the classpath resource starts with a Vorbis header. Cached per path; logs at most once per file. */
	public static boolean isVorbisAsset(String classpathPath) {
		if (classpathPath == null) {
			return false;
		}
		Boolean cached = BY_PATH.get(classpathPath);
		if (cached != null) {
			return cached;
		}
		boolean vorbis = readIsVorbis(classpathPath);
		BY_PATH.put(classpathPath, vorbis);
		if (!vorbis && WARNED.add(classpathPath)) {
			BetterThanAmbiance.LOGGER.warn("Ogg asset is missing or not Vorbis encoded, the loop will not start: {}", classpathPath);
		}
		return vorbis;
	}

	/** {@code betterthanambiance:bubbles_1} to {@code /assets/betterthanambiance/sounds/bubbles_1.ogg}. */
	public static String assetPathFor(String soundEventId) {
		int colon = soundEventId.indexOf(':');
		String key = colon >= 0 ? soundEventId.substring(colon + 1) : soundEventId;
		return "/assets/" + BetterThanAmbiance.MOD_ID + "/sounds/" + key + ".ogg";
	}

	private static boolean readIsVorbis(String classpathPath) {
		try (InputStream in = VorbisCheck.class.getResourceAsStream(classpathPath)) {
			if (in == null) {
				return false;
			}
			return containsVorbisSignature(in.readNBytes(HEADER_BYTES));
		} catch (IOException e) {
			return false;
		}
	}

	private static boolean containsVorbisSignature(byte[] header) {
		int lastStart = header.length - VORBIS_SIGNATURE.length;
		for (int start = 0; start <= lastStart; start++) {
			boolean matches = true;
			for (int offset = 0; offset < VORBIS_SIGNATURE.length; offset++) {
				if (header[start + offset] != VORBIS_SIGNATURE[offset]) {
					matches = false;
					break;
				}
			}
			if (matches) {
				return true;
			}
		}
		return false;
	}
}
