package net.thonyy.quickmine.client;

import net.minecraft.world.item.ItemStack;
import net.thonyy.quickmine.ToolProtection;

/** Conservative projection on a copy: never damages the player's actual tool or consumes RNG. */
public final class PreviewToolBudget {
    private final ItemStack tool;
    private final boolean creative;
    private final boolean protect;
    private boolean broken;

    public PreviewToolBudget(ItemStack held, boolean creative, boolean protect) {
        this.tool = held.copy();
        this.creative = creative;
        this.protect = protect;
    }

    public boolean canContinue() {
        return creative || (!broken && (!protect || !ToolProtection.wouldBreak(tool)));
    }

    public void acceptBlock(float destroySpeed) {
        if (creative || !tool.isDamageableItem() || destroySpeed == 0) {
            return;
        }
        long nextDamage = (long) tool.getDamageValue() + ToolProtection.damagePerBlock(tool);
        broken = nextDamage >= tool.getMaxDamage();
        tool.setDamageValue((int) Math.min(nextDamage, tool.getMaxDamage()));
    }
}
