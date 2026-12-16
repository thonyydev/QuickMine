package net.thonyy.quickmine;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VeinMatcherTest {
    @Test void perMaterialGroupsLinkVariants() {
        for (String tag : List.of("minecraft:iron_ores", "minecraft:copper_ores", "minecraft:oak_logs",
                "minecraft:crimson_stems", "forge:ores/iron", "forge:ores/ruby", "c:iron_ores")) {
            assertTrue(VeinMatcher.isVariantTag(new ResourceLocation(tag)), tag);
        }
    }

    @Test void broadGroupsWouldMergeDifferentVeinsAndAreIgnored() {
        for (String tag : List.of("minecraft:logs", "minecraft:logs_that_burn", "minecraft:overworld_natural_logs",
                "c:ores", "forge:ores", "forge:ores/", "forge:ores_in_ground/stone", "minecraft:mineable/pickaxe", "example:iron_ores")) {
            assertFalse(VeinMatcher.isVariantTag(new ResourceLocation(tag)), tag);
        }
    }
}
