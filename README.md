<div align="center">
  <img src="src/main/resources/icon.png" alt="Better Than Ambiance Icon" width="128" height="128">
</div>

# Better Than Ambiance!

An ambiance mod for **Better than Adventure!** (a b1.7.3 fork). It places weather, water and wildlife
sounds in the world around the player: rain that sounds different on every material, thunder, wind, the
sea, caves, and a library of animal calls, all chosen by where the player is and what surrounds them.

*Inspired by [Cool Rain by Jaiz](https://modrinth.com/mod/coolrain) for later versions, and built on the
sample library of [AmbientSounds](https://github.com/CreativeMD/AmbientSounds) by CreativeMD. AmbientSounds is GPLv3 and no code has been reused in the making of this mod.* 

## Features

### Ambience by place

Every layer is driven by the surroundings rather than by a timer: the mod scans the air around the
player, the sky above, the blocks in reach, the biome and the weather, and only then decides which sounds
belong there.

| Layer | Plays when |
| --- | --- |
| **Rain** | It rains on the surface. The material under the player picks the sound (see below) |
| **Thunder** | A storm is overhead. Each strike gets its own direction and distance |
| **Wind** | Storms, high places, or standing in leaves. Never underwater |
| **Ocean** | Near open water. Long soft waves, closer together than the rest |
| **Beach** | On the shore, where water is close but does not surround the player |
| **Birds** | Daytime birdsong on the surface, jungle birds in hot biomes, quieter night calls |
| **Cicadas** | Warm biomes in the day, with a drier variant for deserts |
| **Crickets** | Night on the surface |
| **Crows, doves, owls, seagulls** | Calls placed around the player, one at a time |
| **Frogs** | Near water at night, with a separate cave variant |
| **Wolves** | Cold biomes |
| **Whales** | Deep water |
| **Caves** | Underground ambience, deeper and wetter the further down a player goes |
| **Suspense** | Deep caves, sparse and quiet |
| **Underwater** | Submerged, muffled by the water |

### Settings

The options page is grouped so a player can go from "too much" to "just right" in one row:

- **Presets** at the top: Realistic, Rich, Weather only, Quiet and Off. Choosing one sets every toggle and
  volume at once, and the row reads **Custom** as soon as anything else is changed by hand.
- **Frequency** per category: Weather, Creatures, Water and Caves. Each slider stretches or tightens the
  gaps between sounds for that whole category, from a quarter of the normal spacing to twice it.
- **A toggle and a volume** for every family: rain (with a volume per material), thunder, crickets,
  underwater, birds, cicadas, crows, doves, frogs, owls, seagulls, whales, wolves, cave, wind, ocean and
  suspense.

Sounds fade in and out, a sound already playing is never restarted on top of itself, and a layer that
stops applying fades out instead of cutting off.

### Rain by material

- **Block of Iron** - Normal and muffled
- **Block of Gold** - Normal and muffled
- **Block of Steel** - Normal and muffled
- **Ice** - Normal and muffled
- **Glass** - Normal and muffled
- **Tinted Glass** - Normal and muffled
- **Reinforced Glass** - Normal and muffled
- **Leaves** - Normal
- **Water** - Normal
- **Lava** - Normal
- **Wood Planks** - Muffled only
- **Wool** - Normal and muffled
- **Lamps** - Normal and muffled
- **Paper Wall (Block)** - Normal and muffled
- **Noteblocks** - Normal
- **Cobblestone** - Normal and muffled
- **Nether Coal** - Normal
- **Nether Coal Block** - Normal
- **Molten Pumice** - Normal

### Demo video!

[![Better Than Ambiance Demo](https://i.vimeocdn.com/video/2038877204-c6f8ad98c2b00f05547a75265512860cf3c30446f2e45f1ad3fdd25f3d350c6e-d?mw=800&mh=450&q=70)](https://vimeo.com/1102976873?share=copy)

## Installation

### Prerequisites
- **BTA! 8.0.1**
- [**Babric**](https://github.com/Turnip-Labs/babric-instance-repo/releases)
- **HalpLibe 6.2.0** or newer (included with Babric)

### Steps
1. Download the latest release from the [Releases](https://github.com/Pasithea0/better-than-ambiance/releases) page
2. Place the `.jar` file in your `mods` folder
3. Launch the game
4. Configure your preferences in the options menu

## Credits

### AmbientSounds by CreativeMD

Most of the wildlife and water samples come from
[AmbientSounds](https://github.com/CreativeMD/AmbientSounds) by
[CreativeMD](https://github.com/CreativeMD), used under the **GNU Lesser General Public License, version 3**.
That covers the birds, cicadas, crows, doves, frogs, owls, seagulls, whales, wolves, cave, underworld,
wind, ocean, beach and suspense clips.

The samples are unmodified copies of the upstream files. The license text is in
[`licenses/AmbientSounds-LGPL-3.0.txt`](licenses/AmbientSounds-LGPL-3.0.txt), and
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) lists exactly what was taken and what was left out: the
mod's own rain, thunder, cricket and underwater sounds were not duplicated, and the upstream warden sample
has no equivalent creature in BTA.

If you enjoy these sounds, give the original mod a try on a modern version of Minecraft. The library, and
much of the tuning, comes from it.

### Other

- Rain ambiance inspired by [Cool Rain by Jaiz](https://modrinth.com/mod/coolrain).

## How it works

Three layers, all data driven:

1. An **environment scan** measures the air pocket around the player, the sky above, the average height,
   the biome, the weather, the liquids nearby and the blocks in reach.
2. **Region conditions** decide whether a region applies, and how strongly.
3. **Sound channels** play the result as faded, looped beds or as positioned one-shots, one instance per
   sound, with the gaps between plays scaled by the player's frequency sliders.

Regions, block groups and the tuning live under
`src/main/resources/assets/betterthanambiance/ambient/bta/`, and the format is written down in
[`docs/ENGINE.md`](docs/ENGINE.md).

## Development

### Prerequisites
- **JDK 21** to run Gradle (the build is launched with a Java 21 JDK)
- **Git**

The mod itself targets **Java 17**, so the build needs a Java 17 toolchain as well. If you have a local JDK 17 installed, Gradle will use it; otherwise it can download one.

### Setup
1. Clone the repository:
   ```bash
   git clone https://github.com/Pasithea0/better-than-ambiance.git
   cd better-than-ambiance
   ```

2. Install dependencies and build the project:
   ```bash
   ./gradlew build
   ```

3. Run the unit tests (pure logic only: engine data, sound channels, options and presets):
   ```bash
   ./gradlew test
   ```

4. Run the live test (launches Minecraft with the mod):
   ```bash
   ./gradlew runClient
   ```

The development setup will automatically download all required dependencies and launch Minecraft with your mod loaded for testing.

## Releasing

1. Pushing to `8.0` rewrites the draft release with everything since the last tag. Edit its notes
   if you want to.
2. Publish the draft, tagged `v2.2.0`. That is the whole release.

`release.yml` takes the version from the tag, writes `mod_version = 2.2.0` into `gradle.properties`,
builds, attaches `betterthanambiance-<version>.jar`, the sources jar and `sha256sums.txt`, reads the
release back to confirm the assets landed, and commits the version bump to `8.0`.

To rebuild a release's jars (for example after a failed run), run the **Release** workflow by hand
with that tag as the input.

## License

The mod's code is licensed under the **MIT License** - see the [LICENSE](LICENSE) file for details.

The bundled AmbientSounds samples keep their own terms: **LGPL-3.0**, as stated in
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md). If you redistribute a build of this mod, keep both
license files with it.

## Support

- **Issues**: [Report bugs or request features](https://github.com/Pasithea0/better-than-ambiance/issues)
