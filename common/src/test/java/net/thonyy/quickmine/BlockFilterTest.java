package net.thonyy.quickmine;

import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BlockFilterTest {
    // 1.20.1 refuses to create registry keys (used for tags) before bootstrap.
    @BeforeAll static void initializeMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final ResourceLocation IRON = new ResourceLocation("minecraft:iron_ore");
    private static final ResourceLocation DEEPSLATE_IRON = new ResourceLocation("minecraft:deepslate_iron_ore");

    @Test void emptyListAllowsEveryBlock() {
        assertTrue(BlockFilter.allows(List.of(), IRON, tag -> false));
    }

    @Test void idsMatchExactlyIncludingNamespace() {
        var entries = List.of("minecraft:iron_ore");
        assertTrue(BlockFilter.allows(entries, IRON, tag -> false));
        assertFalse(BlockFilter.allows(entries, DEEPSLATE_IRON, tag -> false));
        assertFalse(BlockFilter.allows(entries, new ResourceLocation("other:iron_ore"), tag -> false));
    }

    @Test void tagsAreResolvedByTheCaller() {
        var entries = List.of("#c:ores");
        assertTrue(BlockFilter.allows(entries, IRON, tag -> tag.location().toString().equals("c:ores")));
        assertFalse(BlockFilter.allows(entries, IRON, tag -> false));
    }
}
