package com.pasithea0.betterthanambiance.ambient.sound;

import com.pasithea0.betterthanambiance.BetterThanAmbiance;
import com.pasithea0.betterthanambiance.ambient.AmbientEngine;
import com.pasithea0.betterthanambiance.ambient.Density;
import com.pasithea0.betterthanambiance.ambient.OptionLookup;
import com.pasithea0.betterthanambiance.ambient.condition.Condition;
import com.pasithea0.betterthanambiance.ambient.condition.Range;
import com.pasithea0.betterthanambiance.ambient.condition.Selection;
import com.pasithea0.betterthanambiance.ambient.environment.Environment;
import com.pasithea0.betterthanambiance.ambient.surface.Surface;
import com.pasithea0.betterthanambiance.ambient.surface.SurfaceSource;
import com.pasithea0.betterthanambiance.config.AmbianceOptionLookup;
import com.pasithea0.betterthanambiance.core.AmbianceContext;
import com.pasithea0.betterthanambiance.core.AmbianceRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.core.sound.SoundCategory;

import java.util.List;
import java.util.Random;

/**
 * The playing state of one {@link SoundDefinition}: a looping bed that fades toward its target, a one-shot that fires
 * on its own interval, or a managed clip that fades in, holds and fades out at a length the definition names.
 *
 * <p>The runtime creates one channel per sound definition and calls {@link #tick} once per sound tick, <em>including
 * while the defining region is inactive</em> — an inactive loop fades out over the following ticks instead of being cut
 * off, and {@link #stop()} is the immediate cut for a pause or a world change. A channel never touches the world: it
 * reads the {@link Environment} snapshot, asks the {@link SurfaceSource} for surfaces only when a positional sound is
 * actually due, and hands every sound to the {@link SoundBank}. That keeps the whole decision in tested helpers and
 * leaves this class as the chain that wires them together.</p>
 *
 * <p>A definition with a {@code length} plays through the managed path: one clip at a time under its own instance id,
 * its gain driven by {@link ManagedClip} every tick, and the interval timer started only once the clip has been
 * stopped. The fire-and-forget one-shot is kept for definitions without a length, which is what the short calls use.</p>
 *
 * <p>Nothing thrown here escapes {@link #tick}: a broken definition or a sound engine that throws costs one warning and
 * the channel goes quiet instead of taking the client tick down with it.</p>
 */
public final class SoundChannel {
	/** Radius of the surface scan a {@code surface} sound asks for; the same range the old rain layer used. */
	public static final int SURFACE_RADIUS = 6;

	/** The volume a loop is started with; the fade takes over from the next tick. */
	private static final float START_VOLUME = 0.001f;

	/** The nearest and highest pitch a definition may ask for, matching what the sound engine accepts. */
	private static final float MIN_PITCH = 0.5f;
	private static final float MAX_PITCH = 2.0f;

	private static final float DEFAULT_PITCH = 1.0f;

	/** Mirrors {@code AmbientRuntime}'s debug switch, so clip lifetimes can be watched in the log. */
	private static final boolean DEBUG = Boolean.getBoolean("betterthanambiance.debug");

	private final String regionName;
	private final SoundDefinition definition;
	private final AmbientEngine engine;
	private final SurfaceSource surfaces;
	private final OptionLookup options;
	private final Random random;
	private final String instanceId;

	/** The one-shot timer; unused by a loop. */
	private final Interval interval = new Interval();

	/** The loop's level right now, which the fade moves toward the target each tick. */
	private double fadeVolume;

	private SoundBank bank;
	private Minecraft bankOwner;

	/** Where the running loop was started; a positional loop keeps the position it began at. */
	private float loopX;
	private float loopY;
	private float loopZ;
	private boolean loopPlaced;

	/** The managed clip playing right now, or null. One channel never runs two clips of its sound at once. */
	private ManagedClip clip;

	/** The instance id the running managed clip was started under: {@code <region>.<sound>.<counter>}. */
	private String clipId;

