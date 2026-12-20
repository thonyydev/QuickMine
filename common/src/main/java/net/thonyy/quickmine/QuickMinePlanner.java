package net.thonyy.quickmine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.thonyy.quickmine.network.QuickMinePreviewRules;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/** Decides what one QuickMine break covers. The server and the client preview share it, so both agree. */
public final class QuickMinePlanner {

    public enum Kind { VEIN, CROPS, SHAPE }

    /**
     * @param blocks     in breaking order, starting with the target
     * @param stillValid re-checked right before each break, since earlier breaks can change blocks
     */
    public record Plan(Kind kind, List<BlockPos> blocks, Predicate<BlockState> stillValid) {
    }

    /**
     * @param canProcess the caller's per-block eligibility (protection checks, preview tool budget)
     * @param canContinue the caller's stop rule (preview tool budget)
     * @return null when QuickMine should leave this break to vanilla
     */
    public static Plan plan(Level level, Player player, BlockPos target, BlockState targetState,
                            QuickMinePreviewRules rules, MiningShape shape,
                            Predicate<BlockPos> canProcess, BooleanSupplier canContinue) {
        if (!rules.allows(targetState)) {
            return null;
        }
        MiningShape effective = rules.allowShapes() ? shape : MiningShape.VEIN;

        // Crops: a grown crop harvests the grown crops around it; young ones are left to grow.
        if (effective == MiningShape.VEIN && rules.harvestCrops() && CropHarvest.isCrop(targetState)) {
            if (!CropHarvest.isMature(targetState)) {
                return null;
            }
            Block crop = targetState.getBlock();
            Predicate<BlockState> grown = state -> state.getBlock() == crop && CropHarvest.isMature(state)
                    && rules.allows(state);
            return plan(Kind.CROPS, QuickMineScanner.findConnectedBlocks(level, target, grown, rules.maxBlocks(),
                    canProcess, canContinue), grown);
        }

        if (rules.requireCorrectTool() && !player.getAbilities().instabuild
                && !ToolProtection.isCorrectTool(player.getMainHandItem(), targetState)) {
            return null;
        }

        if (effective == MiningShape.VEIN) {
            // Variants must pass the lists too, or allowing iron_ore would also break deepslate_iron_ore.
            Predicate<BlockState> matcher = VeinMatcher.forTarget(targetState, rules.matchVariants())
                    .and(rules::allows);
            return plan(Kind.VEIN, QuickMineScanner.findConnectedBlocks(level, target, matcher, rules.maxBlocks(),
                    canProcess, canContinue), matcher);
        }

        Predicate<BlockState> shapeBlock = state -> isShapeBlock(state, rules);
        if (!shapeBlock.test(targetState)) {
            return null;
        }
        Direction look = Direction.getApproximateNearest(player.getLookAngle());
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos pos : effective.positions(target, look, player.getDirection(), rules.maxBlocks())) {
            if (!canContinue.getAsBoolean()) {
                break;
            }
            if (level.isLoaded(pos) && shapeBlock.test(level.getBlockState(pos)) && canProcess.test(pos)) {
                blocks.add(pos);
            }
        }
        // The target leads the list; if it cannot be mined, neither is the rest of the shape.
        return blocks.isEmpty() || !blocks.getFirst().equals(target) ? null : new Plan(Kind.SHAPE, blocks, shapeBlock);
    }

    /** Shapes dig through anything allowed, but never containers (their contents would spill) or liquids. */
    static boolean isShapeBlock(BlockState state, QuickMinePreviewRules rules) {
        return !state.isAir() && !(state.getBlock() instanceof LiquidBlock) && !state.hasBlockEntity()
                && rules.allows(state);
    }

    private static Plan plan(Kind kind, List<BlockPos> blocks, Predicate<BlockState> stillValid) {
        return blocks.isEmpty() ? null : new Plan(kind, blocks, stillValid);
    }

    private QuickMinePlanner() {
    }
}
