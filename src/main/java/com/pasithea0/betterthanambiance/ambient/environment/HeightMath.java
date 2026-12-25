package com.pasithea0.betterthanambiance.ambient.environment;

/**
 * The sample grid arithmetic shared by the average height and biome scans, and the average of what the height scan
 * read.
 *
 * <p>Free of Minecraft types so it can be tested without a world.</p>
 */
public final class HeightMath {
	private HeightMath() {
	}

	/**
	 * The offset of sample {@code index} in a {@code count} wide row of samples spaced {@code spacing} blocks apart,
	 * centred on the player: 5 samples at distance 2 give -4, -2, 0, 2, 4. An even count puts the extra sample on the
	 * negative side. A count below 1 yields 0.
	 */
	public static int gridOffset(int index, int count, int spacing) {
		if (count <= 1) {
			return 0;
		}
		return (index - (count - 1) / 2) * spacing;
	}

	/** The mean of the first {@code count} entries, 0 when there are none. */
	public static double average(int[] samples, int count) {
		if (samples == null || count <= 0) {
			return 0.0;
		}

		int usable = Math.min(count, samples.length);
		if (usable <= 0) {
			return 0.0;
		}

		long total = 0L;
		for (int index = 0; index < usable; index++) {
			total += samples[index];
		}

		return (double) total / (double) usable;
	}

	/** The mean of every entry of the array, 0 when it is empty. */
	public static double average(int[] samples) {
		return samples != null ? average(samples, samples.length) : 0.0;
	}
}
