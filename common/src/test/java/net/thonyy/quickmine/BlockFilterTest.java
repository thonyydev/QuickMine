package net.thonyy.quickmine;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BlockFilterTest {
    private static final Identifier IRON = Identifier.parse("minecraft:iron_ore");
    private static final Identifier DEEPSLATE_IRON = Identifier.parse("minecraft:deepslate_iron_ore");

    @Test void emptyListAllowsEveryBlock() {
        assertTrue(BlockFilter.allows(List.of(), List.of(), IRON, tag -> false));
    }

    @Test void idsMatchExactlyIncludingNamespace() {
        var entries = List.of("minecraft:iron_ore");
        assertTrue(BlockFilter.allows(entries, List.of(), IRON, tag -> false));
        assertFalse(BlockFilter.allows(entries, List.of(), DEEPSLATE_IRON, tag -> false));
        assertFalse(BlockFilter.allows(entries, List.of(), Identifier.parse("other:iron_ore"), tag -> false));
    }

    @Test void tagsAreResolvedByTheCaller() {
        var entries = List.of("#c:ores");
        assertTrue(BlockFilter.allows(entries, List.of(), IRON, tag -> tag.location().toString().equals("c:ores")));
        assertFalse(BlockFilter.allows(entries, List.of(), IRON, tag -> false));
    }

    @Test void blockedListWinsOverTheAllowedList() {
        var denied = List.of("minecraft:deepslate_iron_ore", "#c:ores/gold");
        assertTrue(BlockFilter.allows(List.of(), denied, IRON, tag -> false));
        assertFalse(BlockFilter.allows(List.of(), denied, DEEPSLATE_IRON, tag -> false));
        assertFalse(BlockFilter.allows(List.of("#c:ores"), denied, DEEPSLATE_IRON, tag -> true));
        assertFalse(BlockFilter.allows(List.of(), denied, IRON, tag -> tag.location().toString().equals("c:ores/gold")));
    }

    @Test void emptyListMatchesNothing() {
        assertFalse(BlockFilter.matches(List.of(), IRON, tag -> true));
    }
}
