# Architecture

Better Than Ambiance is a client-side ambience mod for Better than Adventure. It plays rain, thunder,
cricket and underwater sounds based on what the player is standing in or under. Nothing is rendered
and nothing is registered with the server, so the whole mod is a set of tick-driven sound layers.

Targets BTA 8.0.1 with HalpLibe 6.2.0, ModMenu 5.0.2 and Java 17 (the build runs on JDK 21). Mod
entrypoints use HalpLibe's event API (`CommonEvents` / `ClientEvents`); the deprecated
`ClientStartEntrypoint` and `OptionsInitEntrypoint` interfaces are not used.

## Layout

```
com.pasithea0.betterthanambiance
  BetterThanAmbiance              common entrypoints: mod id, logger, sounds.json load
  client/
    BetterThanAmbianceClient      client entrypoints: sound repository, options, options page
  core/
    AmbianceContext               record of (client, world, player) plus block/eye helpers
    AmbianceLayer                 one tick signature and a reset
    AmbianceTicker                owns the layer list, guards, world-change resets
    AmbianceRandom                the single Random the layers share
  config/
    OptionIds                     the option id strings, no Minecraft types
    AmbianceOptions               typed Option fields, registration, option accessors
  sound/
    AmbianceSounds                the sound event ids declared in sounds.json
    SoundSystemAccess             the only reflection in the mod (paulscode SoundSystem)
    VorbisCheck                   one cached OGG header check
  rain/                           RainLayer, RainMaterial, BlockRainMaterials, RainSurfaceScanner, RainSearchVolume
  thunder/                        ThunderLayer, ThunderSchedule
  cricket/                        CricketLayer
  underwater/                     UnderwaterLayer, UnderwaterDepth, UnderwaterSound
  gui/                            AmbianceOptionsPage
  mixin/                          MinecraftMixin (one tick hook), MobFireflyClusterMixin
```

## Rules the code follows

- A layer never holds the client, the world or the player. `AmbianceTicker` builds one
  `AmbianceContext` per tick and hands it to each layer. Every layer resets when the world changes,
  the game pauses, or there is no player.
- Options are read as typed fields from `AmbianceOptions`. There is no string lookup at runtime and
  no static cache. Option ids live in `OptionIds` and are unchanged since 2.x, so existing
  `options.txt` files keep their values.
- Block recognition is by `Block` instance (`BlockRainMaterials`), never by numeric id. The numeric
  keys in that table are only there to detect a renumbering and drop the entry with a warning.
- Sound ids come from `AmbianceSounds`; a unit test keeps them in step with `sounds.json`.
- Rain is scanned once per column per scan. `findTopSolidBlock` is the expensive call, so it runs at
  most once per (x, z) instead of once per block in a cube.
- Anything that survives a resource reload (the sound system) is resolved per call, not cached for
  the session. `Minecraft.forceReload()` replaces the sound engine.

## Tests

`./gradlew test` runs plain JUnit 5, with no Minecraft classes loaded:

- `OptionIdsTest`: every option id has an `en_US` and `fr_FR` translation, no duplicates.
- `SoundCatalogTest`: every sound id exists in `sounds.json`, every referenced file is packaged.
- `RainMaterialTest`: the material table's sound ids exist, covered/uncovered variants are coherent.
- `RainSearchVolumeTest`: the search sphere.
- `UnderwaterDepthTest`, `UnderwaterSoundTest`: depth curve and the sound table.
- `ThunderScheduleTest`: the storm timing bands and the intensity rules.
- `AmbianceRandomTest`: the inclusive range helper.

Runtime behaviour needs the client: `./gradlew runClient` and look for the mod's log lines and for
`Mixin apply ... failed` or `Uncaught exception`.
