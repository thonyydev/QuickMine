# QuickMine

A lightweight vein miner for Minecraft. Hold a key while mining and QuickMine breaks the whole connected ore vein (or tree) at once, with a live outline showing exactly which blocks will go.

![QuickMine previewing a diamond vein, then mining all of it at once](docs/media/hero.gif)

**Download:** [CurseForge](https://www.curseforge.com/projects/1189025)

## Features

- **Live preview:** an outline of the vein and a block counter while you hold the key.
- **Hold or toggle** activation, plus an optional key to open the settings.
- **Tool protection:** the vein stops before your tool breaks.
- **Ore variants together:** iron ore and deepslate iron ore are mined as one vein. Uses ore tags, so ores from other mods work too.
- **Allowed blocks list:** block IDs and tags such as `#c:ores` or `#minecraft:logs`.
- **Mining shapes:** besides the vein, dig a 3x3 tunnel, a staircase down or up, or a flat layer (scroll while holding the key).
- **Farming:** harvest and replant whole fields of grown crops; replant a sapling after felling a tree.
- **Optional rules:** require the correct tool, fell whole trees (natural leaves included), XP and drops sent to the player, configurable hunger cost.
- **Server-authoritative:** on a server, its rules apply to everyone. Claim mods, spawn protection and the world border are respected.
- **Translations:** English, Portuguese (Brazil), Spanish, French, German, Russian, Chinese (Simplified), Japanese and Korean.

> **Newer:** QuickMine 0.7.0 for Minecraft 26.1.2 adds a taller staircase shape and keeps replanted saplings safe from the click that cut down the tree. See the [`26.1.2`](../../tree/26.1.2) branch.

## Supported versions

| Minecraft | Loaders | Branch | Requires |
|---|---|---|---|
| 26.1.2 | Fabric, NeoForge | [`26.1.2`](../../tree/26.1.2) | Architectury API (+ Fabric API on Fabric) |
| 1.21.11 | Fabric, NeoForge | [`1.21.11`](../../tree/1.21.11) | Architectury API (+ Fabric API on Fabric) |
| 1.21.10 | Fabric, NeoForge | [`1.21.10`](../../tree/1.21.10) | Architectury API (+ Fabric API on Fabric) |
| 1.21.8 | Fabric, NeoForge | [`1.21.8`](../../tree/1.21.8) | Architectury API (+ Fabric API on Fabric) |
| 1.20.1 | Fabric, Forge | [`1.20.1`](../../tree/1.20.1) | Architectury API (+ Fabric API on Fabric) |

### Older versions

These earlier releases are still available on [CurseForge](https://www.curseforge.com/projects/1189025) but are no longer updated, and their source predates this repository.

| Minecraft | Last version | Loaders |
|---|---|---|
| 1.21.7 | 0.4.1 | Fabric, NeoForge |
| 1.21.6 | 0.4.0 | Fabric, NeoForge |
| 1.21.5 | 0.3.0 | Fabric, NeoForge |
| 1.21.4 | 0.2.1 | Fabric, NeoForge |
| 1.21.3 | 0.2.0 | Fabric, NeoForge |
| 1.21.1 | 0.4.2 (Fabric, NeoForge), 0.1.1 (Forge) | Fabric, NeoForge, Forge |
| 1.21 | 0.1.0 | Forge |

Install the mod on both the client and the server. [Mod Menu](https://modrinth.com/mod/modmenu) is optional on Fabric and adds the settings button.

## Usage

- Hold **V** (rebindable under Options > Controls > Key Binds > QuickMine) and mine a block.
- While holding the key, **scroll** to switch shapes: Vein, 3x3 Tunnel, Staircase Down, Staircase Up, Flat Layer (1.21.11+).
- `/quickmine status` shows the active rules; `/quickmine reload` (operators) reloads the config file.

## Configuration

Server rules live in `config/quickmine.json` and can also be edited in game (Mod Menu on Fabric, the Mods screen on Forge/NeoForge). Missing fields keep their defaults, so modpacks can ship a partial file.

| Field | Default | Description |
|---|---|---|
| `maxBlocks` | `64` | Maximum blocks per vein (1-256). |
| `toggleMode` | `false` | Press the key once to enable, again to disable. |
| `protectTool` | `true` | Stop before the tool would break. |
| `allowedBlocks` | `[]` | Block IDs or `#tags`; empty means all blocks. |
| `deniedBlocks` | `[]` | Block IDs or `#tags` QuickMine never mines (1.21.11+). |
| `requireCorrectTool` | `false` | Only start a vein with the right tool for the block. |
| `matchVariants` | `true` | Mine related variants (e.g. deepslate ores) together. |
| `fellTrees` | `false` | Also break the tree's natural leaves (uses tool durability). |
| `collectXp` | `true` | Move experience orbs to the player. |
| `dropsToInventory` | `true` | Put drops in the inventory; otherwise they gather at the first block. |
| `exhaustionPerBlock` | `0.025` | Hunger exhaustion per extra block (0-1). |
| `harvestCrops` | `true` | Harvest grown crops together and replant them (1.21.11+). |
| `replantSaplings` | `true` | Plant a sapling where a felled tree stood (1.21.11+). |
| `allowShapes` | `true` | Let players use the tunnel, staircase and layer shapes (1.21.11+). |

Visual options (outline, counter, opacity) are per player in `config/quickmine-client.json`.

## Building

Requires JDK 21, or JDK 25 on the 26.1.2 branch (the 1.20.1 branch compiles for Java 17 but Gradle still runs on 21).

```sh
./gradlew build          # jars in fabric/build/libs and neoforge/build/libs (forge/ on 1.20.1)
./gradlew :common:test   # unit tests
./gradlew :fabric:runClient
```

Each Minecraft version lives on its own branch; releases are tagged `v<mod version>+<minecraft version>`.

## License

[MIT](LICENSE)
