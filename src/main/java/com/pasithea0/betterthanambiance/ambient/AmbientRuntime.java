package com.pasithea0.betterthanambiance.ambient;

import com.pasithea0.betterthanambiance.BetterThanAmbiance;
import com.pasithea0.betterthanambiance.ambient.condition.Selection;
import com.pasithea0.betterthanambiance.ambient.environment.BtaEnvironmentScanner;
import com.pasithea0.betterthanambiance.ambient.environment.Environment;
import com.pasithea0.betterthanambiance.ambient.region.Region;
import com.pasithea0.betterthanambiance.ambient.sound.SoundChannel;
import com.pasithea0.betterthanambiance.ambient.sound.SoundDefinition;
import com.pasithea0.betterthanambiance.ambient.surface.BtaSurfaceScanner;
import com.pasithea0.betterthanambiance.config.AmbianceOptionLookup;
import com.pasithea0.betterthanambiance.core.AmbianceContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The runtime owner of the ambient engine: the only class that holds engine state between client ticks.
 *
 * <p>Everything expensive is built once per session, lazily on the first tick, because loading the engine resolves
 * {@code Blocks} constants by reflection and {@code Blocks} is not filled in at mod init. A load failure is one
 * error line and a silent session; nothing here ever throws into the tick loop.</p>
 *
 * <p>One client tick only counts toward a sound tick every {@code sound-tick-time} ticks. On a sound tick the
 * environment scanner refreshes the snapshot — running its world-walking half every
 * {@code environment-tick-time / sound-tick-time} sound ticks — then every region is evaluated and every sound
 * channel is ticked, <em>including channels whose region is inactive</em>, which is how a looping bed fades out
 * instead of being cut off. A channel that throws is the channel's own problem ({@link SoundChannel} contains it);
 * a region whose condition throws costs one warning and its channels fade out.</p>
 */
public final class AmbientRuntime {
	/** The engine the shipped data names as default. */
	private static final String ENGINE_NAME = "bta";

	/** Ticks between two debug dumps, so five seconds of play at twenty ticks per second. */
	private static final int DEBUG_INTERVAL = 100;

	/**
	 * Sound ticks a region may keep its last selection after its condition stops matching. Scans are noisy (the air
	 * pocket and the water in reach drift by a few percent between two samples), and without this hold a region that
	 * sits on a threshold blinks off every other scan and fades every clip out after a second or two.
	 */
	private static final int SELECTION_GRACE_TICKS = 10;

	/** How many of the strongest block features the debug dump shows. */
	private static final int DEBUG_FEATURES = 3;

	private static final String DEBUG_PROPERTY = "betterthanambiance.debug";

	private static AmbientEngine engine;
	private static BtaEnvironmentScanner scanner;
	private static BtaSurfaceScanner surfaces;
	private static OptionLookup options;
	private static List<ActiveRegion> regions = List.of();

	/** Set once the engine failed to load; the session then stays quiet instead of retrying every tick. */
	private static boolean disabled;

	/** Client ticks since the last reset, for the debug cadence. */
	private static long ticks;
	/** Sound ticks since the last reset, for the slow-scan cadence. */
	private static long soundTicks;
	/** Client ticks counted toward the next sound tick. */
	private static int soundCounter;

	private static World lastWorld;
	/** The previous snapshot, so a fast scan can copy the slow half; null forces the next scan to be slow. */
	private static Environment lastEnvironment;
	/** Per-region selection from the last scan; channels read it on every client tick. */
	private static Selection[] selections = new Selection[0];

	private static boolean scanWarned;

	private AmbientRuntime() {
	}

	/**
	 * One client tick. Called from the client tick hook; never throws.
	 */
	public static void tick(Minecraft mc) {
		if (mc == null || mc.currentWorld == null || mc.thePlayer == null) {
			stopChannels();
			return;
		}

		World world = mc.currentWorld;
		if (world != lastWorld) {
			// A new world (or the first one this session): everything playing belongs to the old one.
			stopChannels();
			lastWorld = world;
			lastEnvironment = null;
			soundTicks = 0;
			soundCounter = 0;
		}

		if (mc.isGamePaused) {
			// Nothing may accumulate while paused, or a menu left open would fire a burst on resume.
			stopChannels();
			return;
		}

		if (!ensureLoaded()) {
			return;
		}

		ticks++;

		boolean soundDue = ++soundCounter >= engine.soundTickTime();
		if (soundDue) {
			soundCounter = 0;
			soundTicks++;
			refresh(mc, world);
		}

		if (lastEnvironment == null) {
			return;
		}

		// Channels run on every client tick, not only on sound ticks: interval and fade values are written in client
		// ticks, and the engine was four times too slow when they were applied once per sound tick.
		AmbianceContext ctx = new AmbianceContext(mc, world, mc.thePlayer);
		for (int index = 0; index < regions.size(); index++) {
			Selection selection = index < selections.length ? selections[index] : null;
			for (SoundChannel channel : regions.get(index).channels) {
				channel.tick(ctx, lastEnvironment, selection);
			}
		}
	}

