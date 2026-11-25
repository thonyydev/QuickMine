package net.thonyy.quickmine.client;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Tool;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PreviewToolBudgetTest {
    @BeforeAll static void initializeMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private ItemStack pickaxeWithUses(int remaining) {
        var tool = new ItemStack(Items.IRON_PICKAXE);
        tool.setDamageValue(tool.getMaxDamage() - remaining);
        return tool;
    }

    @Test void protectedPreviewStopsBeforeLastUseAndNeverChangesActualTool() {
        var tool = pickaxeWithUses(3);
        int originalDamage = tool.getDamageValue();
        var budget = new PreviewToolBudget(tool, false, true);
        assertTrue(budget.canContinue());
        budget.acceptBlock(1.5F);
        assertTrue(budget.canContinue());
        budget.acceptBlock(1.5F);
        assertFalse(budget.canContinue());
        assertEquals(originalDamage, tool.getDamageValue());
    }

    @Test void unprotectedPreviewIncludesLastUseButStopsAfterBreak() {
        var budget = new PreviewToolBudget(pickaxeWithUses(1), false, false);
        assertTrue(budget.canContinue());
        budget.acceptBlock(1.5F);
        assertFalse(budget.canContinue());
    }

    @Test void creativeEmptyHandAndUnbreakableToolsDoNotRunOut() {
        var unbreakable = pickaxeWithUses(1);
        unbreakable.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        for (var budget : List.of(new PreviewToolBudget(pickaxeWithUses(1), true, true),
                new PreviewToolBudget(ItemStack.EMPTY, false, true),
                new PreviewToolBudget(unbreakable, false, true))) {
            for (int i = 0; i < 256; i++) {
                assertTrue(budget.canContinue());
                budget.acceptBlock(1.5F);
            }
            assertTrue(budget.canContinue());
        }
    }

    @Test void zeroHardnessDoesNotUseDurabilityButProtectionStillApplies() {
        var budget = new PreviewToolBudget(pickaxeWithUses(2), false, true);
        for (int i = 0; i < 256; i++) {
            budget.acceptBlock(0);
        }
        assertTrue(budget.canContinue());
        assertFalse(new PreviewToolBudget(pickaxeWithUses(1), false, true).canContinue());
    }

    @Test void customToolCostIsRespected() {
        var tool = pickaxeWithUses(7);
        tool.set(DataComponents.TOOL, new Tool(List.of(), 1.0F, 3, true));
        var budget = new PreviewToolBudget(tool, false, true);
        budget.acceptBlock(1.5F);
        assertTrue(budget.canContinue());
        budget.acceptBlock(1.5F);
        assertFalse(budget.canContinue());
        assertEquals(tool.getMaxDamage() - 7, tool.getDamageValue());
    }

    @Test void toolsWithZeroCostKeepTheirDurability() {
        var tool = pickaxeWithUses(1);
        tool.set(DataComponents.TOOL, new Tool(List.of(), 1.0F, 0, true));
        var budget = new PreviewToolBudget(tool, false, true);
        for (int i = 0; i < 256; i++) {
            budget.acceptBlock(1.5F);
        }
        assertTrue(budget.canContinue());
    }
}
