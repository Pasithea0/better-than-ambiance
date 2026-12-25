package com.pasithea0.betterthanambiance.ambient.sound;

/**
 * The run time of one managed clip: a sound that plays once, fades in, holds its target volume and fades out at a known
 * length. It has no Minecraft types so it can be tested directly.
 *
 * <p>A clip is a line from {@code 0} to {@code length} ticks: the first {@code fadeIn} ticks scale the target up from
 * silence, the last {@code fadeOut} ticks scale it back down to silence, and everything between plays at the target.
 * {@link #gain} is the product of both ramps, so it can never leave the {@code 0..target} range — no negative gain and
 * no overshoot, whatever the fades ask for.</p>
 *
 * <p><strong>Short clips.</strong> When a definition asks for more fade than the clip is long (a 40-tick clip with a
 * 60-tick fade in and a 60-tick fade out) the two ramps would overlap and the clip would never reach its target, or
 * would jump. Both ramps are therefore scaled by the same factor so that together they fill the clip exactly and still
 * meet at the target.</p>
 *
 * <p>{@link #beginFadeOut} shortens a running clip so its fade-out starts on the next tick. That is how a clip that
 * loses its region is faded out instead of being cut off: the remaining fade is paid now, and the clip is finished a
 * few ticks later through the ordinary {@link #isFinished} check.</p>
 *
 * <p>Nothing here reads a clock: the channel calls {@link #tick} once per client tick, exactly like the sound layer's
 * other timers.</p>
 */
public final class ManagedClip {
	/** The length the definition asked for; kept so the fade-out window can be calculated after a shortened end. */
	private final int length;

	private final double fadeIn;
	private final double fadeOut;

	/** The tick the clip ends at; equal to {@link #length} until {@link #beginFadeOut} shortens it. */
	private int end;

	private boolean started;
	private int elapsed;

	/** When set, the clip is ramping back up after a cancelled fade-out; the ramp runs from here. */
	private int resumedAt = -1;

	/** A clip of {@code length} ticks, fading in over {@code fadeIn} and out over the last {@code fadeOut} ticks. */
	public ManagedClip(int length, int fadeIn, int fadeOut) {
		this.length = Math.max(length, 0);
		this.end = this.length;

		double in = Math.max(fadeIn, 0);
		double out = Math.max(fadeOut, 0);
		if (in + out > this.length) {
			// The two fades cannot both fit: scale them so together they span the clip and still meet at the target.
			double scale = in + out > 0.0 ? this.length / (in + out) : 0.0;
			in *= scale;
			out *= scale;
		}
		this.fadeIn = in;
		this.fadeOut = out;
	}

	/** Starts the clip. A clip that was not started is silent, and stays silent until it is. */
	public void start() {
		started = true;
		elapsed = 0;
	}

	/** Advances the clip by one tick; a clip that is already finished stays where it is. */
	public void tick() {
		if (!started || elapsed >= end) {
			return;
		}
		elapsed = Math.min(elapsed + 1, end);
	}

	/**
	 * Ends the clip early: the fade-out begins now and the clip is finished after the fade-out ticks. Calling this more
	 * than once changes nothing, because only the earliest end is kept.
	 */
	public void beginFadeOut() {
		if (!started || elapsed >= end) {
			return;
		}
		int fadeTicks = (int) Math.round(fadeOut);
		end = Math.min(end, elapsed + Math.max(fadeTicks, 0));
	}

	/**
	 * Cancels a {@link #beginFadeOut}: the clip plays to its own length again and ramps back up over the fade-out
	 * window, so a region that blinks off for a moment does not truncate the clip. Calling this on a clip that was never
	 * shortened changes nothing.
	 */
	public void resume() {
		if (!started || end >= length) {
			return;
		}
		end = length;
		resumedAt = elapsed;
	}

	/** Ticks played so far, from 0 up to the clip's end. */
	public int elapsed() {
		return elapsed;
	}

	/** The length the definition asked for, which a shortened clip still reports. */
	public int length() {
		return length;
	}

	/** True once the clip has played its length, or the fade-out of a shortened clip has run out. */
	public boolean isFinished() {
		return elapsed >= end;
	}

	/** Ticks left before the fade-out starts; 0 once it has, and before the clip is started. */
	public int offset() {
		if (!started) {
			return 0;
		}
		double fadeStart = end - fadeOut;
		double left = fadeStart - elapsed;
		return left > 0.0 ? (int) Math.ceil(left) : 0;
	}

	/**
	 * The volume to play at this tick: the target scaled by the fade-in and fade-out ramps, clamped to {@code 0..1}.
	 *
	 * <p>Silent before the clip is started and once it is finished. A clip with no fades is at its target from its first
	 * tick, which is what a definition that names no fades asks for; a clip with a fade-in is silent on the tick it
	 * starts and reaches its target exactly {@code fadeIn} ticks later.</p>
	 */
	public double gain(double target) {
		double wanted = DistanceVolume.clamp(target);
		if (!started || elapsed >= end) {
			return 0.0;
		}
		return DistanceVolume.clamp(wanted * fadeInRamp() * fadeOutRamp() * resumeRamp());
	}

	/** How much of the target is allowed while ramping back up after a cancelled fade-out; 1 when never resumed. */
	private double resumeRamp() {
		if (!(fadeOut > 0.0) || resumedAt < 0) {
			return 1.0;
		}
		double ramp = (elapsed - resumedAt) / fadeOut;
		return ramp < 1.0 ? Math.max(ramp, 0.0) : 1.0;
	}

	/** How much of the target the fade-in allows right now: 0 at the start, 1 from the end of the fade on. */
	private double fadeInRamp() {
		if (!(fadeIn > 0.0)) {
			return 1.0;
		}
		double ramp = elapsed / fadeIn;
		return ramp < 1.0 ? ramp : 1.0;
	}

	/** How much of the target the fade-out allows right now: 1 until the last fade-out ticks, 0 at the end. */
	private double fadeOutRamp() {
		if (!(fadeOut > 0.0)) {
			return 1.0;
		}
		double ramp = (end - elapsed) / fadeOut;
		return ramp < 1.0 ? ramp : 1.0;
	}

	@Override
	public String toString() {
		return "ManagedClip[" + elapsed + "/" + end + ", fade " + fadeIn + "/" + fadeOut + "]";
	}
}
