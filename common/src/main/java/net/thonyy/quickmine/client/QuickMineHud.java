package net.thonyy.quickmine.client;

import dev.architectury.event.events.client.ClientGuiEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.thonyy.quickmine.MiningShape;
import net.thonyy.quickmine.config.QuickMineConfig;
import net.thonyy.quickmine.config.QuickMineClientConfig;

public final class QuickMineHud {

    private static Component message = null;

    private static long showUntil = 0L;
    private static long fadeStart = 0L;

    private static final long DISPLAY_TIME = 1500L;
    private static final long FADE_TIME = 500L;

    public static void register() {
        ClientGuiEvent.RENDER_HUD.register((graphics, deltaTracker) -> {

            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || minecraft.options.hideGui) {
                return;
            }
            int previewCount = QuickMineOutlineRenderer.getPreviewCount();
            if (QuickMineClientConfig.showPreviewCount() && previewCount > 0 && KeyBindings.isActive()
                    && minecraft.screen == null && minecraft.isWindowActive()
                    && minecraft.player.isAlive() && !minecraft.player.isSpectator()) {
                // Without outlines there is nothing to preview on screen, so show only the block count.
                String key = QuickMineClientConfig.showOutline() ? "message.quickmine.preview." : "message.quickmine.count.";
                Component preview = Component.translatable(key + (previewCount == 1 ? "one" : "many"), previewCount);
                graphics.drawString(minecraft.font, preview,
                        (minecraft.getWindow().getGuiScaledWidth() - minecraft.font.width(preview)) / 2,
                        minecraft.getWindow().getGuiScaledHeight() - 115, 0xFFFFFFFF, true);
            }
            MiningShape shape = QuickMineClientConfig.shape();
            if (shape != MiningShape.VEIN && KeyBindings.isActive() && minecraft.screen == null
                    && KeyBindings.shapesAvailable(minecraft)) {
                Component label = Component.translatable("message.quickmine.shape",
                        Component.translatable(shape.translationKey()));
                graphics.drawString(minecraft.font, label,
                        (minecraft.getWindow().getGuiScaledWidth() - minecraft.font.width(label)) / 2,
                        minecraft.getWindow().getGuiScaledHeight() - 128, 0xFFFFFF55, true);
            }
            if (QuickMineConfig.isToggleMode() && KeyBindings.isActive()) {
                Component active = Component.translatable("message.quickmine.toggle_active");
                graphics.drawString(minecraft.font, active,
                        (minecraft.getWindow().getGuiScaledWidth() - minecraft.font.width(active)) / 2,
                        minecraft.getWindow().getGuiScaledHeight() - 100, 0xFF55FF55, true);
            }

            if (message == null) {
                return;
            }

            long now = System.currentTimeMillis();

            if (now >= showUntil) {
                message = null;
                return;
            }

            int alpha = 255;

            if (now >= fadeStart) {
                double progress =
                        (double) (now - fadeStart) / FADE_TIME;

                progress = Math.min(progress, 1.0);

                alpha = (int) Math.round(
                        255.0 * (1.0 - progress)
                );
            }

            if (alpha <= 10) {
                message = null;
                return;
            }

            int textWidth =
                    minecraft.font.width(message);

            int x =
                    (minecraft.getWindow().getGuiScaledWidth() - textWidth) / 2;

            int y =
                    minecraft.getWindow().getGuiScaledHeight() - 85;

            int color =
                    (alpha << 24) | 0x55FF55;

            graphics.drawString(
                    minecraft.font,
                    message,
                    x,
                    y,
                    color,
                    true
            );
        });
    }

    public static void clear() {
        message = null;
        showUntil = 0L;
        fadeStart = 0L;
    }

    public static void show(Component newMessage) {
        message = newMessage;

        long now = System.currentTimeMillis();

        fadeStart = now + DISPLAY_TIME;
        showUntil = fadeStart + FADE_TIME;
    }

    private QuickMineHud() {
    }
}
