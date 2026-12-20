package net.thonyy.quickmine;

import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.thonyy.quickmine.network.QuickMinePreviewRules;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CropHarvestTest {
    @BeforeAll static void initializeMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void onlyFullyGrownCropsAreHarvested() {
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        assertTrue(CropHarvest.isCrop(wheat.defaultBlockState()));
        assertFalse(CropHarvest.isMature(wheat.getStateForAge(3)));
        assertTrue(CropHarvest.isMature(wheat.getStateForAge(wheat.getMaxAge())));
        // Beetroots grow in four stages instead of eight.
        CropBlock beetroots = (CropBlock) Blocks.BEETROOTS;
        assertTrue(CropHarvest.isMature(beetroots.getStateForAge(beetroots.getMaxAge())));
    }

    @Test void replantingStartsOverAndKeepsTheCocoaFacing() {
        CropBlock carrots = (CropBlock) Blocks.CARROTS;
        assertEquals(carrots.getStateForAge(0), CropHarvest.replantState(carrots.getStateForAge(carrots.getMaxAge())));

        BlockState grownWart = Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE, NetherWartBlock.MAX_AGE);
        assertTrue(CropHarvest.isMature(grownWart));
        assertEquals(0, CropHarvest.replantState(grownWart).getValue(NetherWartBlock.AGE));

        BlockState grownCocoa = Blocks.COCOA.defaultBlockState()
                .setValue(CocoaBlock.AGE, CocoaBlock.MAX_AGE).setValue(CocoaBlock.FACING, Direction.EAST);
        BlockState young = CropHarvest.replantState(grownCocoa);
        assertEquals(0, young.getValue(CocoaBlock.AGE));
        assertEquals(Direction.EAST, young.getValue(CocoaBlock.FACING));
    }

    @Test void otherBlocksAreNotCrops() {
        assertFalse(CropHarvest.isCrop(Blocks.STONE.defaultBlockState()));
        assertFalse(CropHarvest.isCrop(Blocks.PUMPKIN_STEM.defaultBlockState()));
        assertFalse(CropHarvest.isMature(Blocks.STONE.defaultBlockState()));
    }

    @Test void saplingsAreGuessedFromTheLogName() {
        assertEquals(List.of(Identifier.parse("minecraft:oak_sapling"), Identifier.parse("minecraft:oak_propagule"),
                Identifier.parse("minecraft:oak_fungus")), CropHarvest.saplingCandidates(Identifier.parse("minecraft:oak_log")));
        assertTrue(CropHarvest.saplingCandidates(Identifier.parse("minecraft:mangrove_log"))
                .contains(Identifier.parse("minecraft:mangrove_propagule")));
        assertTrue(CropHarvest.saplingCandidates(Identifier.parse("minecraft:stripped_crimson_stem"))
                .contains(Identifier.parse("minecraft:crimson_fungus")));
        assertTrue(CropHarvest.saplingCandidates(Identifier.parse("example:redwood_wood"))
                .contains(Identifier.parse("example:redwood_sapling")));
        assertTrue(CropHarvest.saplingCandidates(Identifier.parse("minecraft:bamboo_block")).isEmpty());
    }

    @Test void shapesSkipContainersLiquidsAndBlockedBlocks() {
        var rules = new QuickMinePreviewRules(64, true, false, true, true, true,
                List.of(), List.of("minecraft:obsidian"));
        assertTrue(QuickMinePlanner.isShapeBlock(Blocks.STONE.defaultBlockState(), rules));
        assertFalse(QuickMinePlanner.isShapeBlock(Blocks.CHEST.defaultBlockState(), rules));
        assertFalse(QuickMinePlanner.isShapeBlock(Blocks.WATER.defaultBlockState(), rules));
        assertFalse(QuickMinePlanner.isShapeBlock(Blocks.AIR.defaultBlockState(), rules));
        assertFalse(QuickMinePlanner.isShapeBlock(Blocks.OBSIDIAN.defaultBlockState(), rules));
    }
}
