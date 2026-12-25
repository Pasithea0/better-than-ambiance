package com.pasithea0.betterthanambiance.ambient.sound;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManagedClipTest {
	private static final double EPSILON = 1.0e-9;

	private static ManagedClip clip(int length, int fadeIn, int fadeOut) {
		ManagedClip clip = new ManagedClip(length, fadeIn, fadeOut);
		clip.start();
		return clip;
	}

	private static void play(ManagedClip clip, int ticks) {
		for (int tick = 0; tick < ticks; tick++) {
			clip.tick();
		}
	}

	@Test
	void aClipIsSilentOnTheTickItStarts() {
		assertEquals(0.0, clip(100, 20, 20).gain(0.6), 0.0);
	}

	@Test
	void aClipBeforeItIsStartedIsSilent() {
		ManagedClip clip = new ManagedClip(100, 0, 0);

		assertEquals(0.0, clip.gain(1.0), 0.0);
		assertFalse(clip.isFinished(), "an unstarted clip has not run out its length");
	}

	@Test
	void aClipReachesItsTargetAfterTheFadeIn() {
		ManagedClip clip = clip(100, 20, 20);

		play(clip, 10);
		assertEquals(0.3, clip.gain(0.6), EPSILON, "halfway through the fade-in is half the target");

		play(clip, 10);
		assertEquals(0.6, clip.gain(0.6), EPSILON, "the fade-in lands exactly on the target");
	}

	@Test
	void aClipHoldsItsTargetUntilTheFadeOutStarts() {
		ManagedClip clip = clip(100, 20, 20);

		play(clip, 79);
		assertEquals(0.6, clip.gain(0.6), EPSILON);
	}

	@Test
	void aClipRampsDownOverTheLastFadeOutTicks() {
		ManagedClip clip = clip(100, 20, 20);

		play(clip, 80);
		assertEquals(0.6, clip.gain(0.6), EPSILON, "the fade-out starts at the target");

		play(clip, 10);
		assertEquals(0.3, clip.gain(0.6), EPSILON, "halfway through the fade-out is half the target");

		play(clip, 9);
		assertEquals(0.03, clip.gain(0.6), EPSILON, "one tick before the end is a twentieth of the target");
	}

	@Test
	void aClipIsSilentAndFinishedAtItsLength() {
		ManagedClip clip = clip(100, 20, 20);

		play(clip, 99);
		assertFalse(clip.isFinished());
		assertTrue(clip.gain(0.6) > 0.0, "the last tick of the fade-out is still audible");

		play(clip, 1);
		assertTrue(clip.isFinished());
		assertEquals(100, clip.elapsed());
		assertEquals(0.0, clip.gain(0.6), 0.0);
	}

	@Test
	void aFinishedClipStaysFinishedAndSilent() {
		ManagedClip clip = clip(10, 2, 2);

		play(clip, 50);
		assertEquals(10, clip.elapsed(), "the clock stops at the length");
		assertTrue(clip.isFinished());
		assertEquals(0.0, clip.gain(1.0), 0.0);
	}

	@Test
	void theOffsetCountsDownToTheStartOfTheFadeOut() {
		ManagedClip clip = clip(100, 10, 20);

		assertEquals(80, clip.offset());

		play(clip, 79);
		assertEquals(1, clip.offset());

		play(clip, 1);
		assertEquals(0, clip.offset(), "the fade-out has started");

		play(clip, 20);
		assertTrue(clip.isFinished());
		assertEquals(0, clip.offset());
	}

	@Test
	void aClipWithNoFadesPlaysAtItsTargetThroughout() {
		ManagedClip clip = clip(10, 0, 0);

		assertEquals(0.4, clip.gain(0.4), EPSILON);
		play(clip, 9);
		assertEquals(0.4, clip.gain(0.4), EPSILON);
		play(clip, 1);
		assertEquals(0.0, clip.gain(0.4), 0.0);
	}

	@Test
	void aClipShorterThanBothFadesStillHoldsItsTargetInTheMiddle() {
		// 40 ticks of clip, 60 ticks of fade in and 60 of fade out: both fades are scaled to 20 ticks and meet exactly.
		ManagedClip clip = clip(40, 60, 60);

		play(clip, 20);
		assertEquals(0.8, clip.gain(0.8), EPSILON, "the scaled fade-in still reaches the target");
		play(clip, 10);
		assertEquals(0.4, clip.gain(0.8), EPSILON, "halfway through the scaled fade-out");
		play(clip, 10);
		assertTrue(clip.isFinished());
		assertEquals(0.0, clip.gain(0.8), 0.0);
	}

	@Test
	void aClipShorterThanBothFadesNeverOvershootsOrGoesNegative() {
		int length = 40;
		ManagedClip clip = clip(length, 60, 60);
		double target = 0.7;

		double previous = 0.0;
		for (int tick = 0; tick < length; tick++) {
			double gain = clip.gain(target);
			assertTrue(gain >= 0.0, "gain went negative at tick " + tick);
			assertTrue(gain <= target + EPSILON, "gain overshot the target at tick " + tick);
			if (tick <= 20) {
				assertTrue(gain >= previous - EPSILON, "gain wobbled during the fade-in at tick " + tick);
			}
			previous = gain;
			clip.tick();
		}
		assertEquals(0.0, clip.gain(target), 0.0);
	}

	@Test
	void aClipWithMoreFadeThanLengthStillFadesOut() {
		ManagedClip clip = clip(5, 10, 10);

		play(clip, 5);
		assertTrue(clip.isFinished());
		assertEquals(0.0, clip.gain(1.0), 0.0);
	}

	@Test
	void anEndingClipFadesOutFromWhereItStands() {
		ManagedClip clip = clip(200, 20, 20);

		play(clip, 50);
		assertEquals(0.8, clip.gain(0.8), EPSILON);

		clip.beginFadeOut();
		assertEquals(0, clip.offset(), "the fade-out starts here");
		assertEquals(0.8, clip.gain(0.8), EPSILON, "ending does not jump to silence");

		play(clip, 10);
		assertEquals(0.4, clip.gain(0.8), EPSILON, "the fade-out is paid over its own ticks, not the whole length");

		play(clip, 10);
		assertTrue(clip.isFinished());
		assertEquals(0.0, clip.gain(0.8), 0.0);
	}

	@Test
	void endingTwiceKeepsTheFirstEnd() {
		ManagedClip clip = clip(200, 20, 20);

		play(clip, 50);
		clip.beginFadeOut();
		play(clip, 10);
		clip.beginFadeOut();

		play(clip, 10);
		assertTrue(clip.isFinished(), "a second request must not push the end out");
	}

	@Test
	void aClipThatNeverStartedIgnoresAnEndRequest() {
		ManagedClip clip = new ManagedClip(100, 10, 10);

		clip.beginFadeOut();
		clip.start();

		assertFalse(clip.isFinished());
		assertEquals(0.0, clip.gain(1.0), 0.0);
		assertEquals(90, clip.offset());
	}

	@Test
	void targetsOutsideTheMixerRangeAreClamped() {
		ManagedClip clip = clip(100, 0, 0);

		assertEquals(1.0, clip.gain(4.0), EPSILON);
		assertEquals(0.0, clip.gain(-1.0), 0.0);
		assertEquals(0.0, clip.gain(Double.NaN), 0.0);
	}

	@Test
	void resumingRestoresTheFullLength() {
		ManagedClip clip = clip(400, 40, 60);
		play(clip, 100);

		clip.beginFadeOut();
		clip.resume();

		while (clip.elapsed() < 399) {
			clip.tick();
		}
		assertFalse(clip.isFinished(), "a resumed clip must not end at the shortened point");
		clip.tick();
		assertTrue(clip.isFinished(), "a resumed clip still ends at its own length");
	}

	@Test
	void resumingRampsBackUpInsteadOfJumping() {
		ManagedClip clip = clip(400, 40, 60);
		play(clip, 100);
		assertEquals(1.0, clip.gain(1.0), EPSILON);

		clip.beginFadeOut();
		clip.tick();
		double faded = clip.gain(1.0);
		assertTrue(faded < 1.0, "the fade-out must have started: " + faded);

		clip.resume();
		clip.tick();
		double resumed = clip.gain(1.0);
		assertTrue(resumed < 1.0, "the clip comes back over a ramp, not instantly: " + resumed);
		assertTrue(resumed < faded, "the ramp starts from silence again: " + resumed);

		play(clip, 60);
		assertEquals(1.0, clip.gain(1.0), EPSILON);
	}
}
