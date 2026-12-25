> Historical record of the December 2026 review and refactor plan. The resulting design is in ARCHITECTURE.md.

# bta-rain (Better Than Ambiance 2.1.1) — structure review and refactor plan

Repo: /Users/admin/Documents/GitHub/bta-rain
Base ref: origin/8.0 @ b67cd23 ("Update mod_version to 2.1.1")
Gate today: `JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home ./gradlew build`
Baseline: BUILD SUCCESSFUL, 17s, `test NO-SOURCE` (no tests exist).
Run: 8 files, 1440 LOC in one package, 2 mixins, 43 sound entries, 80 lang keys.

Reference for target style: UselessBullets / UselessSolutions BTA mods
(`BTA_Babric_LegacyUI`, `7.3-fixer`, `BTA_Babric_GuiLabels`): package-per-feature,
`settings/` + `helper/` + `mixins/` split, typed option getters, no string-addressed
global lookups, files that fit on one screen.

---

## Part 1 — What is wrong today (ranked, with evidence)

### A. Structure

| # | Finding | Evidence |
|---|---|---|
| A1 | **One flat package for the whole mod.** Eight classes, one namespace, no feature boundaries. Entrypoint, options, GUI, 4 behaviours, a block-ID table and the sound-id table all live side by side. | `src/main/java/com/pasithea0/betterthanambiance/*.java` |
| A2 | **A god entrypoint.** `BetterThanAmbianceMod` implements 5 framework interfaces, holds the mod id, registers 25 options inline, and documents an unrelated i18n regression in an empty override. | `BetterThanAmbianceMod.java:16`, `:61-99`, `:30-40` |
| A3 | **`SoundManager` is an inheritance base used as a service locator.** It caches `mc`/`world`/`player` in mutable protected fields on a singleton, and every subclass reads those fields. No layer owns its state. | `SoundManager.java:21-23`, `:25-41` |
| A4 | **Options are addressed by string, in three places.** Ids are written in the mod class, again in the GUI, and matched again by sound-name sniffing in the rain manager. A typo in any copy fails silently to a default. | `BetterThanAmbianceMod.java:68-98`, `GuiOptionsPageBetterThanAmbiance.java:16-47`, `RainSoundManager.java:217-229`, `:389-401` |
| A5 | **`RainSoundManager` is a 429-line god class**: orchestration, block mapping, material classification, volume math, distance attenuation and a 2197-position world scan. | `RainSoundManager.java` |
| A6 | **Two competing block tables.** `BlockTypeMappings` maps ids → material sets, while `RainSoundManager.getRainSoundForBlock` re-implements the same mapping as a second `if` chain, and `MaterialType` is used only for an occlusion comparison. Three representations of one fact (`getMaterialType(int)`, `getMaterialType(String)`, `getRainSoundForBlock(int)`). | `BlockTypeMappings.java:99-111`, `RainSoundManager.java:320-378`, `:403-416` |
| A7 | **Sound ids declared twice**: constants in Java and keys in `sounds.json`, with no check that they agree. Five constants are dead and two do not exist in `sounds.json` at all. | `BetterThanAmbianceSounds.java:22,30-31,47-48` |
| A8 | **Hard-coded numeric block ids** with no tie to `Blocks` constants. Bodies are mutable `public static final Set<Integer>`; `MaterialType.OTHER` is unreachable in practice; the enum and the sets can drift. | `BlockTypeMappings.java:7-18`, `:20-83` |
| A9 | **Dead code and unused surfaces**: `forceCleanup`, `clamp`, `clearOptionCache` (its `computeIfAbsent` never caches nulls, so it clears nothing), `betterThanAmbianceOptionsScreen`, `RAIN_LIGHT`, `RAIN_MEDIUM`, `RAIN_SOUNDS_WOOD`, `UNDERWATER_WATER_1/2`, plus 8 unreferenced `.ogg` files (2.7 MB) and two `sounds.json` entries pointing at other sounds' files. | scan in recon; `sounds.json` bubbles_2..5 |
| A10 | **Empty interface implementations used as entrypoint hooks** (`afterClientStart`, `beforeClientStart` in the GUI class) exist only to make the class load. | `GuiOptionsPageBetterThanAmbiance.java:53-60` |

### B. Correctness / robustness

