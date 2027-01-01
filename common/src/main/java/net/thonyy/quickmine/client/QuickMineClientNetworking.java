package net.thonyy.quickmine.client;

import dev.architectury.networking.NetworkManager;
import net.minecraft.network.chat.Component;
import net.thonyy.quickmine.network.QuickMineNetworking.QuickMineResultPayload;
import net.thonyy.quickmine.network.QuickMineNetworking.ReplantedSaplingsPayload;
import net.thonyy.quickmine.network.QuickMinePreviewRules;

/** Client-only packet handling, kept out of dedicated server initialization. */
public final class QuickMineClientNetworking {
    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C,
                QuickMinePreviewRules.TYPE, QuickMinePreviewRules.STREAM_CODEC,
                (payload, context) -> context.queue(() -> QuickMineOutlineRenderer.receiveRules(payload)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C,
                QuickMineResultPayload.TYPE, QuickMineResultPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> QuickMineHud.show(
                        Component.translatable(
                                "message.quickmine.blocks_mined." + (payload.blocks() == 1 ? "one" : "many"),
                                payload.blocks()))));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C,
                ReplantedSaplingsPayload.TYPE, ReplantedSaplingsPayload.STREAM_CODEC,
                (payload, context) -> context.queue(() -> ReplantGuard.receive(payload.positions())));
    }

    private QuickMineClientNetworking() {
    }
}
