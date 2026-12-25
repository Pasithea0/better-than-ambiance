# Architecture

Better Than Ambiance is a client-side ambience mod for Better than Adventure. It plays rain, thunder,
cricket and underwater sounds based on what the player is standing in or under. Nothing is rendered
and nothing is registered with the server.

Targets BTA 8.0.1 with HalpLibe 6.2.0, ModMenu 5.0.2 and Java 17 (the build runs on JDK 21). Mod
entrypoints use HalpLibe's event API (`CommonEvents` / `ClientEvents`); the deprecated
`ClientStartEntrypoint` and `OptionsInitEntrypoint` interfaces are not used.

Every sound comes from a data-driven engine: an environment scan feeds condition evaluation, which
drives fading sound channels. `docs/ENGINE.md` is the reference for the data format and the Java API;
this file describes how the pieces fit together at runtime.

## The pipeline

```
1. SCAN      AmbientRuntime ticks the world into one immutable Environment snapshot.
             every sound tick: weather, water depth, light, temperature, block underfoot
             every environment tick: average terrain height, sky exposure, air pocket, biomes
                                  |
2. DECIDE    every Region evaluates its condition against that snapshot
             a condition yields a volume in 0..1, or nothing
                                  |
3. PLAY      one SoundChannel per sound definition fades toward the volume it was given
             beds loop and fade out, one-shots fire on their own interval
             positional sounds ask the surface scanner where to land
```

`MinecraftMixin` makes one call per client tick, `AmbientRuntime.tick(this)`. `AmbientRuntime` is the
only class that owns state between ticks: it loads the engine lazily on the first tick (blockgroup
files resolve `Blocks` by reflection, and `Blocks` is not filled in at mod init), builds the two
scanners and one channel per sound, counts the sound tick cadence, and stops everything on a pause or a
world change. A load failure is a single `ERROR` line and a silent session — nothing is thrown into the
tick loop.

Within a sound tick every region is evaluated and every channel is ticked, *including* the channels of a
region that is not active: that is how a looping bed fades out instead of being cut off. Nothing above
the sound layer touches the world.

## Layout

```
com.pasithea0.betterthanambiance
  BetterThanAmbiance              common entrypoints: mod id, logger, sounds.json load
  client/
    BetterThanAmbianceClient      client entrypoints: sound repository, options, options page
  ambient/
    AmbientRuntime                the only runtime state: lazy load, cadence, channels, debug dump
    AmbientEngine                 the loaded definition (no world access)
    AmbientEngineLoader           reads engine.json, blockgroups and regions from a resource tree
    EngineLoadException           a data problem, never a silent skip
    EngineScanSettings            the scan numbers from engine.json
    OptionLookup                  volume/enabled lookups, free of Minecraft option types
    environment/                  Environment snapshot, BtaEnvironmentScanner, and the tested maths
                                  (AirMath, AirPocketWeights, BiomeMath, HeightMath, SkyMath, WaterDepth)
    block/                        BlockGroup, BlockGroups, BlockReflection
    condition/                    Condition, Range, FeatureRange, Selection
    region/                       Region: one condition plus its sounds
    surface/                      Surface, SurfaceSource, BtaSurfaceScanner, SurfaceScan
    sound/                        SoundDefinition, SoundChannel, SoundBank, Fade, Interval,
                                  DistanceVolume, SoundCategories
  core/
    AmbianceContext               record of (client, world, player) plus block/eye helpers
    AmbianceRandom                the Random the channels share
  config/
    OptionIds                     the option id strings, no Minecraft types
    AmbianceOptions               typed Option fields, registration, option accessors
    AmbianceOptionLookup          OptionLookup backed by AmbianceOptions
  sound/
    AmbianceSounds                the sound event ids declared in sounds.json
    SoundSystemAccess             the only reflection in the mod (paulscode SoundSystem)
    VorbisCheck                   one cached OGG header check
  gui/                            AmbianceOptionsPage
  mixin/                          MinecraftMixin (one tick hook), MobFireflyClusterMixin
```

## Adding an ambience

A new ambience is data, not code: a `regions/<name>.json` file with a condition and its sounds, plus
the `blockgroups/<name>.json` it tests against or lands on (when it needs one), both listed in
`engine.json`. The old hand-written rain, thunder, cricket and underwater packages are gone — those
four ambiences are now the four shipped region files, and nothing has to be recompiled to change them.

## Rules the code follows

- Only `AmbientRuntime` holds state between ticks, and it never holds the client beyond one tick: it
  builds an `AmbianceContext` per sound tick and hands it to the scanners and the channels.
- The engine is loaded on the first tick, never at mod init, because blockgroup files resolve `Blocks`
  constants by reflection.
- A condition and a sound definition never touch the world. Everything they read is the `Environment`
  snapshot, so both are unit tested without Minecraft.
- Options are read through `OptionLookup` by id; the ids live in `OptionIds` and are unchanged since
  2.x, so existing `options.txt` files keep their values. A definition may name a `volume-option` or a
  `mute-option`, and `EngineDataTest` fails if it names one `OptionIds` does not declare.
- Block recognition is `BlockGroup` membership resolved at load: `ids` for raw numbers, `blocks` for
  `Blocks` field names, `tags` for `BlockTags` field names.
- Sound files are sound *events*: a definition names an id declared in `sounds.json`, and the event
  chooses among its ogg files. `EngineDataTest` fails on an id `sounds.json` does not declare.
- The surface scan runs only while a positional sound is actually due, never every tick.
- Anything that survives a resource reload (the sound system) is resolved per call, not cached for
  the session. `Minecraft.forceReload()` replaces the sound engine.

## Tests

`./gradlew test` runs plain JUnit 5, with no Minecraft classes loaded:

- `OptionIdsTest`: every option id has an `en_US` and `fr_FR` translation, no duplicates.
- `SoundCatalogTest`: every sound id exists in `sounds.json`, every referenced file is packaged.
- `EngineDataTest`: the shipped engine data — engine, regions and blockgroups — parsed with Gson
  alone: names, sounds, files, positions, blockgroups and option ids all resolve.
- `EngineLoaderTest`: the loader against a fixture tree (missing files, bad names, defaults).
- `BlockGroupTest`, `ConditionTest`, `RangeTest`, `RangeRampTest`, `SelectionTest`: the decide layer.
- `AirMathTest`, `AirPocketWeightsTest`, `BiomeMathTest`, `HeightMathTest`, `SkyMathTest`,
  `WaterDepthTest`: the scan maths.
- `SoundDefinitionJsonTest`, `FadeTest`, `IntervalTest`, `DistanceVolumeTest`, `SurfaceScanTest`: the
  shipped definitions and the play layer.
- `AmbianceRandomTest`: the inclusive range helper.

Runtime behaviour needs the client: `./gradlew runClient` and look for the mod's log lines, the
`Loaded ambient engine 'bta'` line once, and for `Mixin apply ... failed` or `Uncaught exception`.
`-Dbetterthanambiance.debug=true` logs the environment snapshot and the active regions with their
target volumes every five seconds.