| # | Finding | Evidence |
|---|---|---|
| B1 | **The underwater ambience loop caches a dead `SoundSystem` after `forceReload()`.** `Minecraft.forceReload()` builds a new `SoundEngine` and calls `init()`; `UnderWaterSoundsManager` caches the old object in a static field and only initialises once (`reflectionInitialized = true` before success), so after a language or resource-pack change `stop`/`setVolume` act on an orphan object. | `UnderWaterSoundsManager.java:17-24`, `:86-104`; `Minecraft.forceReload()` at `Minecraft.java:1959-1960` |
| B2 | **Reflection is unnecessary.** `SoundEngine.getSoundSystem()` is `public static paulscode.sound.SoundSystem`, and that type's `playing(String)`, `stop(String)`, `setVolume(String,float)` are public. The 60 lines of `getMethod`/`invoke`, the `reflectionInitialized` flag and three empty catch blocks exist only because the paulscode jar is `runtimeOnly`. | `SoundEngine.java` (javap); build.gradle.kts:49 |
| B3 | **Underwater depth is measured against the top of the world's water, not the player's ceiling.** `getSurfaceY()` scans from `getHeightBlocks()-1` down to 0 for the first water block, so a cave lake under an ocean reports 40 blocks of depth and plays at full volume; ice and enclosed pockets are wrong too. | `UnderWaterSoundsManager.java:244-253` |
| B4 | **The rain sound cooldown is inert.** `playNextRainSound` is only called when `activeSoundTypes` is empty, then `shouldPlaySound` tests `!activeSoundTypes.containsKey(...)` against that same empty map, so the test is always true; the cooldown only gates the whole burst, not per material, and it is measured in wall-clock milliseconds, not ticks. | `RainSoundManager.java:106-108`, `:128-137`, `:139-145`, `:147-156` |
| B5 | **The rain scan is over-budget.** For each of 2197 positions it calls `world.findTopSolidBlock(x,z)`, which walks a chunk column; at 3-tick intervals that is ~730 column walks per tick, every tick it rains, plus a stream allocation per candidate. Only 169 columns are ever needed. | `RainSoundManager.java:277-318`, `World.findTopSolidBlock` |
| B6 | **`getCoveringBlocks` only looks at the player's own column**, so standing under an overhang next door reports "in the open" and skips muffling. | `RainSoundManager.java:252-275` |
| B7 | **World-change state leaks.** None of the managers reset when the player leaves a world; `wasUnderwater`, `nextThunderTick`, `lastRainState`, `activeSoundTypes` carry across. Rejoining while "underwater" skips the fade-in. | `SoundManager.java:25-41`; per-manager fields |
| B8 | **Fixed camera height `1.62` is repeated** in three places (eye height should come from the player/pose API, not a literal). | `UnderWaterSoundsManager.java:164,257`, `CricketSoundManager.java` |
| B9 | **Unchecked `sndManager` in thunder** (`mc.sndManager.playSoundAt` with no null guard) while every other manager guards it. | `ThunderSoundManager.java:70` |
| B10 | **`fabric.mod.json` does not declare HalpLibe**, which the mod uses at class-init time (`HalpLibe.registerMod`) and for entrypoint interfaces. It only works because Babric bundles it. Homepage/sources still point at the old `better-than-rain` repo. | `fabric.mod.json:12-13`, `:36-43` |

### C. Build / repo hygiene

| # | Finding | Evidence |
|---|---|---|
| C1 | The jar is **12.4 MB** because `commons-lang3` is `include()`d as a jar-in-jar and is never imported. | `build.gradle.kts:64-65`; no `org.apache.commons.lang3` import in src |
| C2 | Toolchain pins `JvmVendorSpec.ADOPTIUM` and configures `updateDaemonJvm`, which makes Gradle download a vendor JDK even when a local 17/21 exists. | `build.gradle.kts:68-71`, `:101-104` |
| C3 | `settings.gradle.kts` performs **three HTTPS HEAD requests on every configuration** to pick a Fabric mirror, and registers `foojay-resolver-convention` twice. Offline builds are slow or fail; `foojay_resolver_version` is a property in `gradle.properties` only for this. | `settings.gradle.kts:5-46`, `:58-66` |
| C4 | **No tests, no test infrastructure.** CI runs `./gradlew build` only; `test` has no sources, so nothing guards the option ids, the sound catalog or the geometry math. | `.github/workflows/build.yml`; `test NO-SOURCE` |
| C5 | README states **Java 8**, the wrong clone URL, and the wrong release URL; the feature list claims wood has a normal rain sound (it only has muffled) and lists blocks that are not mapped (`PLASTIC`). | `README.md` |
| C6 | Formatting noise: tabs and spaces mixed inside `BlockTypeMappings` and `build.gradle.kts`; wildcard import `com.pasithea0.betterthanambiance.*` in the mixin; `UnderWater` capitalisation. | `RainSoundManager.java:13`, `MinecraftMixin.java:3`, `BlockTypeMappings.java:61-73` |
| C7 | `.DS_Store` files sit inside `src/` (gitignored, but they are in the working tree and will keep reappearing in diffs and zips). | `find src -name .DS_Store` |

### D. What is already good (keep it)

- Mixin targets are correct and small; the firefly hook is a clean `HEAD` + `cancel`.
- The `initNamespaces` comment documents a real regression precisely. Keep that knowledge, in the right place.
- Sound assets are organised under `assets/<modid>/sounds`, `sounds.json` carries subtitles, and both `en_US` and `fr_FR` are complete for option keys.
- Option ids and sound ids are namespaced and stable; the refactor must not change them.

---

## Part 2 — Target architecture

