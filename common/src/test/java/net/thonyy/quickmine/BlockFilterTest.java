package net.thonyy.quickmine;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BlockFilterTest {
    private static final ResourceLocation IRON = ResourceLocation.parse("minecraft:iron_ore");
    private static final ResourceLocation DEEPSLATE_IRON = ResourceLocation.parse("minecraft:deepslate_iron_ore");

    @Test void emptyListAllowsEveryBlock() {
        assertTrue(BlockFilter.allows(List.of(), IRON, tag -> false));
    }

    @Test void idsMatchExactlyIncludingNamespace() {
        var entries = List.of("minecraft:iron_ore");
        assertTrue(BlockFilter.allows(entries, IRON, tag -> false));
        assertFalse(BlockFilter.allows(entries, DEEPSLATE_IRON, tag -> false));
        assertFalse(BlockFilter.allows(entries, ResourceLocation.parse("other:iron_ore"), tag -> false));
    }

    @Test void tagsAreResolvedByTheCaller() {
        var entries = List.of("#c:ores");
        assertTrue(BlockFilter.allows(entries, IRON, tag -> tag.location().toString().equals("c:ores")));
        assertFalse(BlockFilter.allows(entries, IRON, tag -> false));
    }
}