	/** Counts managed clips of this channel, so a clip never reuses the instance id of the one before it. */
	private int clipCounter;

	/** Where the managed clip was started; like a loop, it keeps the position it began at. */
	private float clipX;
	private float clipY;
	private float clipZ;
	private boolean clipPlaced;

	/** The gain last handed to the mixer for the managed clip, which is what {@link #volume()} reports. */
	private double clipGain;

	/** The target the running clip is heading for; frozen at its last audible value while the clip fades out. */
	private double clipFadeTarget;

	private boolean warned;

	/** A channel for one sound definition, reading the player's settings through the mod's own options. */
	public SoundChannel(String regionName, SoundDefinition definition, AmbientEngine engine, SurfaceSource surfaces) {
		this(regionName, definition, engine, surfaces, AmbianceOptionLookup.INSTANCE, AmbianceRandom.RANDOM);
	}

	/** A channel with the settings lookup and the random source supplied, for a leaf that wants to control either. */
	public SoundChannel(String regionName, SoundDefinition definition, AmbientEngine engine, SurfaceSource surfaces,
		OptionLookup options, Random random) {
		this.regionName = regionName;
		this.definition = definition;
		this.engine = engine;
		this.surfaces = surfaces;
		this.options = options != null ? options : AmbianceOptionLookup.INSTANCE;
		this.random = random != null ? random : AmbianceRandom.RANDOM;
		this.instanceId = SoundBank.instanceId(regionName != null ? regionName : "unknown",
			definition != null && definition.name() != null ? definition.name() : "unknown");
	}

	/** The stable instance id of this channel's loop, {@code betterthanambiance:<region>.<sound>}. */
	public String instanceId() {
		return instanceId;
	}

	public SoundDefinition definition() {
		return definition;
	}

	public String regionName() {
		return regionName;
	}

	/** The loop's current level, or the managed clip's gain; 0 for a plain one-shot channel. */
	public double volume() {
		return clip != null ? clipGain : fadeVolume;
	}

	/**
	 * One sound tick.
	 *
	 * <p>The sound's own condition, when it has one, is multiplied into the region selection; either being null means
	 * the sound does not apply right now. A loop then fades toward its target volume — or toward silence when the
	 * condition stopped holding, so it fades out rather than being cut off. A managed clip keeps running while the
	 * region holds, fades out as soon as it does not, and starts its interval only after it has been stopped. A
	 * one-shot counts its interval down and rolls for a play when it elapses.</p>
	 */
	public void tick(AmbianceContext ctx, Environment env, Selection regionSelection) {
		try {
			if (ctx == null || ctx.mc() == null || ctx.player() == null || definition == null) {
				stop();
				return;
			}

			Selection selection = evaluate(env, regionSelection);

			if (selection == null) {
				interval.deactivate();
				if (definition.loop()) {
					// Target zero: the loop fades out over the next ticks instead of being cut off here.
					tickLoop(ctx, 0.0);
				} else if (definition.length() > 0) {
					// Same for a running clip: it is faded out and stopped, not cut off mid-sample.
					tickManaged(ctx, 0.0);
				}
				return;
			}

			if (definition.loop()) {
				tickLoop(ctx, selection.volume());
			} else if (definition.length() > 0) {
				tickManaged(ctx, selection.volume());
			} else {
				tickOneShot(ctx, selection.volume());
			}
		} catch (RuntimeException e) {
			if (!warned) {
				warned = true;
				BetterThanAmbiance.LOGGER.warn("Ambient sound '{}' failed and was stopped ({})",
					instanceId, String.valueOf(e), e);
			}
			stop();
		}
	}

	/** Stops the loop and any managed clip, and clears the scheduling state. Called on pause, world change and unload. */
	public void stop() {
		stopLoop();
		stopClip();
		interval.deactivate();
	}

