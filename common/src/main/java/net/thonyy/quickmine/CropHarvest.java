package net.thonyy.quickmine;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.List;

/** Crop and tree helpers for harvesting and replanting. */
public final class CropHarvest {

    /** Wheat, carrots, potatoes, beetroots and modded crops built on CropBlock, plus nether wart and cocoa. */
    public static boolean isCrop(BlockState state) {
        return state.getBlock() instanceof CropBlock || state.getBlock() instanceof NetherWartBlock
                || state.getBlock() instanceof CocoaBlock;
    }

    public static boolean isMature(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }
        IntegerProperty age = ageProperty(state);
        return age != null && state.getValue(age).equals(max(age));
    }

    /** The same crop at its first growth stage, keeping other properties such as the cocoa's facing. */
    public static BlockState replantState(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.getStateForAge(0);
        }
        IntegerProperty age = ageProperty(state);
        return age == null ? state : state.setValue(age, min(age));
    }

    /**
     * Sapling ids that likely belong to a log: oak_log -> oak_sapling, mangrove_log -> mangrove_propagule,
     * crimson_stem -> crimson_fungus. Works for most modded trees that follow vanilla naming.
     */
    public static List<Identifier> saplingCandidates(Identifier log) {
        String path = log.getPath();
        if (path.startsWith("stripped_")) {
            path = path.substring("stripped_".length());
        }
        String base = null;
        for (String suffix : new String[]{"_log", "_wood", "_stem", "_hyphae"}) {
            if (path.endsWith(suffix) && path.length() > suffix.length()) {
                base = path.substring(0, path.length() - suffix.length());
                break;
            }
        }
        List<Identifier> candidates = new ArrayList<>();
        if (base != null) {
            for (String suffix : new String[]{"_sapling", "_propagule", "_fungus"}) {
                candidates.add(Identifier.fromNamespaceAndPath(log.getNamespace(), base + suffix));
            }
        }
        return candidates;
    }

    private static IntegerProperty ageProperty(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty integer && property.getName().equals("age")) {
                return integer;
            }
        }
        return null;
    }

    private static Integer max(IntegerProperty property) {
        return property.getPossibleValues().getLast();
    }

    private static Integer min(IntegerProperty property) {
        return property.getPossibleValues().getFirst();
    }

    private CropHarvest() {
    }
}
