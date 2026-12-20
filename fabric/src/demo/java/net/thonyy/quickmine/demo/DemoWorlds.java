package net.thonyy.quickmine.demo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.util.List;
import java.util.Optional;

/** Creates the demo world: one layer of grass over the void, creative with cheats, fixed seed. */
public final class DemoWorlds {
    static final long SEED = 20261220L;

    public static void create(Minecraft minecraft, String id) {
        DemoDirector.LOGGER.info("[demo] Creating world '{}'", id);
        LevelSettings settings = new LevelSettings(id, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                new GameRules(WorldDataConfiguration.DEFAULT.enabledFeatures()), WorldDataConfiguration.DEFAULT);
        minecraft.createWorldOpenFlows().createFreshLevel(id, settings, new WorldOptions(SEED, false, false),
                DemoWorlds::dimensions, new TitleScreen());
    }

    private static WorldDimensions dimensions(HolderLookup.Provider registries) {
        HolderGetter<Biome> biomes = registries.lookupOrThrow(Registries.BIOME);
        FlatLevelGeneratorSettings flat = FlatLevelGeneratorSettings.getDefault(biomes,
                        registries.lookupOrThrow(Registries.STRUCTURE_SET),
                        registries.lookupOrThrow(Registries.PLACED_FEATURE))
                .withBiomeAndLayers(List.of(new FlatLayerInfo(1, Blocks.GRASS_BLOCK)), Optional.empty(),
                        biomes.getOrThrow(Biomes.PLAINS));
        return WorldPresets.createNormalWorldDimensions(registries)
                .replaceOverworldGenerator(registries, new FlatLevelSource(flat));
    }

    private DemoWorlds() {
    }
}
