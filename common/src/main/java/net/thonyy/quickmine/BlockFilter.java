package net.thonyy.quickmine;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.function.Predicate;

/** Allowed/blocked list matching shared by the server and the client preview. */
public final class BlockFilter {
    public static final String TAG_PREFIX = "#";

    /** Whether QuickMine may mine the block: in the allowed list (empty allows all) and not in the blocked list. */
    public static boolean allows(List<String> allowed, List<String> denied, Identifier block,
                                 Predicate<TagKey<Block>> hasTag) {
        return (allowed.isEmpty() || matches(allowed, block, hasTag)) && !matches(denied, block, hasTag);
    }

    /**
     * @param entries normalized ids ({@code minecraft:iron_ore}) or tags ({@code #c:ores}); empty matches nothing
     * @param hasTag  whether the block is in a tag; tags are resolved by the caller's registry
     */
    public static boolean matches(List<String> entries, Identifier block, Predicate<TagKey<Block>> hasTag) {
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
