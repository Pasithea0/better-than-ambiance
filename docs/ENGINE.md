# Ambient engine

Better Than Ambiance is driven by a small data-driven ambience engine modelled on CreativeMD's
AmbientSounds: an environment scan feeds condition evaluation, which drives fading sound channels.
Adding a new ambience (water bodies, birds, cave drips, wind) is a JSON file plus sound assets, not a
new Java class.

This engine does not copy or directly use any code from CreativeMD's AmbientSounds but it does use it as a blueprint and design philosophy. This mod would not be possible without it.

## The three layers

```
1. SCAN      environment-tick (default 40 ticks)
             air pocket, sky, average height, biome samples, block features
             sound-tick (default 4 ticks)
             weather, underwater depth, light, day/night, temperature
                                  |
2. DECIDE    every region's condition is evaluated against the snapshot
             a condition yields a volume between 0 and 1
                                  |
3. PLAY      a sound channel fades its volume toward the target each sound tick
             beds run back to back, calls fire on a pause
             positional sounds pick a rained-on surface near the player
```

Everything the engine reads from the world lives in one immutable `Environment` snapshot per tick.
Conditions never touch the world, and sounds never touch the world, so both can be unit tested.

Channel scheduling runs on every client tick, because `pause` and `fade` values are written in
client ticks (20 per second). Only the scans are throttled: the world-walking half of the environment
scan runs every `environment-tick-time` ticks, and the snapshot is refreshed on `sound-tick-time`.
Deciding once per sound tick but fading once per client tick is what made a 25-40 tick rain pause
take eight seconds in the first cut of this engine.

## Data files

```
assets/betterthanambiance/ambient/config.json      which engines exist, which one is default
assets/betterthanambiance/ambient/<engine>/engine.json
assets/betterthanambiance/ambient/<engine>/regions/<name>.json
assets/betterthanambiance/ambient/<engine>/blockgroups/<name>.json
```

`config.json`:

```json
{ "default-engine": "bta", "engines": ["bta"] }
```

### engine.json

```json
{
  "name": "bta",
  "version": 1,
  "environment-tick-time": 40,
  "sound-tick-time": 4,
  "average-height-scan-distance": 2,
  "average-height-scan-count": 5,
  "biome-scan-distance": 5,
  "biome-scan-count": 3,
  "air-pocket-count": 8000,
  "air-pocket-groups": [
    { "distance": 4, "weight": 10 },
    { "distance": 4, "weight": 5 },
    { "distance": 4, "weight": 2 },
    { "distance": 8, "weight": 1 }
  ],
  "air-distance": 40,
  "air-sky-distance": 13,
  "air-sky-weight": 50,
  "air-min": 0.01,
  "air-max": 0.07,
  "sky-distance": 20,
  "sky-min-count": 20,
  "sky-max-count": 100,
  "fade-volume": 0.005,
  "fade-pitch": 0.005,
  "biome-types": ["surface", "underground"],
  "default-biome-type": "surface",
  "blockgroups": ["metal", "glass", "water", "foliage", "firefly"],
  "regions": ["rain", "thunder", "crickets", "underwater"]
}
```

`blockgroups` and `regions` list the files to load, in load order. Explicit lists keep the loader
working from a jar without classpath directory scanning, and make a missing file a startup error
instead of silence.

- `air-pocket-count` caps the flood fill. Positions are visited breadth first from the player's eye,
  so the cap removes far blocks first, never near ones.
- `air-pocket-groups` turns distance into weight: the first 4 blocks count 10x, the next 4 count 5x,
  and so on. Feature strength is the weighted count, normalised by the maximum possible weight in
  `air-distance`.
- `air-min` / `air-max` map the raw air ratio onto 0..1. Raw air is the scanned air blocks divided by
  the volume of a sphere of `air-distance`, plus the sky bonus.
- `sky` is built from sky-seeing positions: every position within `sky-distance` that can see the sky
  adds `sky-distance - distance` to a counter; the counter is mapped onto 0..1 with `sky-min-count`
  and `sky-max-count`.
