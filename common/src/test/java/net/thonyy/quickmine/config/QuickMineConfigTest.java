package net.thonyy.quickmine.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class QuickMineConfigTest {
    @TempDir Path directory;
    Path path;

    @BeforeEach void reset() {
        path = directory.resolve("quickmine.json");
        QuickMineConfig.load(path);
    }

    @Test void legacyConfigurationKeepsTheExistingLimitAndAddsSafeDefaults() throws Exception {
        Files.writeString(path, "{\"maxBlocks\":128}");
        QuickMineConfig.load(path);
        assertEquals(128, QuickMineConfig.getMaxBlocks());
        assertFalse(QuickMineConfig.isToggleMode());
        assertTrue(QuickMineConfig.isProtectTool());
        assertTrue(QuickMineConfig.getAllowedBlocks().isEmpty());
        assertFalse(QuickMineConfig.isRequireCorrectTool());
        assertTrue(QuickMineConfig.isMatchVariants());
        assertFalse(QuickMineConfig.isFellTrees());
        assertTrue(QuickMineConfig.isCollectXp());
        assertTrue(QuickMineConfig.isDropsToInventory());
        assertEquals(0.025F, QuickMineConfig.getExhaustionPerBlock());
        assertTrue(QuickMineConfig.getDeniedBlocks().isEmpty());
        assertTrue(QuickMineConfig.isHarvestCrops());
        assertTrue(QuickMineConfig.isReplantSaplings());
        assertTrue(QuickMineConfig.isAllowShapes());
    }

    /** A complete file as QuickMine 0.5.x writes it, with every 0.5 rule changed from its default. */
    @Test void fullFileFromVersion05LoadsWithNewRulesAtTheirDefaults() throws Exception {
        Files.writeString(path, """
                {
                  "maxBlocks": 200,
                  "toggleMode": true,
                  "protectTool": false,
                  "allowedBlocks": [
                    "minecraft:iron_ore",
                    "#minecraft:logs"
                  ],
                  "requireCorrectTool": true,
                  "matchVariants": false,
                  "fellTrees": true,
                  "collectXp": false,
                  "dropsToInventory": false,
                  "exhaustionPerBlock": 0.1
                }
                """);
        assertTrue(QuickMineConfig.load(path));

        assertEquals(200, QuickMineConfig.getMaxBlocks());
        assertTrue(QuickMineConfig.isToggleMode());
        assertFalse(QuickMineConfig.isProtectTool());
        assertEquals(List.of("minecraft:iron_ore", "#minecraft:logs"), QuickMineConfig.getAllowedBlocks());
        assertTrue(QuickMineConfig.isRequireCorrectTool());
        assertFalse(QuickMineConfig.isMatchVariants());
        assertTrue(QuickMineConfig.isFellTrees());
        assertFalse(QuickMineConfig.isCollectXp());
        assertFalse(QuickMineConfig.isDropsToInventory());
        assertEquals(0.1F, QuickMineConfig.getExhaustionPerBlock());
        // New in 0.6.0: the defaults of QuickMineConfig.Settings.
        QuickMineConfig.Settings defaults = new QuickMineConfig.Settings();
        assertEquals(defaults.deniedBlocks, QuickMineConfig.getDeniedBlocks());
        assertEquals(defaults.harvestCrops, QuickMineConfig.isHarvestCrops());
        assertEquals(defaults.replantSaplings, QuickMineConfig.isReplantSaplings());
        assertEquals(defaults.allowShapes, QuickMineConfig.isAllowShapes());

        // The first save in 0.6 keeps the old rules and writes the new ones.
        assertTrue(QuickMineConfig.save(path, QuickMineConfig.snapshot()));
        String saved = Files.readString(path);
        assertTrue(saved.contains("\"maxBlocks\": 200"), saved);
        assertTrue(saved.contains("\"deniedBlocks\": []"), saved);
        assertTrue(saved.contains("\"allowShapes\": true"), saved);
    }

    @Test void blockedListAndNewRulesSurviveSaveAndReload() {
        var settings = QuickMineConfig.snapshot();
        settings.deniedBlocks = List.of("spawner", " #minecraft:beds", "minecraft:spawner");
        settings.harvestCrops = false;
        settings.replantSaplings = false;
        settings.allowShapes = false;
        assertTrue(QuickMineConfig.save(path, settings));
        QuickMineConfig.load(directory.resolve("defaults.json"));
        assertTrue(QuickMineConfig.load(path));
        assertEquals(List.of("minecraft:spawner", "#minecraft:beds"), QuickMineConfig.getDeniedBlocks());
        assertFalse(QuickMineConfig.isHarvestCrops());
        assertFalse(QuickMineConfig.isReplantSaplings());
        assertFalse(QuickMineConfig.isAllowShapes());
    }

    @Test void allSettingsSurviveSaveAndReload() {
        assertTrue(QuickMineConfig.saveSettings(path, 32, true, false, List.of("iron_ore", "minecraft:iron_ore", "example:ruby_ore")));
        QuickMineConfig.load(directory.resolve("defaults.json"));
        QuickMineConfig.load(path);
        assertEquals(32, QuickMineConfig.getMaxBlocks());
        assertTrue(QuickMineConfig.isToggleMode());
        assertFalse(QuickMineConfig.isProtectTool());
        assertEquals(List.of("minecraft:iron_ore", "example:ruby_ore"), QuickMineConfig.getAllowedBlocks());
    }

    @Test void listEditorTrimsAndDeduplicatesIds() {
        assertEquals(List.of("minecraft:iron_ore", "example:ruby"),
                QuickMineConfig.parseBlockList(" iron_ore, minecraft:iron_ore, example:ruby "));
        assertEquals(List.of(), QuickMineConfig.parseBlockList("  "));
    }

    @Test void malformedListIsRejectedRatherThanSilentlyAllowingAllBlocks() {
        for (String input : List.of("stone,", ",stone", "stone,,dirt", "Invalid:BLOCK", "minecraft:bad id")) {
            assertThrows(IllegalArgumentException.class, () -> QuickMineConfig.parseBlockList(input), input);
        }
    }

    @Test void badFileKeepsTheLastGoodSettingsAndIsNotOverwritten() throws Exception {
        QuickMineConfig.saveSettings(path, 12, true, true, List.of("iron_ore"));
        for (String invalid : List.of("{broken", "null", "{\"allowedBlocks\":null}", "{\"allowedBlocks\":[null]}")) {
            Files.writeString(path, invalid);
            assertFalse(QuickMineConfig.load(path));
            assertEquals(12, QuickMineConfig.getMaxBlocks());
            assertEquals(List.of("minecraft:iron_ore"), QuickMineConfig.getAllowedBlocks());
            assertEquals(invalid, Files.readString(path));
        }
    }

    @Test void failedSaveDoesNotChangeActiveSettings() throws Exception {
        Path occupied = directory.resolve("occupied");
        Files.createDirectories(occupied);
        Files.writeString(occupied.resolve("keep.txt"), "keep");
        assertFalse(QuickMineConfig.saveSettings(occupied, 4, true, false, List.of("stone")));
        assertEquals(64, QuickMineConfig.getMaxBlocks());
        assertFalse(QuickMineConfig.isToggleMode());
        assertEquals("keep", Files.readString(occupied.resolve("keep.txt")));
        try (var files = Files.list(directory)) {
            assertTrue(files.noneMatch(file -> file.toString().endsWith(".tmp")));
        }
    }

    @Test void invalidLimitCannotOverwriteTheFile() throws Exception {
        String before = Files.readString(path);
        assertFalse(QuickMineConfig.saveSettings(path, 0, true, false, List.of()));
        assertFalse(QuickMineConfig.saveSettings(path, 257, true, false, List.of()));
        assertEquals(before, Files.readString(path));
    }

    @Test void loadedLimitsAreClamped() throws Exception {
        Files.writeString(path, "{\"maxBlocks\":999}");
        QuickMineConfig.load(path);
        assertEquals(256, QuickMineConfig.getMaxBlocks());
        Files.writeString(path, "{\"maxBlocks\":-20}");
        QuickMineConfig.load(path);
        assertEquals(1, QuickMineConfig.getMaxBlocks());
    }

    @Test void callersCannotMutateThePublishedBlockList() {
        QuickMineConfig.saveSettings(path, 64, false, true, List.of("stone"));
        assertThrows(UnsupportedOperationException.class, () -> QuickMineConfig.getAllowedBlocks().clear());
        assertEquals(List.of("minecraft:stone"), QuickMineConfig.getAllowedBlocks());
    }

    @Test void newSettingsSurviveSaveAndReload() {
        var settings = QuickMineConfig.snapshot();
        settings.requireCorrectTool = true;
        settings.matchVariants = false;
        settings.fellTrees = true;
        settings.collectXp = false;
        settings.dropsToInventory = false;
        settings.exhaustionPerBlock = 0.5F;
        settings.allowedBlocks = List.of("#c:ores", "iron_ore");
        assertTrue(QuickMineConfig.save(path, settings));
        QuickMineConfig.load(directory.resolve("defaults.json"));
        assertTrue(QuickMineConfig.load(path));
        assertTrue(QuickMineConfig.isRequireCorrectTool());
        assertFalse(QuickMineConfig.isMatchVariants());
        assertTrue(QuickMineConfig.isFellTrees());
        assertFalse(QuickMineConfig.isCollectXp());
        assertFalse(QuickMineConfig.isDropsToInventory());
        assertEquals(0.5F, QuickMineConfig.getExhaustionPerBlock());
        assertEquals(List.of("#c:ores", "minecraft:iron_ore"), QuickMineConfig.getAllowedBlocks());
    }

    @Test void snapshotEditsDoNotLeakIntoActiveSettings() {
        var settings = QuickMineConfig.snapshot();
        settings.maxBlocks = 3;
        settings.fellTrees = true;
        assertEquals(64, QuickMineConfig.getMaxBlocks());
        assertFalse(QuickMineConfig.isFellTrees());
    }

    @Test void blockListAcceptsTagsAndRejectsEmptyTags() {
        assertEquals(List.of("#minecraft:logs", "#c:ores/iron", "minecraft:stone"),
                QuickMineConfig.parseBlockList("#logs, #c:ores/iron , stone"));
        for (String input : List.of("#", "# ", "#Bad:Tag", "##logs")) {
            assertThrows(IllegalArgumentException.class, () -> QuickMineConfig.parseBlockList(input), input);
        }
    }

    @Test void hungerCostIsClampedOnLoadAndValidatedOnSave() throws Exception {
        Files.writeString(path, "{\"exhaustionPerBlock\":5}");
        QuickMineConfig.load(path);
        assertEquals(QuickMineConfig.MAX_EXHAUSTION_PER_BLOCK, QuickMineConfig.getExhaustionPerBlock());
        Files.writeString(path, "{\"exhaustionPerBlock\":-1}");
        QuickMineConfig.load(path);
        assertEquals(0.0F, QuickMineConfig.getExhaustionPerBlock());
        var settings = QuickMineConfig.snapshot();
        for (float invalid : new float[]{-0.1F, 1.5F, Float.NaN}) {
            settings.exhaustionPerBlock = invalid;
            assertFalse(QuickMineConfig.save(path, settings), Float.toString(invalid));
        }
    }
}