	/** The sound's own condition, ANDed with the region's. Null when either says the sound does not apply. */
	private Selection evaluate(Environment env, Selection regionSelection) {
		if (regionSelection == null) {
			return null;
		}
		Condition condition = definition.condition();
		if (condition == null) {
			return regionSelection;
		}
		Selection own = condition.evaluate(env, options);
		if (own == null) {
			return null;
		}
		return Selection.of(regionSelection.volume() * own.volume());
	}

	// --- loops -------------------------------------------------------------------------------------------------

	/**
	 * Fades the loop toward {@code selectionVolume}, starting it once it is worth hearing and stopping it once it has
	 * faded out. A loop that is not playing yet keeps its fade level moving, so the first audible tick is already the
	 * first fade step rather than a jump to full volume.
	 */
	private void tickLoop(AmbianceContext ctx, double selectionVolume) {
		SoundBank bank = bank(ctx);
		double target = DistanceVolume.clamp(targetVolume(ctx, selectionVolume));
		boolean playing = bank.playing(instanceId);

		fadeVolume = Fade.advance(fadeVolume, target, definition.fadeIn(engine), definition.fadeOut(engine));

		if (playing) {
			if (!Fade.audible(target) && !Fade.audible(fadeVolume)) {
				stopLoop();
				return;
			}
			bank.setVolume(instanceId, (float) fadeVolume);
			return;
		}

		if (!Fade.audible(target)) {
			fadeVolume = 0.0;
			return;
		}

		Play play = place(ctx);
		if (play == null || play.file() == null) {
			// No surface to play at (or none of the files the state names): try again on the next sound tick.
			return;
		}

		loopX = play.x();
		loopY = play.y();
		loopZ = play.z();
		loopPlaced = true;

		bank.playLoop(instanceId, play.file(), category(), play.x(), play.y(), play.z(), START_VOLUME);
		bank.setVolume(instanceId, (float) Math.max(fadeVolume, START_VOLUME));
	}

	/** The volume a loop should be at this tick: the whole chain, including the falloff from its played position. */
	private double targetVolume(AmbianceContext ctx, double selectionVolume) {
		double volume = selectionVolume * chainVolume();
		if (loopPlaced && fallsOff()) {
			volume *= DistanceVolume.falloff(eyeDistance(ctx, loopX, loopY, loopZ));
		}
		return DistanceVolume.clamp(volume);
	}

	private void stopLoop() {
		fadeVolume = 0.0;
		loopPlaced = false;
		SoundBank bank = this.bank;
		if (bank != null) {
			bank.stop(instanceId);
		}
	}

	// --- managed clips -----------------------------------------------------------------------------------------

	/**
	 * Runs one managed clip at a time: rolls on the interval, starts the clip under its own instance id when the roll
	 * lands, and drives its gain through {@link ManagedClip} on every tick after that.
	 *
	 * <p>While a clip runs it owns the channel: the interval timer is not counted down, so a second clip of the same
	 * sound can never start on top of the first. When the clip finishes (or fades out because the region stopped
	 * applying) the sound is stopped and only then is the next interval seeded, which is the gap between two clips.</p>
	 *
	 * <p>A clip that loses its region is faded out from wherever it is rather than cut off; one that only drops below
	 * the audible threshold is treated the same way, so a muted or silent sound walks to zero instead of clicking.</p>
	 */
	private void tickManaged(AmbianceContext ctx, double selectionVolume) {
		if (clip == null && !(selectionVolume > 0.0)) {
			// Nothing to fade and nothing to start: an inactive region must not roll for a clip.
			return;
		}

		SoundBank bank = bank(ctx);
		double target = DistanceVolume.clamp(managedTargetVolume(ctx, selectionVolume));
		boolean wanted = selectionVolume > 0.0 && Fade.audible(target);

		if (clip != null) {
			if (wanted) {
				clipFadeTarget = target;
				// A region that blinks off for a scan or two shortens the clip; if it is wanted again before the fade
				// runs out, let the clip play its full length and ramp back up instead of ending early.
				clip.resume();
			} else {
				// The region stopped applying or the sound went inaudible: keep the last audible target and let the
				// fade-out ramp walk it down, instead of zeroing the gain on this very tick.
				clip.beginFadeOut();
			}
			clip.tick();
			if (clip.isFinished()) {
				finishClip(bank, wanted);
				return;
			}
			clipGain = clip.gain(clipFadeTarget);
			bank.setVolume(clipId, (float) clipGain);
			return;
		}

		Range intervalRange = definition.interval();
		interval.activate(low(intervalRange), high(intervalRange), random);
		interval.tickDown();

		if (!interval.isDue()) {
			return;
		}

		if (random.nextDouble() >= definition.chance()) {
			reseed(intervalRange);
			return;
		}

		Play play = place(ctx);
		if (play == null) {
			reseed(intervalRange);
			return;
		}
		if (play.file() == null) {
			// The chosen state has no files (wood rain on an open surface); retry at another surface next tick.
			return;
		}

		double volume = selectionVolume * chainVolume() * play.volumeFactor();
		if (fallsOff()) {
			volume *= DistanceVolume.falloff(play.distance());
		}
		volume = DistanceVolume.clamp(volume);

		if (!Fade.audible(volume)) {
			reseed(intervalRange);
			return;
		}

		startClip(bank, play, volume);
	}

