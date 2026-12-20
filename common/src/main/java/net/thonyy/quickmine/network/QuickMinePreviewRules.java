package net.thonyy.quickmine.network;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.thonyy.quickmine.BlockFilter;
import net.thonyy.quickmine.QuickMine;
import net.thonyy.quickmine.config.QuickMineConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * The rules that decide what a QuickMine break covers. The server plans with them and sends them to the client
 * for the preview; they never change the client's saved configuration.
 * The channel id carries a version so mismatched mod versions simply skip the preview instead of failing to decode.
 */
public record QuickMinePreviewRules(int maxBlocks, boolean protectTool, boolean requireCorrectTool,
                                    boolean matchVariants, boolean harvestCrops, boolean allowShapes,
                                    List<String> allowedBlocks, List<String> deniedBlocks)
        implements CustomPacketPayload {
    public static final Type<QuickMinePreviewRules> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(QuickMine.MOD_ID, "preview_rules_v3"));
    /** Per list. */
    public static final int MAX_BLOCK_IDS = 4096;
    public static final StreamCodec<RegistryFriendlyByteBuf, QuickMinePreviewRules> STREAM_CODEC = StreamCodec.of(
            (buf, rules) -> {
                buf.writeVarInt(rules.maxBlocks());
                buf.writeBoolean(rules.protectTool());
                buf.writeBoolean(rules.requireCorrectTool());
                buf.writeBoolean(rules.matchVariants());
                buf.writeBoolean(rules.harvestCrops());
                buf.writeBoolean(rules.allowShapes());
                writeList(buf, rules.allowedBlocks());
                writeList(buf, rules.deniedBlocks());
            },
            buf -> new QuickMinePreviewRules(buf.readVarInt(), buf.readBoolean(), buf.readBoolean(),
                    buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), readList(buf), readList(buf)));

    public QuickMinePreviewRules {
        maxBlocks = Math.clamp(maxBlocks, 1, 256);
        allowedBlocks = List.copyOf(allowedBlocks);
        deniedBlocks = List.copyOf(deniedBlocks);
    }

    public static QuickMinePreviewRules current() {
        return of(QuickMineConfig.snapshot());
    }

    public static QuickMinePreviewRules of(QuickMineConfig.Settings settings) {
        return new QuickMinePreviewRules(settings.maxBlocks, settings.protectTool, settings.requireCorrectTool,
                settings.matchVariants, settings.harvestCrops, settings.allowShapes,
                settings.allowedBlocks, settings.deniedBlocks);
    }

    /** Tags are resolved against the client's synced tags, the same data the server uses. */
    public boolean allows(BlockState state) {
        return BlockFilter.allows(allowedBlocks, deniedBlocks,
                BuiltInRegistries.BLOCK.getKey(state.getBlock()), state::is);
    }

    /** Lists this large disable only the remote preview; the server still applies them. */
    public boolean fitsInPacket() {
        return allowedBlocks.size() <= MAX_BLOCK_IDS && deniedBlocks.size() <= MAX_BLOCK_IDS;
    }

    private static void writeList(RegistryFriendlyByteBuf buf, List<String> ids) {
        buf.writeVarInt(ids.size());
        for (String id : ids) {
            buf.writeUtf(id);
        }
    }

    private static List<String> readList(RegistryFriendlyByteBuf buf) {
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_BLOCK_IDS) {
            throw new IllegalArgumentException("Invalid preview block list size");
        }
        var ids = new ArrayList<String>(count);
        for (int i = 0; i < count; i++) {
            ids.add(buf.readUtf());
        }
        return ids;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