	/** Rescans the world, re-evaluates every region, and stores the selections the channels use until the next scan. */
	private static void refresh(Minecraft mc, World world) {
		AmbianceContext ctx = new AmbianceContext(mc, world, mc.thePlayer);

		Environment env;
		try {
			env = scanner.scan(ctx, lastEnvironment, isSlowTick());
		} catch (RuntimeException e) {
			reportScanFailure(e);
			return;
		}
		lastEnvironment = env;

		if (selections.length != regions.size()) {
			selections = new Selection[regions.size()];
		}

		boolean debug = Boolean.getBoolean(DEBUG_PROPERTY);
		StringBuilder active = debug ? new StringBuilder() : null;

		for (int index = 0; index < regions.size(); index++) {
			ActiveRegion runtime = regions.get(index);
			Selection selection = evaluate(runtime, env);

			if (selection != null) {
				runtime.hold = selection;
				runtime.holdSince = soundTicks;
			} else if (runtime.hold != null && soundTicks - runtime.holdSince < SELECTION_GRACE_TICKS) {
				selection = runtime.hold;
			}

			selections[index] = selection;
			if (active != null && selection != null) {
				if (active.length() > 0) {
					active.append(", ");
				}
				active.append(runtime.name).append('=').append(format(selection.volume()));
			}
		}

		if (debug && ticks % DEBUG_INTERVAL == 0) {
			logDebug(env, active != null ? active.toString() : "");
		}
	}

	/**
	 * Stops every channel and forgets the last snapshot, so the next tick starts as if the world had just loaded.
	 * The loaded engine is kept: it does not depend on the world.
	 */
	public static void reset() {
		stopChannels();
		lastWorld = null;
		lastEnvironment = null;
		selections = new Selection[0];
		for (ActiveRegion runtime : regions) {
			runtime.hold = null;
			runtime.holdSince = 0;
		}
		soundTicks = 0;
		soundCounter = 0;
		ticks = 0;
		scanWarned = false;
	}

	/** Loads and builds the engine on the first call; false when it is disabled for this session. */
	private static boolean ensureLoaded() {
		if (engine != null) {
			return true;
		}
		if (disabled) {
			return false;
		}
		try {
			AmbientEngine loaded = AmbientEngine.load(ENGINE_NAME);
			build(loaded);
			engine = loaded;
			return true;
		} catch (EngineLoadException | RuntimeException e) {
			disabled = true;
			BetterThanAmbiance.LOGGER.error(
				"Better Than Ambiance: ambient engine '{}' failed to load, ambience is disabled for this session: {}",
				ENGINE_NAME, String.valueOf(e), e);
			return false;
		}
	}

	/** Creates the scanners and one channel per sound of every region. Called once, after a successful load. */
	private static void build(AmbientEngine loaded) {
		scanner = new BtaEnvironmentScanner(loaded);
		surfaces = new BtaSurfaceScanner();
		options = AmbianceOptionLookup.INSTANCE;

		List<ActiveRegion> built = new ArrayList<>();
		for (Region region : loaded.regions()) {
			List<SoundChannel> channels = new ArrayList<>();
			for (SoundDefinition definition : region.sounds()) {
				channels.add(new SoundChannel(region.name(), definition, loaded, surfaces));
			}
			built.add(new ActiveRegion(region, channels));
		}
		regions = List.copyOf(built);
	}

	/**
	 * True when this sound tick also runs the world-walking half of the scan. The cadence is one slow scan per
	 * {@code environment-tick-time / sound-tick-time} sound ticks; when the two settings are equal, or the environment
	 * tick is shorter, every sound tick is slow and the division is never performed.
	 */
	private static boolean isSlowTick() {
		int environment = engine.environmentTickTime();
		int sound = engine.soundTickTime();
		if (sound <= 0 || environment <= sound) {
			return true;
		}
		return soundTicks % (environment / sound) == 0;
	}

