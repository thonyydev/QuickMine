## QuickMine 0.5.0 for Minecraft 1.21.8

- Updated to Minecraft 1.21.8.
- Ore variants are mined together (e.g. iron ore and deepslate iron ore), using ore tags, so modded ores work too.
- The allowed blocks list accepts tags such as `#c:ores` and `#minecraft:logs`.
- New optional server rule: only start a vein when holding the correct tool.
- New optional tree felling: also breaks the tree's natural leaves (uses tool durability like normal mining).
- Experience orbs from the vein are moved to the player.
- Drops can go to the inventory (leftovers land at your feet) or gather on the first mined block.
- The hunger cost per block is configurable (`exhaustionPerBlock` in `quickmine.json`).
- New commands: `/quickmine status` and `/quickmine reload` (operators).
- New "Advanced" settings screen.
- Fix: veins no longer break blocks inside spawn protection or past the world border.
