package net.thonyy.quickmine;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.function.Predicate;

/** Decides which blocks belong to the same vein as the block the player started mining. */
public final class VeinMatcher {

    /**
     * Same block always matches. With variants enabled, blocks that share a per-material group tag
     * also match: iron_ore + deepslate_iron_ore ({@code minecraft:iron_ores}, {@code forge:ores/iron}, {@code c:iron_ores}),
     * oak_log + oak_wood ({@code minecraft:oak_logs}).
     */
    public static Predicate<BlockState> forTarget(BlockState target, boolean matchVariants) {
        Block block = target.getBlock();
        if (!matchVariants) {
            return state -> state.getBlock() == block;
        }
        List<TagKey<Block>> groups = target.getTags().filter(tag -> isVariantTag(tag.location())).toList();
        if (groups.isEmpty()) {
            return state -> state.getBlock() == block;
        }
        return state -> {
            if (state.getBlock() == block) {
                return true;
            }
            for (TagKey<Block> group : groups) {
                if (state.is(group)) {
                    return true;
                }
            }
            return false;
        };
    }

    /** Only per-material groups. Broad tags like {@code c:ores} or {@code minecraft:logs} would merge different veins. */
    static boolean isVariantTag(ResourceLocation tag) {
        String path = tag.getPath();
        return switch (tag.getNamespace()) {
            // 1.20.1 conventions: Forge uses forge:ores/iron, Fabric uses c:iron_ores.
            case "forge" -> path.startsWith("ores/") && path.length() > "ores/".length();
            case "c" -> path.endsWith("_ores");
            // overworld_natural_logs spans every tree species, so it is not a variant group.
            case "minecraft" -> (path.endsWith("_ores") || path.endsWith("_logs") || path.endsWith("_stems"))
                    && !path.equals("overworld_natural_logs");
            default -> false;
        };
    }

    private VeinMatcher() {
    }
}
