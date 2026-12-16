package net.thonyy.quickmine.network;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QuickMinePreviewRulesTest {
    @Test void serverLimitsAndWhitelistSurviveNetworkRoundTrip() {
        var expected = new QuickMinePreviewRules(73, true, true, false, List.of("minecraft:stone", "minecraft:oak_log"));
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            expected.write(buffer);
            var actual = QuickMinePreviewRules.read(buffer);
            assertEquals(expected, actual);
            assertFalse(buffer.isReadable());
        } finally {
            buffer.release();
        }
    }

    @Test void snapshotIsImmutable() {
        var source = new ArrayList<String>();
        var rules = new QuickMinePreviewRules(256, false, false, true, source);
        source.add("minecraft:stone");
        assertTrue(rules.allowedBlocks().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> rules.allowedBlocks().add("minecraft:stone"));
    }

    @Test void malformedListSizeIsRejectedBeforeAllocating() {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeVarInt(64);
            buffer.writeBoolean(true);
            buffer.writeBoolean(false);
            buffer.writeBoolean(true);
            buffer.writeVarInt(QuickMinePreviewRules.MAX_BLOCK_IDS + 1);
            assertThrows(IllegalArgumentException.class, () -> QuickMinePreviewRules.read(buffer));
        } finally {
            buffer.release();
        }
    }
}
