package net.thonyy.quickmine.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.thonyy.quickmine.config.QuickMineConfig;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Edits the parent screen's draft in place; nothing is written until Save on the parent screen. */
public final class QuickMineAdvancedConfigScreen extends Screen {
    private final Screen parent;
    private final QuickMineConfig.Settings draft;
    private final boolean serverControlled;
    private EditBox deniedBlocksField;
    private Component errorMessage;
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
        contentWidth = Math.min(340, width - 24);
        // The local file does not reflect the server's rules, so showing its values would mislead.
        if (!serverControlled) {
            int left = (width - contentWidth) / 2;
            int column = (contentWidth - 6) / 2;
            int right = left + column + 6;
            toggle(left, top + 20, column, "require_tool", () -> draft.requireCorrectTool, v -> draft.requireCorrectTool = v);
            toggle(right, top + 20, column, "variants", () -> draft.matchVariants, v -> draft.matchVariants = v);
            toggle(left, top + 44, column, "trees", () -> draft.fellTrees, v -> draft.fellTrees = v);
            toggle(right, top + 44, column, "saplings", () -> draft.replantSaplings, v -> draft.replantSaplings = v);
            toggle(left, top + 68, column, "crops", () -> draft.harvestCrops, v -> draft.harvestCrops = v);
            toggle(right, top + 68, column, "shapes", () -> draft.allowShapes, v -> draft.allowShapes = v);
            toggle(left, top + 92, column, "xp", () -> draft.collectXp, v -> draft.collectXp = v);
            toggle(right, top + 92, column, "inventory", () -> draft.dropsToInventory, v -> draft.dropsToInventory = v);

            String text = deniedBlocksField == null ? String.join(", ", draft.deniedBlocks) : deniedBlocksField.getValue();
            deniedBlocksField = new EditBox(font, left, top + 132, contentWidth, 20,
                    Component.translatable("screen.quickmine.advanced.denied_blocks"));
            deniedBlocksField.setMaxLength(Math.max(8192, text.length() + 1024));
            deniedBlocksField.setValue(text);
            deniedBlocksField.setTooltip(Tooltip.create(
                    Component.translatable("screen.quickmine.advanced.denied_blocks.description")));
            addRenderableWidget(deniedBlocksField);
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 - 50, top + 202, 100, 20).build());
    }

    private void toggle(int x, int y, int width, String key, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        String base = "screen.quickmine.advanced." + key;
        Supplier<Component> label = () -> Component.translatable(base,
                Component.translatable(getter.get() ? "options.on" : "options.off"));
        addRenderableWidget(Button.builder(label.get(), b -> {
            setter.accept(!getter.get());
            b.setMessage(label.get());
        }).bounds(x, y, width, 20).tooltip(Tooltip.create(Component.translatable(base + ".description"))).build());
    }

    /** Keeps the screen open with an error instead of silently dropping an invalid list. */
    private boolean applyDeniedBlocks() {
        if (deniedBlocksField == null) {
            return true;
        }
        List<String> denied;
        try {
            denied = QuickMineConfig.parseBlockList(deniedBlocksField.getValue());
        } catch (IllegalArgumentException e) {
            errorMessage = Component.translatable("screen.quickmine.config.allowed_blocks.invalid");
            return false;
        }
        errorMessage = QuickMineConfigScreen.unknownBlockError(denied);
        if (errorMessage != null) {
            return false;
        }
        draft.deniedBlocks = denied;
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, top, 0xFFFFFFFF);
        if (!serverControlled) {
            graphics.centeredText(font, Component.translatable("screen.quickmine.advanced.denied_blocks"),
                    width / 2, top + 120, 0xFFFFFFFF);
        }
        Component notice = errorMessage != null ? errorMessage : Component.translatable(serverControlled
                ? "screen.quickmine.config.server_controlled" : "screen.quickmine.advanced.description");
        int color = errorMessage != null ? 0xFFFF5555 : serverControlled ? 0xFFFFDD55 : 0xFFAAAAAA;
        graphics.textWithWordWrap(font, notice, (width - contentWidth) / 2, top + 160, contentWidth, color);
    }

    @Override
    public void onClose() {
        if (applyDeniedBlocks()) {
            minecraft.setScreen(parent);
        }
    }
}
