# Building

These jars were compiled directly with `javac` (Java 25), not with Gradle yet. A Gradle setup would be a good contribution.

For each loader and game version:
1. Compile `src/shared-<range>/*.java` together with the matching folder in `loaders/` against the Minecraft jar of that version, plus the loader's API (Fabric API, NeoForge, Forge).
2. Put the `.class` files in a jar together with the contents of `resources/`.
3. Keep only that loader's descriptor: `fabric.mod.json` (Fabric), `META-INF/neoforge.mods.toml` (NeoForge) or `META-INF/mods.toml` (Forge). Set the Minecraft version range in it.
4. Forge and NeoForge need `pack.mcmeta` at the top of the jar. It is included in `resources/`.
5. `resources/*.accesswidener` is for Fabric, `resources/META-INF/accesstransformer.cfg` is for NeoForge and Forge. It opens three small `CreativeModeTab` inner classes.

Which shared folder to use:
- 26.4: `src/shared-26.4` with `loaders/*-26.4`
- 26.1, 26.2 and 26.3: `src/shared-26.1-26.3` with `loaders/*-26.1-26.3`

The Paper plugin in `paper/` is compiled against the Paper API for 26.1 to 26.4.1. Put the resource pack zip inside the jar as `pack.zip`, next to `plugin.yml`.

Status: the jars were compiled and checked against the game's registries, commands and dispensers where possible, but most were not yet tested in a real game. Please report problems with your `latest.log`.
