package net.thonyy.quickmine.client;

import dev.architectury.networking.NetworkManager;
import net.minecraft.network.chat.Component;
import net.thonyy.quickmine.network.QuickMineNetworking;
import net.thonyy.quickmine.network.QuickMinePreviewRules;

/** Client-only packet handling, kept out of dedicated server initialization. */
public final class QuickMineClientNetworking {
    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, QuickMinePreviewRules.ID, (buf, context) -> {
            QuickMinePreviewRules rules = QuickMinePreviewRules.read(buf);
            context.queue(() -> QuickMineOutlineRenderer.receiveRules(rules));
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, QuickMineNetworking.RESULT, (buf, context) -> {
            int blocks = buf.readVarInt();
            context.queue(() -> QuickMineHud.show(Component.translatable("message.quickmine.blocks_mined", blocks)));
        });
    }

    private QuickMineClientNetworking() {
    }
}
