# Mob Catcher (Fork)

Catch mobs with a net, carry them, and let them out somewhere else. Works with a net you throw by hand or fire from a launcher, and with dispensers.

A fork of **[Mob Catcher](https://github.com/Tfarcenim/Mob-Catcher) by Tfarcenim** (Unlicense), updated for Minecraft 26.1 to 26.4 and extended.

## What is new compared to the original
- Dispenser support
- Better tooltip: mob name, health, baby or adult, owner, villager job
- Protection for tamed pets, named mobs and villagers (each switchable in the config)
- Blocklist for mobs nobody may catch
- Catch and release particles and sounds
- `/mobcatcher log` shows who caught and released what
- Stronger launcher throw
- Releasing on the side of a block works correctly

## Downloads
| Platform | Versions |
|---|---|
| Fabric (needs Fabric API) | 26.1, 26.2, 26.3, 26.4 |
| NeoForge | 26.1, 26.2, 26.3, 26.4 |
| Forge | 26.1, 26.2, 26.3, 26.4 |
| Paper plugin | 26.1 to 26.4.1 |

See the Releases page. The Paper plugin can send `MobCatcherFork-resourcepack.zip` to players for you, see `paper/resources/config.yml`.

## Config
Mods: `config/mobcatcherfork.properties`. Plugin: `plugins/MobCatcherFork/config.yml`.

## Repository layout
- `src/shared-26.4` and `src/shared-26.1-26.3`: game code shared by every loader. The two folders differ because Minecraft changed the dispenser and command code in 26.4.
- `loaders/`: the small entry point for each loader and game version range.
- `resources/`: textures, models, recipes, language file and loader descriptors.
- `paper/`: the Paper plugin.
- `resourcepack/`: the resource pack for the Paper plugin (zip its contents as `MobCatcherFork-resourcepack.zip`, with `pack.mcmeta` at the top).
- `tools/`: helper scripts used to generate resources.

See `BUILDING.md` for how the jars are built.

## Credits
Original mod and textures by Tfarcenim 

## License
Copyright (C) 2026 KitsuneByte

Licensed under AGPL-3.0-or-later. See the [LICENSE](LICENSE) file.
