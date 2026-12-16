package net.thonyy.quickmine.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.thonyy.quickmine.QuickMine;
import net.thonyy.quickmine.QuickMineState;
import net.thonyy.quickmine.client.QuickMineClientNetworking;

/** 1.20.1 has no payload types: each packet is a channel id plus a hand-written buffer. */
public final class QuickMineNetworking {

    /** C2S: one boolean, whether the activation key is active. */
    public static final ResourceLocation QUICKMINE_STATE = new ResourceLocation(QuickMine.MOD_ID, "state");
    /** S2C: one varint, the number of blocks mined, for the HUD. */
    public static final ResourceLocation RESULT = new ResourceLocation(QuickMine.MOD_ID, "result");

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, QUICKMINE_STATE, (buf, context) -> {
            boolean active = buf.readBoolean();
            context.queue(() -> {
                if (context.getPlayer() instanceof ServerPlayer player) {
                    QuickMineState.setActive(player.getUUID(), active);
                    if (active) {
                        sendPreviewRules(player);
                    }
                }
            });
        });

        if (Platform.getEnvironment() == Env.CLIENT) {
            QuickMineClientNetworking.register();
        }
    }

    public static void sendPreviewRules(ServerPlayer player) {
        if (!NetworkManager.canPlayerReceive(player, QuickMinePreviewRules.ID)) {
            return;
        }
        QuickMinePreviewRules rules = QuickMinePreviewRules.current();
        // An unusually large whitelist disables only the remote preview.
        if (rules.allowedBlocks().size() <= QuickMinePreviewRules.MAX_BLOCK_IDS) {
            FriendlyByteBuf buf = newBuffer();
            rules.write(buf);
            NetworkManager.sendToPlayer(player, QuickMinePreviewRules.ID, buf);
        }
    }

    public static void sendState(boolean active) {
        FriendlyByteBuf buf = newBuffer();
        buf.writeBoolean(active);
        NetworkManager.sendToServer(QUICKMINE_STATE, buf);
    }

    public static void sendResult(ServerPlayer player, int blocks) {
        if (!NetworkManager.canPlayerReceive(player, RESULT)) {
            return;
        }
        FriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(blocks);
        NetworkManager.sendToPlayer(player, RESULT, buf);
    }

    private static FriendlyByteBuf newBuffer() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }

    private QuickMineNetworking() {
    }
}
