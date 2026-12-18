## QuickMine 0.5.0 for Minecraft 1.20.1

This version brings everything from QuickMine 0.5.0 (1.21.8) to 1.20.1, for Forge and Fabric.

- Live outline preview of the vein, with a block counter (still shown as a plain count when outlines are hidden).
- Hold or toggle activation, and a key to open the settings.
- Tool protection: the vein stops before your tool breaks.
- Ore variants are mined together (e.g. iron ore and deepslate iron ore), using ore tags, so modded ores work too.
- The allowed blocks list accepts block IDs and tags such as `#forge:ores` and `#minecraft:logs`.
- New optional server rule: only start a vein when holding the correct tool.
- New optional tree felling: also breaks the tree's natural leaves (uses tool durability like normal mining).
- Experience orbs from the vein are moved to the player.
- Drops can go to the inventory (leftovers land at your feet) or gather on the first mined block.
- The hunger cost per block is configurable (`exhaustionPerBlock` in `quickmine.json`).
- Commands: `/quickmine status` and `/quickmine reload` (operators).
- In-game settings screens: main, Advanced and Visual.
- Veins never break blocks inside spawn protection or past the world border.
- Translations: English, Portuguese (Brazil), Spanish, French, German, Russian, Chinese (Simplified), Japanese and Korean.
