package net.thonyy.quickmine.client;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.event.events.common.InteractionEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.thonyy.quickmine.SaplingProtection;
import net.thonyy.quickmine.network.QuickMineNetworking;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Keeps the click that felled a tree from also breaking the saplings replanted in its place. */
final class ReplantGuard {

    private static final Set<BlockPos> SAPLINGS = new HashSet<>();
    /** A respawn or dimension change makes a new player; the server drops the protection then too. */
    private static LocalPlayer owner;

    static void register() {
        // Before the tick reads the attack key, so a new click is never mistaken for the old one.
        ClientTickEvent.CLIENT_PRE.register(client -> {
            if (SAPLINGS.isEmpty()) {
                return;
            }
            if (client.player != owner) {
                SAPLINGS.clear();
                owner = null;
            } else if (!client.options.keyAttack.isDown()) {
                SAPLINGS.clear();
                QuickMineNetworking.sendAttackReleased();
            }
        });
        // Stops the attack before the client predicts anything, so the sapling never flickers.
        InteractionEvent.CLIENT_PRE_ATTACK.register((player, clickCount) -> {
            HitResult hit = Minecraft.getInstance().hitResult;
            return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                    && SaplingProtection.covers(SAPLINGS, block.getBlockPos())
                    ? EventResult.interruptFalse() : EventResult.pass();
        });
    }

    /** Arrives before the saplings themselves, which the server sends at the end of its tick. */
    static void receive(List<BlockPos> saplings) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            return;
        }
        if (!client.options.keyAttack.isDown()) {
            // Already released while the packet was on its way.
            QuickMineNetworking.sendAttackReleased();
            return;
        }
        if (client.player != owner) {
            SAPLINGS.clear();
            owner = client.player;
        }
        SAPLINGS.addAll(saplings);
    }

    private ReplantGuard() {
    }
}
