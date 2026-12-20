package net.thonyy.quickmine.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class QuickMineClientConfigTest {
    @TempDir Path directory;
    private Path path;

    @BeforeEach void reset() {
        path = directory.resolve("quickmine-client.json");
        QuickMineClientConfig.load(path);
    }

    @Test void defaultsKeepTheWhiteOutlineAndEnableTheCounter() {
        assertTrue(QuickMineClientConfig.showOutline());
        assertTrue(QuickMineClientConfig.showPreviewCount());
        assertEquals(40, QuickMineClientConfig.outlineOpacity());
        assertEquals(0x66FFFFFF, QuickMineClientConfig.outlineColor(false));
        assertEquals(0xFFFFFFFF, QuickMineClientConfig.outlineColor(true));
    }

    @Test void independentVisibilityAndOpacitySurviveReload() {
        assertTrue(QuickMineClientConfig.save(path, false, true, 80));
        QuickMineClientConfig.load(directory.resolve("defaults.json"));
        QuickMineClientConfig.load(path);
        assertFalse(QuickMineClientConfig.showOutline());
        assertTrue(QuickMineClientConfig.showPreviewCount());
        assertEquals(0xCCFFFFFF, QuickMineClientConfig.outlineColor(false));
        assertTrue(QuickMineClientConfig.save(path, true, false, 20));
        QuickMineClientConfig.load(path);
        assertTrue(QuickMineClientConfig.showOutline());
        assertFalse(QuickMineClientConfig.showPreviewCount());
        assertEquals(0x33FFFFFF, QuickMineClientConfig.outlineColor(false));
    }

    @Test void missingFieldsKeepDefaults() throws Exception {
        Files.writeString(path, "{\"showOutline\":false}");
        QuickMineClientConfig.load(path);
        assertFalse(QuickMineClientConfig.showOutline());
        assertTrue(QuickMineClientConfig.showPreviewCount());
        assertEquals(40, QuickMineClientConfig.outlineOpacity());
    }

    @Test void corruptFilesPreserveWorkingSettingsAndOriginalContents() throws Exception {
        QuickMineClientConfig.save(path, false, false, 60);
        for (String invalid : new String[]{"{broken", "null", "[]"}) {
            Files.writeString(path, invalid);
            QuickMineClientConfig.load(path);
            assertFalse(QuickMineClientConfig.showOutline());
            assertFalse(QuickMineClientConfig.showPreviewCount());
            assertEquals(60, QuickMineClientConfig.outlineOpacity());
            assertEquals(invalid, Files.readString(path));
        }
    }

    @Test void failedWriteKeepsActiveSettingsAndCleansTemporaryFile() throws Exception {
        Path occupied = directory.resolve("occupied");
        Files.createDirectories(occupied);
        Files.writeString(occupied.resolve("keep.txt"), "keep");
        assertFalse(QuickMineClientConfig.save(occupied, false, false, 80));
        assertTrue(QuickMineClientConfig.showOutline());
        assertEquals(40, QuickMineClientConfig.outlineOpacity());
        assertEquals("keep", Files.readString(occupied.resolve("keep.txt")));
        try (var files = Files.list(directory)) {
            assertTrue(files.noneMatch(file -> file.toString().endsWith(".tmp")));
        }
    }

    @Test void invalidOpacityCannotOverwriteExistingFile() throws Exception {
        String original = Files.readString(path);
        assertFalse(QuickMineClientConfig.save(path, false, false, 19));
        assertFalse(QuickMineClientConfig.save(path, false, false, 101));
        assertEquals(original, Files.readString(path));
        assertEquals(40, QuickMineClientConfig.outlineOpacity());
    }

    @Test void manuallyEditedOpacityIsClampedAndHighContrastStaysVisible() throws Exception {
        Files.writeString(path, "{\"outlineOpacity\":-10}");
        QuickMineClientConfig.load(path);
        assertEquals(20, QuickMineClientConfig.outlineOpacity());
        assertEquals(0xFFFFFFFF, QuickMineClientConfig.outlineColor(true));
        Files.writeString(path, "{\"outlineOpacity\":999}");
        QuickMineClientConfig.load(path);
        assertEquals(100, QuickMineClientConfig.outlineOpacity());
        assertEquals(0xFFFFFFFF, QuickMineClientConfig.outlineColor(false));
    }

    @Test void visualOptionsDoNotChangeMiningSettingsOrFile() throws Exception {
        Path mining = directory.resolve("quickmine.json");
        QuickMineConfig.load(mining);
        QuickMineConfig.saveSettings(mining, 17, true, false, java.util.List.of("stone"));
        String original = Files.readString(mining);
        QuickMineClientConfig.save(path, false, false, 100);
        assertEquals(original, Files.readString(mining));
        assertEquals(17, QuickMineConfig.getMaxBlocks());
        assertTrue(QuickMineConfig.isToggleMode());
        assertFalse(QuickMineConfig.isProtectTool());
        assertEquals(java.util.List.of("minecraft:stone"), QuickMineConfig.getAllowedBlocks());
    }

    @Test void chosenShapeSurvivesReloadAndOtherSaves() {
        assertEquals(net.thonyy.quickmine.MiningShape.VEIN, QuickMineClientConfig.shape());
        assertTrue(QuickMineClientConfig.setShape(path, net.thonyy.quickmine.MiningShape.STAIRS));
        assertTrue(QuickMineClientConfig.save(path, false, true, 60));
        QuickMineClientConfig.load(directory.resolve("defaults.json"));
        QuickMineClientConfig.load(path);
        assertEquals(net.thonyy.quickmine.MiningShape.STAIRS, QuickMineClientConfig.shape());
        assertFalse(QuickMineClientConfig.showOutline());
    }

    @Test void shapeTipIsShownOnceAndRemembered() {
        assertFalse(QuickMineClientConfig.shapeHintShown());
        assertTrue(QuickMineClientConfig.markShapeHintShown(path));
        // Other saves keep it, and it survives a reload.
        assertTrue(QuickMineClientConfig.save(path, false, true, 60));
        QuickMineClientConfig.load(path);
        assertTrue(QuickMineClientConfig.shapeHintShown());
    }
}