```
com.pasithea0.betterthanambiance
├── BetterThanAmbiance.java              common entrypoints only (mod init, sounds.json load)
├── client/
│   └── BetterThanAmbianceClient.java    client entrypoints (sound repo, options, page registration)
├── core/
│   ├── AmbianceLayer.java               interface: tick(AmbianceContext) + reset()
│   ├── AmbianceContext.java             record(mc, world, player) + block/eye helpers
│   └── AmbianceTicker.java              owns the layer list, guards, resets on world change
├── config/
│   ├── OptionIds.java                   plain String constants (no Minecraft imports)
│   └── AmbianceOptions.java             typed Option fields, register(), accessors
├── sound/
│   ├── AmbianceSounds.java              sound-id constants (only ids that exist)
│   └── VorbisCheck.java                 one-cached-per-file OGG header check
├── rain/
│   ├── RainLayer.java                   orchestration, cooldowns
│   ├── RainMaterial.java                enum: rain/muffled ids + option ids
│   ├── BlockRainMaterials.java          Block instance → RainMaterial
│   └── RainSurfaceScanner.java          single-pass surface sampling
├── thunder/ThunderLayer.java
├── cricket/CricketLayer.java
├── underwater/
│   ├── UnderwaterLayer.java             depth, intervals, mixing
│   └── UnderwaterAmbience.java          loop control against live SoundSystem
├── gui/AmbianceOptionsPage.java
└── mixin/
    ├── MinecraftMixin.java              one call: AmbianceTicker.tick(this)
    └── MobFireflyClusterMixin.java
```

Rules the refactor must hold:

1. Option ids, sound ids, translation keys and option defaults are **unchanged** (users keep their settings).
2. Behaviour-preserving move in the foundation leaf: same triggers, probabilities, radii, gains and categories. Behaviour fixes land in their own leaf, each with a test or a stated check.
3. No class above ~150 lines. No string option lookup outside `config`. No numeric block ids outside `BlockRainMaterials` (and there only as a documented fallback).
4. Layers never hold `Minecraft`/`World`/`Player`; they receive `AmbianceContext`.
5. Unit tests cover only pure code (no Minecraft class loading): option ids vs lang keys, sound ids vs `sounds.json`, material table integrity, depth curve, cooldown timers.

### Interfaces (pinned, so leaves cannot diverge)

```java
public record AmbianceContext(Minecraft mc, World world, Player player) {
    public int blockX(); public int blockY(); public int blockZ();
    public int eyeY();                       // floor(player.y + player.getEyeHeight())
}

public interface AmbianceLayer {
    void tick(AmbianceContext ctx);
    default void reset() {}
}

public final class AmbianceTicker {
    private static final List<AmbianceLayer> LAYERS = List.of(
        new RainLayer(), new UnderwaterLayer(), new ThunderLayer(), new CricketLayer());
    public static void tick(Minecraft mc);   // guards null/paused/no-world, resets on world change
}
```

`BetterThanAmbianceClient` logs once: `"Better Than Ambiance: N options registered, options page registered"`,
so the launch gate can prove the GUI wiring without clicking.

---

## Part 3 — Leaf plan

| Node | Branch | Depends on | Scope | Acceptance |
|---|---|---|---|---|
| F1 | `wt/refactor/f1-build` | — | build.gradle.kts, settings.gradle.kts, gradle.properties, CI, `.gitattributes`, README | `./gradlew build` exits 0; jar < 5 MB; no ADOPTIUM vendor pin; no HEAD probes in settings; CI runs `test` |
| F2 | `wt/refactor/f2-structure` | — | all of `src/` + resources: core/config/sound/gui/entrypoints, port 4 managers into packages, MinecraftMixin, fabric.mod.json, sounds.json, delete orphan oggs, first tests | `./gradlew build` exits 0; `./gradlew test` runs > 0 tests and passes |
| R1 | `wt/refactor/r1-rain` | F2 | rain/*: Block-instance material map, single-pass scanner, tick-based per-material cooldown, remove BlockTypeMappings + string sniffing + wall clock | `./gradlew build test` green; new rain tests |
| R2 | `wt/refactor/r2-underwater` | F2 | underwater/*: direct SoundSystem (no reflection), resolve per call, depth from head upward, volume table | `./gradlew build test` green |
| R3 | `wt/refactor/r3-ambience` | F2 | thunder/* + cricket/*: null guards, tunables, shared tick math, option access via config | `./gradlew build test` green |

Sequencing: F1 ∥ F2, then R1 ∥ R2 ∥ R3. No two live leaves touch the same file:
F1 owns build files/README; F2 owns everything under `src/`; R1 owns `rain/` + tests;
R2 owns `underwater/`; R3 owns `thunder/` + `cricket/`.
F2 deletes `BlockTypeMappings`; R2 must therefore not reference it (it uses the water
material check instead).

Integration branch: `worker-tree/refactor-2026-12`, cut from `8.0`.
Worktrees: `/Users/admin/Documents/GitHub/worktrees/bta-rain-<node>`.

## Part 4 — Final gate

1. `./gradlew clean build test` on the integration branch, from a clean checkout.
2. `runClient` launch smoke: no `Mixin apply ... failed`, no `Uncaught exception`,
   `0 controllers found!` (first point the client draws), the mod's option/page log line,
   and the underwater sound-system hook line.
3. Diff review: option ids, sound ids, lang keys and defaults unchanged (grep diff).
4. Report per leaf: verdict, gate output, remaining risks.
