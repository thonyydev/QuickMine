package net.thonyy.quickmine;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.thonyy.quickmine.network.QuickMinePreviewRules;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.thonyy.quickmine.config.QuickMineConfig;
import net.thonyy.quickmine.network.QuickMineNetworking;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public final class QuickMineHandler {

    /** Leaves have their own budget so a big canopy never eats into maxBlocks. */
    private static final int MAX_LEAVES = 512;

    private static final Set<UUID> PROCESSING_PLAYERS = ConcurrentHashMap.newKeySet();

    public static void register() {
        BlockEvent.BREAK.register(
                (level, pos, state, player, xp) -> {

                    if (!(level instanceof ServerLevel serverLevel)) {
                        return EventResult.pass();
                    }

                    // Also during QuickMine's own breaks: a dirt vein must not take the ground under the sapling.
                    if (SaplingProtection.isProtected(player.getUUID(), pos)) {
                        return EventResult.interruptFalse();
                    }

                    if (!QuickMineState.isActive(player.getUUID())) {
                        return EventResult.pass();
                    }

                    /*
                     * Quebras causadas pelo próprio QuickMine
                     * devem seguir normalmente.
                     */
                    if (PROCESSING_PLAYERS.contains(player.getUUID())) {
                        return EventResult.pass();
                    }

                    /*
                     * Cancela a quebra original porque
                     * o próprio QuickMine já quebra o bloco inicial.
                     */
                    return mine(serverLevel, pos, state, player)
                            ? EventResult.interruptFalse()
                            : EventResult.pass();
                });
    }

    /** @return false when QuickMine does not cover this break, so vanilla handles it. */
    private static boolean mine(ServerLevel level, BlockPos startPos, BlockState targetState, ServerPlayer player) {
        QuickMineConfig.Settings config = QuickMineConfig.snapshot();
        GameType mode = player.gameMode.getGameModeForPlayer();
        boolean creative = player.getAbilities().instabuild;

        // Same planner as the client preview, so what the outline shows is what gets mined.
        QuickMinePlanner.Plan plan = QuickMinePlanner.plan(level, player, startPos, targetState,
                QuickMinePreviewRules.of(config), QuickMineState.getShape(player.getUUID()),
                pos -> QuickMineScanner.canAttemptBreak(player, level, pos, mode), () -> true);
        if (plan == null) {
            return false;
        }

        List<BlockPos> broken = new ArrayList<>(plan.blocks().size());

        PROCESSING_PLAYERS.add(player.getUUID());

        try {
            DropCollector drops = new DropCollector(level, plan.blocks());
            boolean finished = breakBlocks(level, player, plan.blocks(), plan.stillValid(),
                    config.protectTool && !creative, broken);

            if (plan.kind() == QuickMinePlanner.Kind.CROPS) {
                replantCrops(level, targetState, broken, drops);
            } else if (plan.kind() == QuickMinePlanner.Kind.VEIN && targetState.is(BlockTags.LOGS)
                    && !broken.isEmpty()) {
                DropCollector leafDrops = finished && config.fellTrees
                        ? fellLeaves(level, player, mode, broken, config, creative) : null;
                if (config.replantSaplings) {
                    QuickMineNetworking.protectSaplings(player,
                            replantSaplings(level, player, targetState, broken, leafDrops, drops));
                }
                if (leafDrops != null) {
                    leafDrops.collect(player, startPos, config);
                }
            }
            drops.collect(player, startPos, config);
        } finally {
            // Always release the recursion guard, even if sending feedback fails.
            PROCESSING_PLAYERS.remove(player.getUUID());

            // Pequeno custo de fome pelos blocos extras quebrados.
            int extraBlocks = Math.max(0, broken.size() - 1);
            if (extraBlocks > 0 && !creative && config.exhaustionPerBlock > 0) {
                player.causeFoodExhaustion(extraBlocks * config.exhaustionPerBlock);
            }

            if (broken.size() > 1) {
                QuickMineNetworking.sendResult(player, broken.size());
            }
        }
        return true;
    }

    /** Puts each harvested crop back at its first stage, paying with one seed from the harvest's drops. */
    private static void replantCrops(ServerLevel level, BlockState crop, List<BlockPos> harvested, DropCollector drops) {
        BlockState young = CropHarvest.replantState(crop);
        Item seed = crop.getBlock().asItem();
        if (seed == Items.AIR) {
            return;
        }
        for (BlockPos pos : harvested) {
            if (level.getBlockState(pos).isAir() && young.canSurvive(level, pos)
                    && drops.take(stack -> stack.is(seed))) {
                level.setBlock(pos, young, Block.UPDATE_ALL);
            }
        }
    }

    /**
     * Plants a sapling where the trunk met the ground: from the tree's own drops first, otherwise a matching one
     * from the player's inventory (never a different species picked at random).
     * @return where saplings were planted
     */
    private static List<BlockPos> replantSaplings(ServerLevel level, ServerPlayer player, BlockState log,
                                                  List<BlockPos> logs, DropCollector leafDrops,
                                                  DropCollector logDrops) {
        Set<Identifier> matching = new HashSet<>(
                CropHarvest.saplingCandidates(BuiltInRegistries.BLOCK.getKey(log.getBlock())));
        Predicate<ItemStack> sameSpecies = stack -> matching.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        Predicate<ItemStack> anySapling = stack -> stack.is(ItemTags.SAPLINGS);
        List<BlockPos> planted = new ArrayList<>(4);
        for (BlockPos pos : logs) {
            // Large trees stand on up to four trunk blocks; logs above the ground never qualify.
            if (planted.size() >= 4 || !level.getBlockState(pos).isAir()) {
                continue;
            }
            ItemStack sapling = findSapling(player, sameSpecies, anySapling, leafDrops, logDrops);
            if (sapling == null || !(sapling.getItem() instanceof BlockItem blockItem)) {
                return planted;
            }
            BlockState state = blockItem.getBlock().defaultBlockState();
            if (!state.canSurvive(level, pos)) {
                continue;
            }
            if (consumeSapling(player, sapling.getItem(), leafDrops, logDrops)) {
                level.setBlock(pos, state, Block.UPDATE_ALL);
                planted.add(pos.immutable());
            }
        }
        return planted;
    }

    /** Peeks at the sapling that would be used, without consuming it. */
    private static ItemStack findSapling(ServerPlayer player, Predicate<ItemStack> sameSpecies,
                                         Predicate<ItemStack> anySapling, DropCollector... drops) {
        for (Predicate<ItemStack> wanted : List.of(sameSpecies, anySapling)) {
            for (DropCollector collector : drops) {
                ItemStack found = collector == null ? null : collector.peek(wanted);
                if (found != null) {
                    return found;
                }
            }
        }
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (!stack.isEmpty() && sameSpecies.test(stack)) {
                return stack;
            }
        }
        return null;
    }

    private static boolean consumeSapling(ServerPlayer player, Item sapling, DropCollector... drops) {
        for (DropCollector collector : drops) {
            if (collector != null && collector.take(stack -> stack.is(sapling))) {
                return true;
            }
        }
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (!stack.isEmpty() && stack.is(sapling)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    /**
     * Breaks each block the vanilla way (drops, durability, loader break events that claim mods use).
     * @return false if it stopped early to protect the tool or because the tool broke
     */
    private static boolean breakBlocks(ServerLevel level, ServerPlayer player, List<BlockPos> targets,
                                       Predicate<BlockState> stillValid, boolean protectTool, List<BlockPos> broken) {
        for (BlockPos pos : targets) {
            // An earlier break may have changed this block (falling blocks, block updates).
            if (!stillValid.test(level.getBlockState(pos))) {
                continue;
            }

            /*
             * Guarda o estado da mão ANTES da quebra.
             *
             * mão vazia: vazio -> vazio, QuickMine continua
             * ferramenta quebrando: picareta -> vazio, QuickMine para
             */
            ItemStack toolBefore = player.getMainHandItem();

            if (protectTool && ToolProtection.wouldBreak(toolBefore)) {
                player.sendOverlayMessage(Component.translatable("message.quickmine.tool_protected"));
                return false;
            }

            boolean hadDamageableTool = !toolBefore.isEmpty() && toolBefore.isDamageableItem();

            if (!player.gameMode.destroyBlock(pos)) {
                continue;
            }
            broken.add(pos);

            if (hadDamageableTool && player.getMainHandItem().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Natural leaves of the felled tree; not counted as mined blocks and get no extra QuickMine hunger cost.
     * @return the leaves' drops, still uncollected so saplings can be taken from them first
     */
    private static DropCollector fellLeaves(ServerLevel level, ServerPlayer player, GameType mode,
                                            List<BlockPos> logs, QuickMineConfig.Settings config, boolean creative) {
        List<BlockPos> leaves = QuickMineScanner.findTreeLeaves(level, logs, MAX_LEAVES);
        leaves.removeIf(pos -> !QuickMineScanner.canAttemptBreak(player, level, pos, mode));
        if (leaves.isEmpty()) {
            return null;
        }
        DropCollector drops = new DropCollector(level, leaves);
        breakBlocks(level, player, leaves, state -> state.is(BlockTags.LEAVES),
                config.protectTool && !creative, new ArrayList<>());
        return drops;
    }

    /** Finds the item and XP entities a batch of breaks spawned, with one entity query before and after. */
    private static final class DropCollector {
        private final ServerLevel level;
        private final AABB area;
        private final Set<UUID> existing = new HashSet<>();

        DropCollector(ServerLevel level, List<BlockPos> positions) {
            this.level = level;
            this.area = bounds(positions).inflate(1.5);
            for (Entity entity : level.getEntities((Entity) null, area, DropCollector::isDrop)) {
                existing.add(entity.getUUID());
            }
        }

        private List<Entity> newDrops;

        /** Entities spawned since construction; looked up once, after the batch of breaks. */
        private List<Entity> newDrops() {
            if (newDrops == null) {
                newDrops = new ArrayList<>();
                for (Entity entity : level.getEntities((Entity) null, area, DropCollector::isDrop)) {
                    if (!existing.contains(entity.getUUID())) {
                        newDrops.add(entity);
                    }
                }
            }
            return newDrops;
        }

        ItemStack peek(Predicate<ItemStack> wanted) {
            for (Entity entity : newDrops()) {
                if (entity instanceof ItemEntity item && !item.isRemoved() && wanted.test(item.getItem())) {
                    return item.getItem();
                }
            }
            return null;
        }

        /** Removes one matching item from the drops, e.g. a seed or sapling to replant. */
        boolean take(Predicate<ItemStack> wanted) {
            for (Entity entity : newDrops()) {
                if (entity instanceof ItemEntity item && !item.isRemoved() && wanted.test(item.getItem())) {
                    ItemStack rest = item.getItem().copy();
                    rest.shrink(1);
                    if (rest.isEmpty()) {
                        item.discard();
                    } else {
                        item.setItem(rest);
                    }
                    return true;
                }
            }
            return false;
        }

        void collect(ServerPlayer player, BlockPos startPos, QuickMineConfig.Settings config) {
            Vec3 pile = Vec3.atCenterOf(startPos);
            for (Entity entity : newDrops()) {
                if (entity.isRemoved()) {
                    continue;
                }
                if (entity instanceof ItemEntity item) {
                    if (!config.dropsToInventory) {
                        moveTo(item, pile);
                        continue;
                    }
                    ItemStack remaining = item.getItem().copy();
                    player.getInventory().add(remaining);
                    if (remaining.isEmpty()) {
                        item.discard();
                    } else {
                        // Inventory full: leave the rest at the player's feet instead of scattered along the vein.
                        item.setItem(remaining);
                        moveTo(item, player.position());
                    }
                } else if (config.collectXp) {
                    // Vanilla pickup then handles Mending and the XP sound.
                    moveTo(entity, player.position());
                }
            }
        }

        private static boolean isDrop(Entity entity) {
            return entity instanceof ItemEntity || entity instanceof ExperienceOrb;
        }

        private static void moveTo(Entity entity, Vec3 target) {
            entity.setPos(target);
            entity.setDeltaMovement(Vec3.ZERO);
        }

        private static AABB bounds(List<BlockPos> positions) {
            int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
            for (BlockPos pos : positions) {
                minX = Math.min(minX, pos.getX());
                minY = Math.min(minY, pos.getY());
                minZ = Math.min(minZ, pos.getZ());
                maxX = Math.max(maxX, pos.getX());
                maxY = Math.max(maxY, pos.getY());
                maxZ = Math.max(maxZ, pos.getZ());
            }
            return new AABB(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
        }
    }

    private QuickMineHandler() {
    }
}