- A roof overrides that: if a block within 12 blocks above the eye blocks light, `sky` is 0 and the
  snapshot is marked `roofed`. Blocks of the `foliage` group do not count, so standing under a canopy
  is still being outside. The check runs on every tick, so walking through a door silences the outdoor
  layers at once.
- `season` is the id the world's season manager reports (`spring`, `summer`, `fall`, `winter`, or
  `none` for a dimension without seasons).
- `biome-category` is derived from the strongest scanned biome key, which keeps data readable:
  `nether`, `desert`, `jungle`, `swamp`, `taiga`, `snow`, `forest`, `savanna`, `plains`, `other`.

### blockgroups/<name>.json

```json
{
  "blocks": ["BLOCK_IRON", "BLOCK_GOLD", "BLOCK_STEEL"],
  "ids": [431, 432, 437],
  "tags": ["METAL"]
}
```

Any of the three keys may be used, and they are unioned. `blocks` are `net.minecraft.core.block.Blocks`
field names resolved by reflection at load time; an unknown name is a load error naming the group.
`ids` are numeric block ids for blocks without a constant or from another mod. `tags` are
`BlockTags` field names, so a group can follow a vanilla tag (for example `FIREFLIES_CAN_SPAWN`)
without listing every block.

### regions/<name>.json

A region is a condition plus a list of sounds. Condition fields may also appear on an individual
sound, where they are ANDed with the region's condition and override the same field.

```json
{
  "name": "rain",
  "priority": 1,
  "condition": {
    "weather": ["rain", "storm"],
    "weather-intensity": { "min": 0.1 },
    "biome-type": "surface"
  },
  "volume": 1.0,
  "sounds": [
    {
      "name": "rain_metal",
      "blocks": "rain_metal",
      "position": "surface",
      "pause": { "min": 25, "max": 40 },
      "files": ["betterthanambiance:rain_sounds_metal"],
      "muffled": {
        "files": ["betterthanambiance:rain_sounds_metal_muffled"],
        "volume-option": "betterthanambiance.metalMuffledVolume"
      },
      "volume-option": "betterthanambiance.metalRainVolume",
      "volume": 0.6,
      "pitch": { "min": 0.8, "max": 1.2 },
      "distance-falloff": true
    }
  ]
}
```

Condition fields (all optional, all ANDed):

| Field | Type | Meaning |
|---|---|---|
| `always` | bool | skip every other test |
| `weather` | string[] | `rain`, `snow`, `storm`, `clear` |
| `weather-intensity` | Range | 0..1 storm intensity |
| `day` | bool | day or night |
| `biome-type` | string | `surface` or `underground`, derived from the player's height against the average terrain height |
| `biome-category` | string[] | any of `desert`, `jungle`, `forest`, `plains`, `savanna`, `swamp`, `taiga`, `snow`, `nether`, `other` |
| `seasons` | string[] | any of `spring`, `summer`, `fall`, `winter`, `none` |
| `roofed` | bool | `false` for regions that only belong outdoors, `true` for indoor ones |
| `biomes` | string[] | biome registry keys, matched by suffix (`"plains"` matches `"minecraft:plains"`) |
| `bad-biomes` | string[] | inverse |
| `underwater` | Range | water depth above the eye, 0 when dry |
| `height` | Range | absolute eye Y |
| `relative-height` | Range | eye Y minus average terrain height |
| `light` | Range | full light at the eye (block and sky combined) |
| `block-light` | Range | block light only |
| `sky-light` | Range | sky light only |
| `air` | Range | 0 cramped .. 1 open |
| `sky` | Range | 0 covered .. 1 open to the sky |
| `temperature` | Range | block temperature at the player |
| `features` | FeatureRange[] | `{ "group": "water", "min": 0.05 }` weighted block presence |
| `bad-features` | FeatureRange[] | inverse |
| `standing-on` | string | blockgroup name matched against the block below the player |
| `mute-option` | string | an option id; the condition fails when that boolean is false |

