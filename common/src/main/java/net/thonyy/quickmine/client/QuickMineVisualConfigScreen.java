package net.thonyy.quickmine.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.thonyy.quickmine.config.QuickMineClientConfig;

public final class QuickMineVisualConfigScreen extends Screen {
    private final Screen parent;
    private boolean outline = QuickMineClientConfig.showOutline();
    private boolean count = QuickMineClientConfig.showPreviewCount();
    private int opacity = QuickMineClientConfig.outlineOpacity();
    private Component error;
    private int top;
    private int contentWidth;

    public QuickMineVisualConfigScreen(Screen parent) {
        super(Component.translatable("screen.quickmine.visual.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        top = Math.max(6, (height - 212) / 2);
        contentWidth = Math.min(320, width - 24);
        int left = (width - contentWidth) / 2;
        addRenderableWidget(Button.builder(outlineLabel(), button -> {
            outline = !outline;
            button.setMessage(outlineLabel());
        }).bounds(left, top + 36, contentWidth, 20).build());
        addRenderableWidget(Button.builder(opacityLabel(), button -> {
            opacity = opacity >= 100 ? 20 : Math.min(100, (opacity / 20 + 1) * 20);
            button.setMessage(opacityLabel());
        }).bounds(left, top + 62, contentWidth, 20)
                .tooltip(Tooltip.create(Component.translatable("screen.quickmine.visual.opacity.description"))).build());
        addRenderableWidget(Button.builder(countLabel(), button -> {
            count = !count;
            button.setMessage(countLabel());
        }).bounds(left, top + 88, contentWidth, 20)
                .tooltip(Tooltip.create(Component.translatable("screen.quickmine.visual.count.description"))).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.quickmine.config.save"), button -> {
            if (QuickMineClientConfig.save(outline, count, opacity)) {
                onClose();
            } else {
                error = Component.translatable("screen.quickmine.config.save_failed");
            }
        }).bounds(width / 2 - 105, top + 192, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(width / 2 + 5, top + 192, 100, 20).build());
    }

    private Component outlineLabel() {
        return Component.translatable("screen.quickmine.visual.outline", Component.translatable(outline ? "options.on" : "options.off"));
    }

    private Component countLabel() {
        return Component.translatable("screen.quickmine.visual.count", Component.translatable(count ? "options.on" : "options.off"));
    }

    private Component opacityLabel() {
        return Component.translatable("screen.quickmine.visual.opacity", opacity);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics); // 1.20.1 screens draw their own background
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top, 0xFFFFFFFF);
        graphics.drawWordWrap(font, Component.translatable("screen.quickmine.visual.description"),
                (width - contentWidth) / 2, top + 120, contentWidth, 0xFFAAAAAA);
        if (error != null) {
            graphics.drawWordWrap(font, error, (width - contentWidth) / 2, top + 158, contentWidth, 0xFFFF5555);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
