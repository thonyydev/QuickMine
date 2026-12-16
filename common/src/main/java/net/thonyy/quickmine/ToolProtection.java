package net.thonyy.quickmine;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.block.state.BlockState;

public final class ToolProtection {
    public static boolean wouldBreak(ItemStack stack) {
        return stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() <= damagePerBlock(stack);
    }

    /** 1.20.1 has no tool component: vanilla swords and tridents lose 2 per block, everything else 1. */
    public static int damagePerBlock(ItemStack stack) {
        return stack.getItem() instanceof SwordItem || stack.getItem() instanceof TridentItem ? 2 : 1;
    }

    /**
     * Blocks that need a tool tier (ores) need one that drops them; other blocks need a tool that mines
     * them faster than a bare hand (an axe for logs), so a fist never starts a vein.
     */
    public static boolean isCorrectTool(ItemStack held, BlockState state) {
        return state.requiresCorrectToolForDrops()
                ? held.isCorrectToolForDrops(state)
                : held.getDestroySpeed(state) > 1.0F;
    }

    private ToolProtection() {
    }
}
