# Third party notices

## AmbientSounds sound library

The ambience samples under `src/main/resources/assets/betterthanambiance/sounds/as/` come from
[AmbientSounds](https://github.com/CreativeMD/AmbientSounds) by CreativeMD, used under the GNU Lesser
General Public License, version 3. The license text is in `licenses/AmbientSounds-LGPL-3.0.txt`.

The files are unmodified copies, taken from the upstream repository and renamed only where the mod needed
a shorter sound event name. The rest of this mod is MIT licensed as stated in `LICENSE`; the AmbientSounds
samples keep their own LGPL-3.0 terms. Builds of this mod ship a copy of the license text under
`licenses/` and a copy of this notice at the root of the jar.

Sounds already covered by this mod's own library are not duplicated: rain, thunder, underwater ambience
and crickets are excluded. So are the AmbientSounds warden samples (no equivalent creature in BTA) and the
mushroom field clips, since BTA 8.0.1 has no mushroom fields to place them in.

No Java source from AmbientSounds is used. The ambience engine in `src/main/java` was written for this
mod against the BTA APIs; what it shares with upstream is the shape of the data, not the code: the JSON
key names (`environment-tick-time`, `air-distance`, `sky-distance` and the rest) and part of the default
scan tuning follow the format documented in their `engine.md`, because the engine was designed to read the
same kind of configuration.
