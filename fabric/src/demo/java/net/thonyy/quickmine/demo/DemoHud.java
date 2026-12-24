package net.thonyy.quickmine.demo;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Set;

/**
 * Hides vanilla HUD parts during the demo without {@code options.hideGui} (which would also hide
 * the QuickMine preview). Parts are grouped as "crosshair", "hotbar", "bars" and "actionbar";
 * chat, titles, effects and the rest are always hidden.
 */
final class DemoHud {
    private static final Set<String> BARS = Set.of("ARMOR_BAR", "HEALTH_BAR", "FOOD_BAR", "AIR_BAR",
            "MOUNT_HEALTH", "INFO_BAR", "EXPERIENCE_LEVEL", "INFO_BAR_FOREGROUND");

    private static volatile List<String> shown = List.of();

    static void register() {
        for (Field field : VanillaHudElements.class.getFields()) {
            if (!Modifier.isStatic(field.getModifiers()) || field.getType() != Identifier.class) {
                continue;
            }
            String group = switch (field.getName()) {
                case "CROSSHAIR" -> "crosshair";
                case "HOTBAR" -> "hotbar";
                case "OVERLAY_MESSAGE" -> "actionbar";
                default -> BARS.contains(field.getName()) ? "bars" : "hidden";
            };
            try {
                Identifier id = (Identifier) field.get(null);
                HudElementRegistry.replaceElement(id, original -> (graphics, deltaTracker) -> {
                    if (!DemoClock.session() || shown.contains(group)) {
                        original.extractRenderState(graphics, deltaTracker);
                    }
                });
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    static void show(List<String> parts) {
        shown = List.copyOf(parts);
    }

    static boolean shows(String part) {
        return shown.contains(part);
    }

    private DemoHud() {
    }
}
