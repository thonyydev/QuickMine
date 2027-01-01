package net.thonyy.quickmine;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.thonyy.quickmine.network.QuickMineNetworking.ReplantedSaplingsPayload;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SaplingProtectionTest {
    private static final BlockPos SAPLING = new BlockPos(10, 64, 10);
    private final UUID player = UUID.randomUUID();

    @AfterEach void clear() {
        SaplingProtection.clear();
    }

    @Test void coversTheSaplingAndItsGroundOnly() {
        SaplingProtection.protect(player, List.of(SAPLING));
        assertTrue(SaplingProtection.isProtected(player, SAPLING));
        assertTrue(SaplingProtection.isProtected(player, SAPLING.below()));
        assertFalse(SaplingProtection.isProtected(player, SAPLING.above()));
        assertFalse(SaplingProtection.isProtected(player, SAPLING.north()));
        assertFalse(SaplingProtection.isProtected(player, SAPLING.below(2)));
    }

    @Test void onlyAffectsThePlayerWhoFelledTheTree() {
        SaplingProtection.protect(player, List.of(SAPLING));
        assertFalse(SaplingProtection.isProtected(UUID.randomUUID(), SAPLING));
    }

    @Test void holdingThroughTwoTreesKeepsBothUntilRelease() {
        BlockPos second = SAPLING.east(5);
        SaplingProtection.protect(player, List.of(SAPLING, SAPLING.east()));
        SaplingProtection.protect(player, List.of(second));
        assertTrue(SaplingProtection.isProtected(player, SAPLING.east()));
        assertTrue(SaplingProtection.isProtected(player, second));
        SaplingProtection.release(player);
        assertFalse(SaplingProtection.isProtected(player, SAPLING));
        assertFalse(SaplingProtection.isProtected(player, second));
    }

    @Test void allFourSaplingsOfALargeTreeSurviveNetworkRoundTrip() {
        var expected = new ReplantedSaplingsPayload(
                List.of(SAPLING, SAPLING.east(), SAPLING.south(), SAPLING.south().east()));
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            ReplantedSaplingsPayload.STREAM_CODEC.encode(buffer, expected);
            assertEquals(expected, ReplantedSaplingsPayload.STREAM_CODEC.decode(buffer));
            assertFalse(buffer.isReadable());
        } finally {
            buffer.release();
        }
    }
}
