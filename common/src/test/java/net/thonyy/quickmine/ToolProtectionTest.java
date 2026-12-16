package net.thonyy.quickmine;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ToolProtectionTest {
    @BeforeAll static void initializeMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void ironPickaxeStopsBeforeItsLastUse() {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        pickaxe.setDamageValue(pickaxe.getMaxDamage() - 2);
        assertFalse(ToolProtection.wouldBreak(pickaxe));
        pickaxe.setDamageValue(pickaxe.getMaxDamage() - 1);
        assertTrue(ToolProtection.wouldBreak(pickaxe));
    }

    @Test void emptyHandAndNonToolsAreNotBlocked() {
        assertFalse(ToolProtection.wouldBreak(ItemStack.EMPTY));
        assertFalse(ToolProtection.wouldBreak(new ItemStack(Items.DIRT)));
    }

    @Test void unbreakableToolsAreNotBlocked() {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        pickaxe.setDamageValue(pickaxe.getMaxDamage() - 1);
        pickaxe.getOrCreateTag().putBoolean("Unbreakable", true);
        assertFalse(ToolProtection.wouldBreak(pickaxe));
    }

    @Test void swordsKeepTwoUsesBecauseTheyLoseTwoPerBlock() {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(sword.getMaxDamage() - 2);
        assertTrue(ToolProtection.wouldBreak(sword));
        sword.setDamageValue(sword.getMaxDamage() - 3);
        assertFalse(ToolProtection.wouldBreak(sword));
    }

    @Test void bareHandIsNeverTheCorrectToolForAVein() {
        assertFalse(ToolProtection.isCorrectTool(ItemStack.EMPTY, Blocks.IRON_ORE.defaultBlockState()));
        assertFalse(ToolProtection.isCorrectTool(ItemStack.EMPTY, Blocks.OAK_LOG.defaultBlockState()));
    }
}