`Range` is `{ "min": n, "max": n, "fade": n, "ramp": bool }`. Both bounds are optional. The value is 1
inside the range, ramps linearly to 0 across `fade` units outside the bound, and is 0 further out. With
no `fade`, the edge is a hard cut. `"ramp": true` replaces the "1 inside" behaviour with a linear ramp
from 0 at `min` to 1 at `max`, which is how a value that should grow with distance is written (rain
intensity, underwater depth).

Sound fields:

| Field | Type | Meaning |
|---|---|---|
| `name` | string | unique inside the region |
| `files` | string[] | sound event ids |
| `muffled` | object | `files` + optional `volume-option`, used when a positional surface is covered |
| `volume` | number | base volume, 0..1 |
| `pitch` | Range | sampled per play for one-shots |
| `volume-option` | string | option id multiplied into the volume |
| `mute-option` | string | option id; the sound is silent when the boolean is false |
| `category` | string | `weather`, `world`, `entity`, `gui`, `music`, `cave` |
| `position` | string | `player` (default), `surface`, `nearby` |
| `blocks` | string | blockgroup a `surface` sound must land on |
| `pause` | Range | ticks of silence after a play; **absent makes the sound continuous** (`interval` still parses as the old name) |
| `chance` | number | probability the sound fires when its pause elapses |
| `loop` | bool | a bed that keeps playing and fades its volume, instead of a one-shot |
| `length` | int | ticks a non-looping clip runs before the engine fades it out; 0 (default) is a fire-and-forget one-shot |
| `fade-in` / `fade-out` | int | ticks a `length` clip takes to reach, and leave, its volume |
| `transition` | int | reserved: ticks spent cross-fading to the next bed file |
| `distance-falloff` | bool | divide the volume by `1 + distance` (surface and nearby positions) |
| `offset` | int | `nearby` only: horizontal spread around the player, in blocks |
| `fade-volume` / `fade-in-volume` / `fade-out-volume` | number | per-tick fade, overrides the engine default |

## Java API

```java
public record AmbianceContext(Minecraft mc, World world, Player player) { ... }   // exists today

// ambient/AmbientEngine.java - the loaded definition, no world access
public final class AmbientEngine {
    public static AmbientEngine load(String name) throws EngineLoadException;     // classpath
    public String name(); public int version();
    public int environmentTickTime(); public int soundTickTime();
    public List<Region> regions(); public BlockGroups blockGroups();
    // scan settings used by the environment scanner (air/min/max/sky/height/biome)
    public EngineScanSettings scan();
}

// ambient/environment/Environment.java - one immutable snapshot
public record Environment(int dimensionId, long worldTime, boolean night,
    boolean raining, boolean snowing, boolean storming, double weatherIntensity,
    int underwater, int absoluteHeight, double averageHeight,
    double relativeHeight, double relativeMinHeight, double relativeMaxHeight,
    int fullLight, int blockLight, int skyLight, double temperature,
    double air, double sky, String biomeType,
    Map<String, Double> biomeVolumes, Map<String, Double> features) {
    public static Builder builder();
}

// ambient/environment/EnvironmentScanner.java - implemented by the world-aware scanner
public interface EnvironmentScanner {
    Environment scan(AmbianceContext ctx, Environment previous, boolean slowTick);
}

// ambient/surface/Surface.java + SurfaceSource.java - supplied to positional sounds
public record Surface(int x, int y, int z, int blockId, boolean covered) {}
public interface SurfaceSource {
    List<Surface> surfaces(AmbianceContext ctx, BlockGroup group, int radius);
}

// ambient/condition/Condition.java
public final class Condition {
    public void init(BlockGroups groups);                 // resolve standing-on / feature groups
    public Selection evaluate(Environment env, OptionLookup options);  // null when it fails
}

public record Selection(double volume) { ... }            // 0..1 product of the condition chain
public record Range(Double min, Double max, Double fade) { public double value(double v); }

// ambient/OptionLookup.java - keeps conditions free of Minecraft option types
public interface OptionLookup {
    float volume(String id);     // 1.0 for unknown ids
    boolean enabled(String id);  // true for unknown ids
}

// ambient/region/Region.java and ambient/sound/SoundDefinition.java - Gson POJOs with init(...)
```

