package net.thonyy.quickmine.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.architectury.platform.Platform;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.thonyy.quickmine.BlockFilter;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class QuickMineConfig {
    public static final float MAX_EXHAUSTION_PER_BLOCK = 1.0F;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    // Publish a complete snapshot to the integrated server thread after saving. Never mutated once published.
    private static volatile Settings data = new Settings();

    private static Path configFile() {
        return Platform.getConfigFolder().resolve("quickmine.json");
    }

    /** @return false if the file could not be read; the previous settings stay active. */
    public static boolean load() {
        return load(configFile());
    }

    static boolean load(Path path) {
        try {
            if (Files.notExists(path)) {
                Settings defaults = new Settings();
                write(path, defaults);
                data = defaults;
                return true;
            }
            try (Reader reader = Files.newBufferedReader(path)) {
                Settings loaded = GSON.fromJson(reader, Settings.class);
                if (loaded == null) {
                    throw new IllegalArgumentException("Empty configuration");
                }
                loaded.maxBlocks = Math.clamp(loaded.maxBlocks, 1, 256);
                loaded.allowedBlocks = normalizeBlockIds(loaded.allowedBlocks);
                loaded.deniedBlocks = normalizeBlockIds(loaded.deniedBlocks);
                loaded.exhaustionPerBlock = Float.isNaN(loaded.exhaustionPerBlock)
                        ? new Settings().exhaustionPerBlock
                        : Math.clamp(loaded.exhaustionPerBlock, 0.0F, MAX_EXHAUSTION_PER_BLOCK);
                data = loaded;
                return true;
            }
        } catch (Exception e) {
            // Keep the last working configuration and preserve the user's file.
            System.err.println("[QuickMine] Failed to load config: " + e.getMessage());
            return false;
        }
    }

    /** A private, editable copy of the active settings, for screens. */
    public static Settings snapshot() {
        return data.copy();
    }

    public static boolean save(Settings settings) {
        return save(configFile(), settings);
    }

    static boolean save(Path path, Settings settings) {
        try {
            if (settings.maxBlocks < 1 || settings.maxBlocks > 256) {
                throw new IllegalArgumentException("maxBlocks must be between 1 and 256");
            }
            if (!(settings.exhaustionPerBlock >= 0 && settings.exhaustionPerBlock <= MAX_EXHAUSTION_PER_BLOCK)) {
                throw new IllegalArgumentException("exhaustionPerBlock must be between 0 and " + MAX_EXHAUSTION_PER_BLOCK);
            }
            Settings updated = settings.copy();
            updated.allowedBlocks = normalizeBlockIds(settings.allowedBlocks);
            updated.deniedBlocks = normalizeBlockIds(settings.deniedBlocks);
            write(path, updated);
            data = updated;
            return true;
        } catch (Exception e) {
            System.err.println("[QuickMine] Failed to save config: " + e.getMessage());
            return false;
        }
    }

    static boolean saveSettings(Path path, int maxBlocks, boolean toggleMode,
                                boolean protectTool, List<String> allowedBlocks) {
        Settings updated = snapshot();
        updated.maxBlocks = maxBlocks;
        updated.toggleMode = toggleMode;
        updated.protectTool = protectTool;
        updated.allowedBlocks = allowedBlocks;
        return save(path, updated);
    }

    private static void write(Path path, Settings settings) throws IOException {
        Files.createDirectories(path.toAbsolutePath().getParent());
        Path temporary = Files.createTempFile(path.toAbsolutePath().getParent(), "quickmine-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary)) {
                GSON.toJson(settings, writer);
            }
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /** Accepts block ids ({@code iron_ore}) and block tags ({@code #c:ores}), separated by commas. */
    public static List<String> parseBlockList(String text) {
        return text.isBlank() ? List.of() : normalizeBlockIds(List.of(text.split(",", -1)));
    }

    private static List<String> normalizeBlockIds(List<String> entries) {
        if (entries == null) {
            throw new IllegalArgumentException("Block list cannot be null");
        }
        var normalized = new LinkedHashSet<String>();
        for (String entry : entries) {
            String trimmed = entry == null ? "" : entry.trim();
            boolean tag = trimmed.startsWith(BlockFilter.TAG_PREFIX);
            Identifier id = Identifier.tryParse(tag ? trimmed.substring(1) : trimmed);
            if (trimmed.isEmpty() || id == null || (tag && trimmed.length() == 1)) {
                throw new IllegalArgumentException("Invalid block id: " + entry);
            }
            normalized.add(tag ? BlockFilter.TAG_PREFIX + id : id.toString());
        }
        return List.copyOf(normalized);
    }

    public static int getMaxBlocks() {
        return data.maxBlocks;
    }

    public static boolean isToggleMode() {
        return data.toggleMode;
    }

    public static boolean isProtectTool() {
        return data.protectTool;
    }

    public static boolean isRequireCorrectTool() {
        return data.requireCorrectTool;
    }

    public static boolean isMatchVariants() {
        return data.matchVariants;
    }

    public static boolean isFellTrees() {
        return data.fellTrees;
    }

    public static boolean isCollectXp() {
        return data.collectXp;
    }

    public static boolean isDropsToInventory() {
        return data.dropsToInventory;
    }

    public static float getExhaustionPerBlock() {
        return data.exhaustionPerBlock;
    }

    public static List<String> getAllowedBlocks() {
        return List.copyOf(data.allowedBlocks);
    }

    public static List<String> getDeniedBlocks() {
        return List.copyOf(data.deniedBlocks);
    }

    public static boolean isHarvestCrops() {
        return data.harvestCrops;
    }

    public static boolean isReplantSaplings() {
        return data.replantSaplings;
    }

    public static boolean isAllowShapes() {
        return data.allowShapes;
    }

    public static boolean isBlockAllowed(BlockState state) {
        return BlockFilter.allows(data.allowedBlocks, data.deniedBlocks,
                BuiltInRegistries.BLOCK.getKey(state.getBlock()), state::is);
    }

    /** Field names are the JSON keys; missing keys keep these defaults so older files stay valid. */
    public static final class Settings {
        public int maxBlocks = 64;
        public boolean toggleMode = false;
        public boolean protectTool = true;
        public List<String> allowedBlocks = new ArrayList<>();
        public boolean requireCorrectTool = false;
        public boolean matchVariants = true;
        public boolean fellTrees = false; // opt-in: leaves cost tool durability like normal mining
        public boolean collectXp = true;
        public boolean dropsToInventory = true;
        public float exhaustionPerBlock = 0.025F;
        /** Never mined by QuickMine, even when allowedBlocks would allow them; they break normally. */
        public List<String> deniedBlocks = new ArrayList<>();
        public boolean harvestCrops = true;
        public boolean replantSaplings = true;
        public boolean allowShapes = true;

        Settings copy() {
            Settings copy = new Settings();
            copy.maxBlocks = maxBlocks;
            copy.toggleMode = toggleMode;
            copy.protectTool = protectTool;
            copy.allowedBlocks = allowedBlocks == null ? null : List.copyOf(allowedBlocks);
            copy.requireCorrectTool = requireCorrectTool;
            copy.matchVariants = matchVariants;
            copy.fellTrees = fellTrees;
            copy.collectXp = collectXp;
            copy.dropsToInventory = dropsToInventory;
            copy.exhaustionPerBlock = exhaustionPerBlock;
            copy.deniedBlocks = deniedBlocks == null ? null : List.copyOf(deniedBlocks);
            copy.harvestCrops = harvestCrops;
            copy.replantSaplings = replantSaplings;
            copy.allowShapes = allowShapes;
            return copy;
        }
    }

    private QuickMineConfig() {
    }
}
