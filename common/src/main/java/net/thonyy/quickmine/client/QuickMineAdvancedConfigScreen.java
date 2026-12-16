package net.thonyy.quickmine.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.thonyy.quickmine.config.QuickMineConfig;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Edits the parent screen's draft in place; nothing is written until Save on the parent screen. */
public final class QuickMineAdvancedConfigScreen extends Screen {
    private final Screen parent;
    private final QuickMineConfig.Settings draft;
    private final boolean serverControlled;
    private int top;
    private int contentWidth;

    public QuickMineAdvancedConfigScreen(Screen parent, QuickMineConfig.Settings draft, boolean serverControlled) {
        super(Component.translatable("screen.quickmine.advanced.title"));
        this.parent = parent;
        this.draft = draft;
        this.serverControlled = serverControlled;
    }

    @Override
    protected void init() {
        top = Math.max(6, (height - 222) / 2);
        contentWidth = Math.min(320, width - 24);
        // The local file does not reflect the server's rules, so showing its values would mislead.
        if (!serverControlled) {
            int y = top + 24;
            y = toggle(y, "require_tool", () -> draft.requireCorrectTool, value -> draft.requireCorrectTool = value);
            y = toggle(y, "variants", () -> draft.matchVariants, value -> draft.matchVariants = value);
            y = toggle(y, "trees", () -> draft.fellTrees, value -> draft.fellTrees = value);
            y = toggle(y, "xp", () -> draft.collectXp, value -> draft.collectXp = value);
            toggle(y, "inventory", () -> draft.dropsToInventory, value -> draft.dropsToInventory = value);
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 - 50, top + 202, 100, 20).build());
    }

    private int toggle(int y, String key, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        String base = "screen.quickmine.advanced." + key;
        Supplier<Component> label = () -> Component.translatable(base,
                Component.translatable(getter.get() ? "options.on" : "options.off"));
        Button button = Button.builder(label.get(), b -> {
            setter.accept(!getter.get());
            b.setMessage(label.get());
        }).bounds((width - contentWidth) / 2, y, contentWidth, 20)
                .tooltip(Tooltip.create(Component.translatable(base + ".description"))).build();
        addRenderableWidget(button);
        return y + 26;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics); // 1.20.1 screens draw their own background
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top, 0xFFFFFFFF);
        Component notice = Component.translatable(serverControlled
                ? "screen.quickmine.config.server_controlled" : "screen.quickmine.advanced.description");
        graphics.drawWordWrap(font, notice, (width - contentWidth) / 2, top + 158, contentWidth,
                serverControlled ? 0xFFFFDD55 : 0xFFAAAAAA);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
