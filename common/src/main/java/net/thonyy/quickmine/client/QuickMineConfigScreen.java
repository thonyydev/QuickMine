package net.thonyy.quickmine.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.thonyy.quickmine.BlockFilter;
import net.thonyy.quickmine.config.QuickMineConfig;

import java.util.List;

public final class QuickMineConfigScreen extends Screen {
    private final Screen parent;
    /** Unsaved edits, shared with the advanced screen; written only by Save. */
    private final QuickMineConfig.Settings draft = QuickMineConfig.snapshot();
    private EditBox maxBlocksField;
    private EditBox allowedBlocksField;
    private Component errorMessage;
    private boolean serverControlled;
    private int top;
    private int contentWidth;

    public QuickMineConfigScreen(Screen parent) {
        super(Component.translatable("screen.quickmine.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        top = Math.max(6, (height - 252) / 2);
        contentWidth = Math.min(340, width - 24);
        int left = (width - contentWidth) / 2;
        serverControlled = isServerControlled(minecraft);
        String maxText = maxBlocksField == null ? Integer.toString(draft.maxBlocks) : maxBlocksField.getValue();
        String blockText = allowedBlocksField == null ? String.join(", ", draft.allowedBlocks) : allowedBlocksField.getValue();

        maxBlocksField = new EditBox(font, width / 2 - 60, top + 36, 120, 20,
                Component.translatable("screen.quickmine.config.max_blocks"));
        maxBlocksField.setMaxLength(3);
        maxBlocksField.setValue(maxText);
        maxBlocksField.setEditable(!serverControlled);
        maxBlocksField.active = !serverControlled;
        addRenderableWidget(maxBlocksField);

        addRenderableWidget(Button.builder(modeLabel(), button -> {
            draft.toggleMode = !draft.toggleMode;
            button.setMessage(modeLabel());
        }).bounds(left, top + 62, contentWidth, 20)
                .tooltip(Tooltip.create(Component.translatable("screen.quickmine.config.mode.description"))).build());

        Button protection = Button.builder(protectionLabel(), button -> {
            draft.protectTool = !draft.protectTool;
            button.setMessage(protectionLabel());
        }).bounds(left, top + 88, contentWidth, 20)
                .tooltip(Tooltip.create(Component.translatable("screen.quickmine.config.protect.description"))).build();
        protection.active = !serverControlled;
        addRenderableWidget(protection);

        allowedBlocksField = new EditBox(font, left, top + 126, contentWidth, 20,
                Component.translatable("screen.quickmine.config.allowed_blocks"));
        allowedBlocksField.setMaxLength(Math.max(8192, blockText.length() + 1024));
        allowedBlocksField.setValue(blockText);
        allowedBlocksField.setEditable(!serverControlled);
        allowedBlocksField.active = !serverControlled;
        addRenderableWidget(allowedBlocksField);

        // Sub-screens on one row, Save/Cancel on the bottom row, as in vanilla option screens.
        int buttonWidth = Math.min(100, (contentWidth - 5) / 2);
        int firstColumn = width / 2 - buttonWidth - 2;
        int secondColumn = width / 2 + 3;
        addRenderableWidget(Button.builder(Component.translatable("screen.quickmine.visual.button"),
                button -> minecraft.setScreen(new QuickMineVisualConfigScreen(this)))
                .bounds(firstColumn, top + 202, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.quickmine.advanced.button"),
                button -> minecraft.setScreen(new QuickMineAdvancedConfigScreen(this, draft, serverControlled)))
                .bounds(secondColumn, top + 202, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.quickmine.config.save"), button -> saveConfig())
                .bounds(firstColumn, top + 232, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(secondColumn, top + 232, buttonWidth, 20).build());
    }

    /** Tags are only known inside a world (and datapacks can add them), so only block ids are checked. */
    static Component unknownBlockError(List<String> ids) {
        for (String id : ids) {
            if (!id.startsWith(BlockFilter.TAG_PREFIX) && !BuiltInRegistries.BLOCK.containsKey(Identifier.parse(id))) {
                return Component.translatable("screen.quickmine.config.allowed_blocks.unknown", id);
            }
        }
        return null;
    }

    static boolean isServerControlled(Minecraft minecraft) {
        return minecraft.player != null && !minecraft.hasSingleplayerServer();
    }

    private Component modeLabel() {
        return Component.translatable("screen.quickmine.config.mode", Component.translatable(draft.toggleMode
                ? "screen.quickmine.config.mode.toggle" : "screen.quickmine.config.mode.hold"));
    }

    private Component protectionLabel() {
        return Component.translatable("screen.quickmine.config.protect",
                Component.translatable(draft.protectTool ? "options.on" : "options.off"));
    }

    private void saveConfig() {
        int maxBlocks;
        try {
            maxBlocks = Integer.parseInt(maxBlocksField.getValue());
            if (maxBlocks < 1 || maxBlocks > 256) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            errorMessage = Component.translatable("screen.quickmine.config.max_blocks.invalid");
            return;
        }
        List<String> allowedBlocks;
        try {
            allowedBlocks = QuickMineConfig.parseBlockList(allowedBlocksField.getValue());
        } catch (IllegalArgumentException e) {
            errorMessage = Component.translatable("screen.quickmine.config.allowed_blocks.invalid");
            return;
        }
        if (!serverControlled) {
            errorMessage = unknownBlockError(allowedBlocks);
            if (errorMessage != null) {
                return;
            }
        }
        draft.maxBlocks = maxBlocks;
        draft.allowedBlocks = allowedBlocks;
        if (QuickMineConfig.save(draft)) {
            onClose();
        } else {
            errorMessage = Component.translatable("screen.quickmine.config.save_failed");
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, top, 0xFFFFFFFF);
        graphics.centeredText(font, Component.translatable("screen.quickmine.config.max_blocks.description"),
                width / 2, top + 24, 0xFFFFFFFF);
        graphics.centeredText(font, Component.translatable("screen.quickmine.config.allowed_blocks"),
                width / 2, top + 114, 0xFFFFFFFF);
        graphics.textWithWordWrap(font, Component.translatable("screen.quickmine.config.allowed_blocks.description"),
                (width - contentWidth) / 2, top + 150, contentWidth, 0xFFAAAAAA);
        Component notice = errorMessage != null ? errorMessage : serverControlled
                ? Component.translatable("screen.quickmine.config.server_controlled") : null;
        if (notice != null) {
            graphics.textWithWordWrap(font, notice, (width - contentWidth) / 2, top + 176,
                    contentWidth, errorMessage == null ? 0xFFFFDD55 : 0xFFFF5555);
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