	/** The volume a running clip should be at this tick: the whole chain, with the falloff from where it was started. */
	private double managedTargetVolume(AmbianceContext ctx, double selectionVolume) {
		double volume = selectionVolume * chainVolume();
		if (clipPlaced && fallsOff()) {
			volume *= DistanceVolume.falloff(eyeDistance(ctx, clipX, clipY, clipZ));
		}
		return DistanceVolume.clamp(volume);
	}

	/**
	 * Starts a clip at the position the roll chose, under a fresh instance id. The mixer gets 0.001 and the clip's own
	 * gain arrives on the same tick, so a clip with a fade-in opens from silence; the pitch is sampled once here so it
	 * does not drift over the clip's length.
	 */
	private void startClip(SoundBank bank, Play play, double volume) {
		clipCounter++;
		clipId = instanceId + "." + clipCounter;
		clipX = play.x();
		clipY = play.y();
		clipZ = play.z();
		clipPlaced = true;
		interval.deactivate();

		clip = new ManagedClip(definition.length(), definition.fadeIn(), definition.fadeOut());
		clip.start();

		bank.playLoop(clipId, play.file(), category(), play.x(), play.y(), play.z(), START_VOLUME, pitch());
		clipFadeTarget = volume;
		clipGain = clip.gain(volume);
		bank.setVolume(clipId, (float) clipGain);
	}

	/**
	 * Stops a finished clip and schedules what comes next: a full interval when the sound is still wanted, so two clips
	 * of the same sound never overlap, or nothing when the region stopped applying, so the next activation pays a fresh
	 * lead-in.
	 */
	private void finishClip(SoundBank bank, boolean wanted) {
		if (DEBUG) {
			BetterThanAmbiance.LOGGER.info("Ambient clip end {} elapsed={} of {} wanted={}",
				clipId, clip != null ? clip.elapsed() : -1, definition.length(), wanted);
		}
		bank.setVolume(clipId, 0.0f);
		bank.stop(clipId);
		clip = null;
		clipId = null;
		clipPlaced = false;
		clipGain = 0.0;
		clipFadeTarget = 0.0;

		if (wanted) {
			reseed(definition.interval());
		} else {
			interval.deactivate();
		}
	}

	/** Drops a running clip without fading: the cut for a pause, a world change or a failed tick. */
	private void stopClip() {
		SoundBank current = bank;
		String id = clipId;
		clip = null;
		clipId = null;
		clipPlaced = false;
		clipGain = 0.0;
		clipFadeTarget = 0.0;
		if (current != null && id != null) {
			current.stop(id);
		}
	}

	// --- one-shots ---------------------------------------------------------------------------------------------