	/** The region's selection, or null when it does not apply — including when its condition throws. */
	private static Selection evaluate(ActiveRegion runtime, Environment env) {
		try {
			return runtime.region.evaluate(env, options);
		} catch (RuntimeException e) {
			if (!runtime.warned) {
				runtime.warned = true;
				BetterThanAmbiance.LOGGER.warn("Ambient region '{}' failed and is skipped until it works ({})",
					runtime.name, String.valueOf(e), e);
			}
			return null;
		}
	}

	private static void stopChannels() {
		for (ActiveRegion runtime : regions) {
			for (SoundChannel channel : runtime.channels) {
				channel.stop();
			}
		}
	}

	private static void reportScanFailure(RuntimeException error) {
		if (scanWarned) {
			return;
		}
		scanWarned = true;
		BetterThanAmbiance.LOGGER.warn("Ambient environment scan failed; keeping the previous snapshot ({})",
			String.valueOf(error), error);
	}

	// --- debug ---------------------------------------------------------------------------------------------------

	/** One INFO block every {@link #DEBUG_INTERVAL} ticks, the in-game equivalent of AmbientSounds' debug command. */
	private static void logDebug(Environment env, String activeRegions) {
		StringBuilder line = new StringBuilder("Ambient debug:");
		line.append("\n  environment: dimension=").append(env.dimensionId())
			.append(" night=").append(env.night())
			.append(" rain=").append(env.raining())
			.append(" snow=").append(env.snowing())
			.append(" storm=").append(env.storming())
			.append(" intensity=").append(format(env.weatherIntensity()))
			.append(" underwater=").append(env.underwater())
			.append(" height=").append(env.absoluteHeight())
			.append(" average-height=").append(format(env.averageHeight()))
			.append(" relative-height=").append(format(env.relativeHeight()))
			.append(" relative-band=[").append(format(env.relativeMinHeight()))
			.append("..").append(format(env.relativeMaxHeight())).append(']')
			.append(" light=").append(env.fullLight())
			.append(" block-light=").append(env.blockLight())
			.append(" sky-light=").append(env.skyLight())
			.append(" temperature=").append(format(env.temperature()))
			.append(" air=").append(format(env.air()))
			.append(" sky=").append(format(env.sky()))
			.append(" roofed=").append(env.roofed())
			.append(" season=").append(env.season())
			.append(" biome-category=").append(env.biomeCategory())
			.append(" biome-type=").append(env.biomeType());

		line.append("\n  features: ").append(topFeatures(env.features()));
		line.append("\n  biomes: ").append(describe(env.biomeVolumes()));
		line.append("\n  regions: ").append(activeRegions.isEmpty() ? "none" : activeRegions);

		BetterThanAmbiance.LOGGER.info(line.toString());
	}

	/** The strongest scanned block features, largest first, so the dump stays readable in a cave or a forest. */
	private static String topFeatures(Map<String, Double> features) {
		if (features == null || features.isEmpty()) {
			return "none";
		}

		List<Map.Entry<String, Double>> sorted = new ArrayList<>(features.entrySet());
		sorted.sort((left, right) -> Double.compare(right.getValue(), left.getValue()));

		StringBuilder text = new StringBuilder();
		int shown = 0;
		for (Map.Entry<String, Double> entry : sorted) {
			if (shown >= DEBUG_FEATURES) {
				break;
			}
			if (shown > 0) {
				text.append(", ");
			}
			text.append(entry.getKey()).append('=').append(format(entry.getValue()));
			shown++;
		}
		return text.toString();
	}

	private static String describe(Map<String, Double> volumes) {
		if (volumes == null || volumes.isEmpty()) {
			return "none";
		}

		StringBuilder text = new StringBuilder();
		for (Map.Entry<String, Double> entry : volumes.entrySet()) {
			if (text.length() > 0) {
				text.append(", ");
			}
			text.append(entry.getKey()).append('=').append(format(entry.getValue()));
		}
		return text.toString();
	}

	private static String format(double value) {
		return String.format(Locale.ROOT, "%.2f", value);
	}

	/** One region with its channels, and whether a failure of its condition has already been reported. */
	private static final class ActiveRegion {
		private final Region region;
		private final String name;
		private final List<SoundChannel> channels;
		private boolean warned;
		/** Last selection that matched, kept for {@link #SELECTION_GRACE_TICKS} so a noisy scan cannot blink. */
		private Selection hold;
		private long holdSince;

		private ActiveRegion(Region region, List<SoundChannel> channels) {
			this.region = region;
			this.name = region.name();
			this.channels = List.copyOf(channels);
		}
	}
}
