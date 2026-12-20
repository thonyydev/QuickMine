package net.thonyy.quickmine.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.architectury.platform.Platform;
import net.thonyy.quickmine.MiningShape;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Local presentation settings; never sent to the server or used for mining. */
public final class QuickMineClientConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Settings settings = new Settings();

    private static Path configFile() {
        return Platform.getConfigFolder().resolve("quickmine-client.json");
    }

    public static void load() {
        load(configFile());
    }

    static void load(Path path) {
        try {
            if (Files.notExists(path)) {
                Settings defaults = new Settings();
                write(path, defaults);
                settings = defaults;
                return;
            }
            try (var reader = Files.newBufferedReader(path)) {
                Settings loaded = GSON.fromJson(reader, Settings.class);
                if (loaded == null) {
                    throw new IllegalArgumentException("Empty client configuration");
                }
                loaded.outlineOpacity = Math.clamp(loaded.outlineOpacity, 20, 100);
                settings = loaded;
            }
        } catch (Exception e) {
            System.err.println("[QuickMine] Failed to load client config: " + e.getMessage());
        }
    }

    public static boolean save(boolean outline, boolean count, int opacity) {
        return save(configFile(), outline, count, opacity);
    }

    static boolean save(Path path, boolean outline, boolean count, int opacity) {
        try {
            if (opacity < 20 || opacity > 100) {
                throw new IllegalArgumentException("Outline opacity must be between 20 and 100");
            }
            var updated = settings.copy();
            updated.showOutline = outline;
            updated.showPreviewCount = count;
            updated.outlineOpacity = opacity;
            write(path, updated);
            settings = updated;
            return true;
        } catch (Exception e) {
            System.err.println("[QuickMine] Failed to save client config: " + e.getMessage());
            return false;
        }
    }

    private static void write(Path path, Settings data) throws IOException {
        Files.createDirectories(path.toAbsolutePath().getParent());
        Path temporary = Files.createTempFile(path.toAbsolutePath().getParent(), "quickmine-client-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) {
                GSON.toJson(data, writer);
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

    /** The last shape the player picked; kept across sessions. */
    public static MiningShape shape() {
        return MiningShape.byName(settings.shape);
    }

    public static boolean setShape(MiningShape shape) {
        return setShape(configFile(), shape);
    }

    static boolean setShape(Path path, MiningShape shape) {
        try {
            var updated = settings.copy();
            updated.shape = shape.name();
            write(path, updated);
            settings = updated;
            return true;
        } catch (Exception e) {
            System.err.println("[QuickMine] Failed to save client config: " + e.getMessage());
            return false;
        }
    }

    /** Whether the one-time tip about scrolling to change the shape was already shown. */
    public static boolean shapeHintShown() {
        return settings.shapeHintShown;
    }

    public static boolean markShapeHintShown() {
        return markShapeHintShown(configFile());
    }

    static boolean markShapeHintShown(Path path) {
        try {
            var updated = settings.copy();
            updated.shapeHintShown = true;
            write(path, updated);
            settings = updated;
            return true;
        } catch (Exception e) {
            System.err.println("[QuickMine] Failed to save client config: " + e.getMessage());
            return false;
        }
    }

    public static boolean showOutline() {
        return settings.showOutline;
    }

    public static boolean showPreviewCount() {
        return settings.showPreviewCount;
    }

    public static int outlineOpacity() {
        return settings.outlineOpacity;
    }

    public static int outlineColor(boolean highContrast) {
        int alpha = highContrast ? 255 : Math.round(settings.outlineOpacity * 255.0F / 100);
        return (alpha << 24) | 0xFFFFFF;
    }

    private static final class Settings {
        boolean showOutline = true;
        boolean showPreviewCount = true;
        int outlineOpacity = 40;
        String shape = MiningShape.VEIN.name();
        boolean shapeHintShown = false;

        Settings copy() {
            var copy = new Settings();
            copy.showOutline = showOutline;
            copy.showPreviewCount = showPreviewCount;
            copy.outlineOpacity = outlineOpacity;
            copy.shape = shape;
            copy.shapeHintShown = shapeHintShown;
            return copy;
        }
    }

    private QuickMineClientConfig() {
    }
}