	/**
	 * Counts the interval down and rolls when it elapses.
	 *
	 * <p>An activation starts with a lead-in of at most one minimum interval, so the first sound of a newly valid region
	 * arrives quickly; later rolls use the full interval. When a roll cannot be played (no surface in range) the timer is
	 * spent; when the chosen state simply has no files, the timer stays at zero so the next tick tries another
	 * surface.</p>
	 */
	private void tickOneShot(AmbianceContext ctx, double selectionVolume) {
		Range intervalRange = definition.interval();
		interval.activate(low(intervalRange), high(intervalRange), random);
		interval.tickDown();

		if (!interval.isDue()) {
			return;
		}

		if (random.nextDouble() >= definition.chance()) {
			reseed(intervalRange);
			return;
		}

		Play play = place(ctx);
		if (play == null) {
			reseed(intervalRange);
			return;
		}
		if (play.file() == null) {
			// The chosen state has no files (wood rain on an open surface); retry at another surface next tick.
			return;
		}

		double volume = selectionVolume * chainVolume() * play.volumeFactor();
		if (fallsOff()) {
			volume *= DistanceVolume.falloff(play.distance());
		}
		volume = DistanceVolume.clamp(volume);

		if (!Fade.audible(volume)) {
			reseed(intervalRange);
			return;
		}

		bank(ctx).playOneShot(play.file(), category(), play.x(), play.y(), play.z(), (float) volume, pitch());
		reseed(intervalRange);
	}

	private void reseed(Range intervalRange) {
		interval.seed(low(intervalRange), high(intervalRange), random);
	}

	/**
	 * The interval bounds scaled by the player's frequency slider for this sound's category. A slider past the middle
	 * shortens the gaps (more sound), before it lengthens them; the region file keeps the neutral interval.
	 */
	private double low(Range range) {
		return Density.ticks(lowTicks(range), frequency());
	}

	private double high(Range range) {
		return Density.ticks(highTicks(range), frequency());
	}

	private float frequency() {
		return options.frequency(Density.optionFor(definition.volumeOption));
	}

	private static double lowTicks(Range range) {
		return range != null && range.min != null ? range.min : 0.0;
	}

	private static double highTicks(Range range) {
		return range != null && range.max != null ? range.max : lowTicks(range);
	}

	// --- the volume chain --------------------------------------------------------------------------------------

	/**
	 * Everything between the selection and the distance: the definition's base volume, its volume option, and the mute
	 * option. A muted sound is 0, so a loop fades out and a one-shot does not play.
	 */
	private double chainVolume() {
		if (isMuted()) {
			return 0.0;
		}
		double volume = definition.volume();
		String volumeOption = definition.volumeOption();
		if (volumeOption != null && !volumeOption.isEmpty()) {
			volume *= options.volume(volumeOption);
		}
		return DistanceVolume.clamp(volume);
	}

	private boolean isMuted() {
		String muteOption = definition.muteOption();
		return muteOption != null && !muteOption.isEmpty() && !options.enabled(muteOption);
	}

	private boolean fallsOff() {
		return definition.distanceFalloff() && (definition.isSurface() || definition.isNearby());
	}

	private SoundCategory category() {
		return SoundCategories.of(definition.category());
	}

	/** A pitch sampled from the definition's range; a definition without one plays at its recorded pitch. */
	private float pitch() {
		Range range = definition.pitch();
		if (range == null) {
			return DEFAULT_PITCH;
		}
		double low = range.min != null ? range.min : DEFAULT_PITCH;
		double high = range.max != null ? range.max : low;
		if (high < low) {
			double swap = low;
			low = high;
			high = swap;
		}
		double sampled = high > low ? low + random.nextDouble() * (high - low) : low;
		if (!(sampled > 0.0)) {
			return DEFAULT_PITCH;
		}
		return (float) Math.min(Math.max(sampled, MIN_PITCH), MAX_PITCH);
	}

	// --- positions ---------------------------------------------------------------------------------------------

