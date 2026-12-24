package net.thonyy.quickmine.client;

import dev.architectury.event.events.client.ClientGuiEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.thonyy.quickmine.MiningShape;
import net.thonyy.quickmine.config.QuickMineClientConfig;
import net.thonyy.quickmine.config.QuickMineConfig;

/**
 * One HUD line just above the action bar: the shape and the previewed block count while QuickMine is active
 * (e.g. "Staircase Up · 232 blocks"), replaced for a moment by the result after a vein is mined.
 */
public final class QuickMineHud {
    /** Above the action bar (drawn around height - 68) and the held item name (height - 59). */
    private static final int LINE_OFFSET = 86;
    private static final long DISPLAY_TIME = 1500L;
    private static final long FADE_TIME = 500L;

    private static Component message = null;
    private static long showUntil = 0L;
    private static long fadeStart = 0L;
    private static long shapeChangedAt = 0L;

    public static void register() {
        ClientGuiEvent.RENDER_HUD.register((graphics, deltaTracker) -> render(graphics));
    }

    private static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui) {
            return;
        }
        long now = System.currentTimeMillis();
        if (message != null && now >= showUntil) {
            message = null;
        }
        if (message != null) {
            // The result takes the line for a moment, then fades.
            double fade = now < fadeStart ? 0.0 : Math.min(1.0, (double) (now - fadeStart) / FADE_TIME);
            int alpha = (int) Math.round(255.0 * (1.0 - fade));
            if (alpha > 10) {
                drawCentered(minecraft, graphics, message, (alpha << 24) | 0x55FF55);
            }
            return;
        }
        Component status = statusLine(minecraft, now);
        if (status != null) {
            drawCentered(minecraft, graphics, status, 0xFFFFFFFF);
        }
    }

    private static Component statusLine(Minecraft minecraft, long now) {
        boolean active = KeyBindings.isActive();
        if (!active || minecraft.screen != null || !minecraft.isWindowActive()
                || !minecraft.player.isAlive() || minecraft.player.isSpectator()) {
            return null;
        }
        MutableComponent line = Component.empty();
        MiningShape shape = QuickMineClientConfig.shape();
        if (ActivationState.hudShowsShape(true, shape, now - shapeChangedAt) && KeyBindings.shapesAvailable(minecraft)) {
            line.append(Component.translatable(shape.translationKey()).withStyle(ChatFormatting.YELLOW));
        }
        int previewCount = QuickMineOutlineRenderer.getPreviewCount();
        if (QuickMineClientConfig.showPreviewCount() && previewCount > 0) {
            if (!line.getSiblings().isEmpty()) {
                line.append(Component.literal(" · ").withStyle(ChatFormatting.GRAY));
            }
            // Without outlines there is nothing to preview on screen, so show only the block count.
            String key = QuickMineClientConfig.showOutline() ? "message.quickmine.preview." : "message.quickmine.count.";
            line.append(Component.translatable(key + (previewCount == 1 ? "one" : "many"), previewCount));
        }
        if (line.getSiblings().isEmpty() && QuickMineConfig.isToggleMode()) {
            // Toggle mode outlives the key press, so say it is on even with nothing to preview.
            line.append(Component.translatable("message.quickmine.toggle_active").withStyle(ChatFormatting.GREEN));
        }
        return line.getSiblings().isEmpty() ? null : line;
    }

    private static void drawCentered(Minecraft minecraft, GuiGraphicsExtractor graphics, Component text, int color) {
        graphics.text(minecraft.font, text,
                (minecraft.getWindow().getGuiScaledWidth() - minecraft.font.width(text)) / 2,
                minecraft.getWindow().getGuiScaledHeight() - LINE_OFFSET, color, true);
    }

    public static void shapeChanged() {
        shapeChangedAt = System.currentTimeMillis();
    }

    public static void clear() {
        shapeChangedAt = 0L;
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
