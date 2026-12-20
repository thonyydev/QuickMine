package net.thonyy.quickmine.network;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QuickMinePreviewRulesTest {
    @Test void serverLimitsAndWhitelistSurviveNetworkRoundTrip() {
        var expected = new QuickMinePreviewRules(73, true, true, false, false, true,
                List.of("minecraft:stone", "minecraft:oak_log"), List.of("#minecraft:beds"));
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            QuickMinePreviewRules.STREAM_CODEC.encode(buffer, expected);
            var actual = QuickMinePreviewRules.STREAM_CODEC.decode(buffer);
            assertEquals(expected, actual);
            assertFalse(buffer.isReadable());
        } finally {
            buffer.release();
        }
    }

    @Test void snapshotIsImmutable() {
        var source = new ArrayList<String>();
        var rules = new QuickMinePreviewRules(256, false, false, true, true, true, source, source);
        source.add("minecraft:stone");
        assertTrue(rules.allowedBlocks().isEmpty());
        assertTrue(rules.deniedBlocks().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> rules.allowedBlocks().add("minecraft:stone"));
        assertThrows(UnsupportedOperationException.class, () -> rules.deniedBlocks().add("minecraft:stone"));
    }

    @Test void malformedListSizeIsRejectedBeforeAllocating() {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            buffer.writeVarInt(64);
            buffer.writeBoolean(true);
            buffer.writeBoolean(false);
            buffer.writeBoolean(true);
            buffer.writeBoolean(true);
            buffer.writeBoolean(true);
            buffer.writeVarInt(QuickMinePreviewRules.MAX_BLOCK_IDS + 1);
            assertThrows(IllegalArgumentException.class, () -> QuickMinePreviewRules.STREAM_CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
    }
}
