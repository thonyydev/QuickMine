package net.thonyy.quickmine;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import net.minecraft.core.BlockPos;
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

                    // The server owns the whitelist; excluded blocks keep vanilla mining.
                    if (!QuickMineConfig.isBlockAllowed(state)) {
                        return EventResult.pass();
                    }

                    if (QuickMineConfig.isRequireCorrectTool() && !player.getAbilities().instabuild
                            && !ToolProtection.isCorrectTool(player.getMainHandItem(), state)) {
                        return EventResult.pass();
                    }

                    /*
                     * Cancela a quebra original porque
                     * o próprio QuickMine já quebra o bloco inicial.
                     */
                    return mineConnectedBlocks(serverLevel, pos, state, player)
                            ? EventResult.interruptFalse()
                            : EventResult.pass();
                });
    }

    /** @return false when nothing could be scanned, so vanilla handles the break. */
    private static boolean mineConnectedBlocks(
            ServerLevel level,
            BlockPos startPos,
            BlockState targetState,
            ServerPlayer player) {
        QuickMineConfig.Settings config = QuickMineConfig.snapshot();
        GameType mode = player.gameMode.getGameModeForPlayer();
        boolean creative = player.getAbilities().instabuild;
        // Variants must pass the whitelist too, or allowing iron_ore would also break deepslate_iron_ore.
        Predicate<BlockState> matcher = VeinMatcher.forTarget(targetState, config.matchVariants)
                .and(QuickMineConfig::isBlockAllowed);

        // Same traversal as the client preview, so what the outline shows is what gets mined.
        List<BlockPos> vein = QuickMineScanner.findConnectedBlocks(level, startPos, matcher, config.maxBlocks,
                pos -> QuickMineScanner.canAttemptBreak(player, level, pos, mode), () -> true);
        if (vein.isEmpty()) {
            return false;
        }

        List<BlockPos> broken = new ArrayList<>(vein.size());

        PROCESSING_PLAYERS.add(player.getUUID());

        try {
            DropCollector drops = new DropCollector(level, vein);
            boolean finished = breakBlocks(level, player, vein, matcher, config.protectTool && !creative, broken);
            drops.collect(player, startPos, config);

            if (finished && config.fellTrees && targetState.is(BlockTags.LOGS) && !broken.isEmpty()) {
                fellLeaves(level, player, mode, startPos, broken, config, creative);
            }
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
                player.displayClientMessage(Component.translatable("message.quickmine.tool_protected"), true);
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

    /** Natural leaves of the felled tree; not counted as mined blocks and get no extra QuickMine hunger cost. */
    private static void fellLeaves(ServerLevel level, ServerPlayer player, GameType mode, BlockPos startPos,
                                   List<BlockPos> logs, QuickMineConfig.Settings config, boolean creative) {
        List<BlockPos> leaves = QuickMineScanner.findTreeLeaves(level, logs, MAX_LEAVES);
        leaves.removeIf(pos -> !QuickMineScanner.canAttemptBreak(player, level, pos, mode));
        if (leaves.isEmpty()) {
            return;
        }
        DropCollector drops = new DropCollector(level, leaves);
        breakBlocks(level, player, leaves, state -> state.is(BlockTags.LEAVES),
                config.protectTool && !creative, new ArrayList<>());
        drops.collect(player, startPos, config);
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

        void collect(ServerPlayer player, BlockPos startPos, QuickMineConfig.Settings config) {
            Vec3 pile = Vec3.atCenterOf(startPos);
            for (Entity entity : level.getEntities((Entity) null, area, DropCollector::isDrop)) {
                if (existing.contains(entity.getUUID()) || entity.isRemoved()) {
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
