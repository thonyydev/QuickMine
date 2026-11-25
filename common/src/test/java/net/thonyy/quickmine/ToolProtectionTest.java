package net.thonyy.quickmine;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.List;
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
        pickaxe.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        assertFalse(ToolProtection.wouldBreak(pickaxe));
    }

    @Test void respectsCustomDamagePerBlock() {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        pickaxe.set(DataComponents.TOOL, new Tool(List.of(), 1.0F, 3, true));
        pickaxe.setDamageValue(pickaxe.getMaxDamage() - 3);
        assertTrue(ToolProtection.wouldBreak(pickaxe));
        pickaxe.setDamageValue(pickaxe.getMaxDamage() - 4);
        assertFalse(ToolProtection.wouldBreak(pickaxe));
        pickaxe.set(DataComponents.TOOL, new Tool(List.of(), 1.0F, 0, true));
        pickaxe.setDamageValue(pickaxe.getMaxDamage() - 1);
        assertFalse(ToolProtection.wouldBreak(pickaxe));
    }

    @Test void bareHandIsNeverTheCorrectToolForAVein() {
        assertFalse(ToolProtection.isCorrectTool(ItemStack.EMPTY, Blocks.IRON_ORE.defaultBlockState()));
        assertFalse(ToolProtection.isCorrectTool(ItemStack.EMPTY, Blocks.OAK_LOG.defaultBlockState()));
    }
}
