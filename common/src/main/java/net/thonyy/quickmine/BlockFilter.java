package net.thonyy.quickmine;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.function.Predicate;

/** Whitelist matching shared by the server and the client preview. */
public final class BlockFilter {
    public static final String TAG_PREFIX = "#";

    /**
     * @param entries normalized ids ({@code minecraft:iron_ore}) or tags ({@code #c:ores}); empty allows all
     * @param hasTag  whether the block is in a tag; tags are resolved by the caller's registry
     */
    public static boolean allows(List<String> entries, Identifier block, Predicate<TagKey<Block>> hasTag) {
        if (entries.isEmpty()) {
            return true;
        }
        String id = block.toString();
        for (String entry : entries) {
            if (entry.startsWith(TAG_PREFIX)) {
                Identifier tag = Identifier.tryParse(entry.substring(1));
                if (tag != null && hasTag.test(TagKey.create(Registries.BLOCK, tag))) {
                    return true;
                }
            } else if (entry.equals(id)) {
                return true;
            }
        }
        return false;
    }

    private BlockFilter() {
    }
}
