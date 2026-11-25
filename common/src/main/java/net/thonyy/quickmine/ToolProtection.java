package net.thonyy.quickmine;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.state.BlockState;

public final class ToolProtection {
    public static boolean wouldBreak(ItemStack stack) {
        if (!stack.isDamageableItem()) {
            return false;
        }
        Tool tool = stack.get(DataComponents.TOOL);
        // Unknown modded tools get a conservative one-point reserve.
        int damage = tool == null ? 1 : Math.max(0, tool.damagePerBlock());
        return damage > 0 && stack.getMaxDamage() - stack.getDamageValue() <= damage;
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
