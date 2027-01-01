## QuickMine 0.7.0 for Minecraft 26.1.2

- Updated to Minecraft 26.1.2 (Fabric and NeoForge). Requires Java 25, Architectury API 20.2.20+ and, on Fabric, Fabric API 0.155.5+.
- New "Tall Staircase Down" shape: like Staircase Down, but each step is one block taller, so you don't hit your head on the way down.
- Replanted saplings are no longer broken by the same click that cut down the tree: they stay until you release the attack button and click again.

First release for 26.1, so it also includes everything from QuickMine 0.6.0 for Minecraft 1.21.11:

- New mining shapes: besides the vein, dig a 3x3 tunnel, a staircase down or up, or a flat layer. Scroll while holding the activation key (or bind "Cycle Mining Shape") to switch; the outline shows the shape before you mine. Shapes skip containers and liquids.
- Crop harvesting: breaking a fully grown crop harvests the grown crops around it and replants them with seeds from the harvest. Young crops are left to grow. Works with wheat, carrots, potatoes, beetroots, nether wart, cocoa and most modded crops.
- Sapling replanting: after cutting down a tree, a sapling is planted where the trunk stood, taken from the tree's drops or a matching one from your inventory.
- New blocked blocks list (`deniedBlocks`): IDs or tags that QuickMine never mines, e.g. spawners.
- New server rules in `quickmine.json`: `harvestCrops`, `replantSaplings`, `allowShapes` and `deniedBlocks`, also in the Advanced screen and in `/quickmine status`.
- Cleaner HUD: the shape and the previewed block count now share one line just above the action bar (e.g. "Staircase Up · 232 blocks"), and the "blocks mined" result shows in the same place. Before, up to four lines in different colors could sit near the middle of the screen.
- Messages and setting descriptions are written as normal sentences and without the repeated "QuickMine:" prefix (English and Portuguese), and "1 block mined" is now singular.
- A one-time tip (a tutorial toast, like vanilla's) explains how to switch shapes the first time you use QuickMine where shapes are allowed; the visual settings screen mentions it too.
- In hold mode, pressing and releasing the key no longer flashes "QuickMine Enabled/Disabled" (the preview already shows it) or replaces other messages such as the Tool Protection notice. Toggle mode still announces both.
- Pressing the QuickMine key on a server without QuickMine (or with a version that can't talk to yours) now says so instead of doing nothing. Mixing 0.5 and 0.6 between client and server never disconnects; QuickMine just stays off.
- Mod Menu and the NeoForge mod list now link to the GitHub repository and its issues page.