	/**
	 * Where to play, what to play and the extra volume the choice carries.
	 *
	 * <p>Null means there is nothing to play at all this roll: a {@code surface} sound found no surface of its material
	 * in range. A play whose file is null means the chosen state names no files — a covered surface without muffled
	 * files, or wood rain on an open one — which the caller retries rather than counts as a spent roll.</p>
	 */
	private Play place(AmbianceContext ctx) {
		if (definition.isSurface()) {
			return surfacePlay(ctx);
		}
		if (definition.isNearby()) {
			return nearbyPlay(ctx);
		}
		String file = pick(definition.files());
		return file != null
			? new Play(file, (float) ctx.player().x, (float) ctx.player().y, (float) ctx.player().z, 0.0, 1.0)
			: null;
	}

	/**
	 * A rained-on surface of the definition's blockgroup, at most {@link #SURFACE_RADIUS} blocks away. A covered surface
	 * uses the muffled files and multiplies in the muffled volume option, when the definition has both.
	 */
	private Play surfacePlay(AmbianceContext ctx) {
		if (surfaces == null || definition.surfaceGroup() == null) {
			return null;
		}
		List<Surface> found = surfaces.surfaces(ctx, definition.surfaceGroup(), SURFACE_RADIUS);
		if (found == null || found.isEmpty()) {
			return null;
		}
		Surface surface = found.get(random.nextInt(found.size()));

		String[] files = definition.files();
		double volumeFactor = 1.0;
		SoundDefinition.Muffled muffled = definition.muffled();
		if (surface.covered() && definition.hasMuffledFiles()) {
			files = muffled.files();
			String muffledOption = muffled.volumeOption();
			if (muffledOption != null && !muffledOption.isEmpty()) {
				volumeFactor = options.volume(muffledOption);
			}
		}

		String file = pick(files);
		float x = surface.x() + 0.5f;
		float y = surface.y() + 0.5f;
		float z = surface.z() + 0.5f;
		return new Play(file, x, y, z, eyeDistance(ctx, x, y, z), volumeFactor);
	}

	/** A point on the player's own height, somewhere inside the definition's horizontal offset. */
	private Play nearbyPlay(AmbianceContext ctx) {
		String file = pick(definition.files());
		if (file == null) {
			return null;
		}
		double offset = definition.offset();
		double dx = offset > 0.0 ? (random.nextDouble() * 2.0 - 1.0) * offset : 0.0;
		double dz = offset > 0.0 ? (random.nextDouble() * 2.0 - 1.0) * offset : 0.0;
		float x = (float) (ctx.player().x + dx);
		float y = (float) ctx.player().y;
		float z = (float) (ctx.player().z + dz);
		return new Play(file, x, y, z, eyeDistance(ctx, x, y, z), 1.0);
	}

	/** Distance from the player's eye to a played position, which is what the falloff measures. */
	private static double eyeDistance(AmbianceContext ctx, float x, float y, float z) {
		double dx = x - ctx.player().x;
		double dy = y - (ctx.player().y + AmbianceContext.EYE_HEIGHT);
		double dz = z - ctx.player().z;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	private String pick(String[] files) {
		if (files == null || files.length == 0) {
			return null;
		}
		return files[random.nextInt(files.length)];
	}

	private SoundBank bank(AmbianceContext ctx) {
		Minecraft client = ctx.mc();
		if (bank == null || bankOwner != client) {
			bankOwner = client;
			bank = new SoundBank(client);
		}
		return bank;
	}

	/** One resolved play: the sound event, the position, the distance to the eye and any extra volume the state adds. */
	private record Play(String file, float x, float y, float z, double distance, double volumeFactor) {
	}

	@Override
	public String toString() {
		String kind = definition != null && definition.loop() ? ", loop"
			: definition != null && definition.length() > 0 ? ", clip " + definition.length() : ", one-shot";
		return "SoundChannel[" + instanceId + kind + "]";
	}
}