`AmbianceOptions` gains `floatOption(String id)` / `booleanOption(String id)` lookups and a
`OptionLookup` implementation (`AmbianceOptionLookup`); `SoundCategory` mapping stays in the sound
layer because it is a Minecraft type.

`SoundChannel` (sound layer) owns one sound definition's fade state and is created by the runtime,
one per sound definition.

## Verification

- Unit tests: JSON parsing of every shipped engine file, condition/range maths, blockgroup
  resolution, selection multiplication, fade and pause scheduling.
- Build gate: `./gradlew build test`.
- Runtime gate: `runClient` reaches the world, logs `Loaded ambient engine 'bta'` with counts, and
  the debug dump lists the active regions; no exceptions, no mixin failures.

## Debug

Start with `-Dbetterthanambiance.debug=true` to log the environment snapshot and every active region
plus its target volume once every five seconds. This is the BTA equivalent of AmbientSounds'
`/ambient-debug`.


## Tuning against AmbientSounds

This engine follows AmbientSounds by CreativeMD for how a sound is spaced, so its numbers are the reference
worth checking against. In their engine a sound carries `pause` (ticks of silence between plays) and
`length` (ticks a looped stream plays before it stops), with `fade-volume` 0.005 per tick and an optional
`transition` (60 ticks by default) for cross-fading between files. Their loop rule is in
`AmbientSound.loop()`: no `length` and a single file loops forever, a `length` streams for that long and
then waits `pause`, and several files without a `pause` cross-fade into the next file instead of pausing.

The values that shaped ours, in ticks (20 per second):

| Their sound | `pause` | `length` | Reads as |
|---|---|---|---|
| ocean, beach, highland wind | none | none | a continuous loop, never a gap |
| rain | none | 2000 to 4000 | 100 to 200 seconds of looped bed |
| bird-ambience | none | 2000 to 3000 | 100 to 150 seconds |
| cricket | none | 1000 to 1500 | 50 to 75 seconds |
| cave | none | 400 to 700 | 20 to 35 seconds |
| cicadas (desert) | 200 to 500 | 300 to 600 | 10 to 25 seconds of silence, then 15 to 30 of sound |
| owl | 100 to 500 | none | a call every 5 to 25 seconds |
| wolf | 100 to 600 | none | a call every 5 to 30 seconds |
| crow | 800 to 4000 | none | a call every 40 to 200 seconds |
| whale | 100 to 1000 | none | a call every 5 to 50 seconds |
| seagull | 750 to 1000 | none | a call every 37 to 50 seconds |

Ours expresses the same rule as data rather than as a stream flag: a sound that names no `pause` is
continuous, so the channel starts the next file on the tick after the last one ends. Nothing loops forever
and nothing has to be a special case; the bed simply never gets a pause to wait for.

| Region | `pause` | Why |
|---|---|---|
| ocean | none | the sea never stops, so neither does the bed |
| beach | none | same, a step back from the water |
| wind_storm | none | storm wind does not let up |
| wind_altitude, spring and fall | none | the blustery seasons |
| wind_leaves, spring and fall | none | leaves move all season |
| wind_altitude_calm, summer and winter | 80 to 240 | still air, an occasional gust |
| wind_leaves_calm, summer and winter | 60 to 200 | same, a little closer |
| rain | 25 to 40 | not a bed: drops land on the surfaces around the player |

Calls keep gaps close to the reference: owls 200 to 700, wolves 200 to 700, whales 200 to 1000, doves 500
to 1200, seagulls 400 to 1200, crows 600 to 1600. Birds sit between the two: a long bed of song with a real
pause, so the forest is not a loop of the same clip.

