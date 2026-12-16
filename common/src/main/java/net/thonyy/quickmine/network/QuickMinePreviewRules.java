package net.thonyy.quickmine.network;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.thonyy.quickmine.BlockFilter;
import net.thonyy.quickmine.QuickMine;
import net.thonyy.quickmine.config.QuickMineConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Read-only server settings; never changes the client's saved configuration.
 * The channel id carries a version so mismatched mod versions simply skip the preview instead of failing to decode.
 */
public record QuickMinePreviewRules(int maxBlocks, boolean protectTool, boolean requireCorrectTool,
                                    boolean matchVariants, List<String> allowedBlocks) {
    public static final ResourceLocation ID = new ResourceLocation(QuickMine.MOD_ID, "preview_rules_v2");
    public static final int MAX_BLOCK_IDS = 4096;

    public QuickMinePreviewRules {
        maxBlocks = Mth.clamp(maxBlocks, 1, 256);
        allowedBlocks = List.copyOf(allowedBlocks);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(maxBlocks);
        buf.writeBoolean(protectTool);
        buf.writeBoolean(requireCorrectTool);
        buf.writeBoolean(matchVariants);
        buf.writeVarInt(allowedBlocks.size());
        for (String id : allowedBlocks) {
            buf.writeUtf(id);
        }
    }

    public static QuickMinePreviewRules read(FriendlyByteBuf buf) {
        int max = buf.readVarInt();
        boolean protect = buf.readBoolean();
        boolean correctTool = buf.readBoolean();
        boolean variants = buf.readBoolean();
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_BLOCK_IDS) {
            throw new IllegalArgumentException("Invalid preview block list size");
        }
        var ids = new ArrayList<String>(count);
        for (int i = 0; i < count; i++) {
            ids.add(buf.readUtf());
        }
        return new QuickMinePreviewRules(max, protect, correctTool, variants, ids);
    }

    public static QuickMinePreviewRules current() {
        return new QuickMinePreviewRules(QuickMineConfig.getMaxBlocks(), QuickMineConfig.isProtectTool(),
                QuickMineConfig.isRequireCorrectTool(), QuickMineConfig.isMatchVariants(),
                QuickMineConfig.getAllowedBlocks());
    }

    /** Tags are resolved against the client's synced tags, the same data the server uses. */
    public boolean allows(BlockState state) {
        return BlockFilter.allows(allowedBlocks, BuiltInRegistries.BLOCK.getKey(state.getBlock()), state::is);
    }
}
