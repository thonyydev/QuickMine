package net.thonyy.quickmine.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.thonyy.quickmine.QuickMine;
import net.thonyy.quickmine.QuickMineState;
import net.thonyy.quickmine.client.QuickMineClientNetworking;


public final class QuickMineNetworking {

    public static final CustomPacketPayload.Type<QuickMineStatePayload> QUICKMINE_STATE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(
                            QuickMine.MOD_ID,
                            "state"
                    )
            );

    public static void register() {
        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                QUICKMINE_STATE,
                QuickMineStatePayload.STREAM_CODEC,
                (payload, context) -> {
                    context.queue(() -> {
                        if (context.getPlayer() instanceof ServerPlayer player) {
                            boolean isActive =
                                    payload.active();

                            QuickMineState.setActive(
                                    player.getUUID(),
                                    isActive
                            );
                            if (isActive) {
                                sendPreviewRules(player);
                            }
                        }
                    });
                }
        );

        if (Platform.getEnvironment() == Env.CLIENT) {
            QuickMineClientNetworking.register();
        } else {
            NetworkManager.registerS2CPayloadType(QuickMineResultPayload.TYPE, QuickMineResultPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(QuickMinePreviewRules.TYPE, QuickMinePreviewRules.STREAM_CODEC);
        }
    }

    public static void sendPreviewRules(ServerPlayer player) {
        if (!NetworkManager.canPlayerReceive(player, QuickMinePreviewRules.TYPE)) {
            return;
        }
        QuickMinePreviewRules rules = QuickMinePreviewRules.current();
        // An unusually large whitelist disables only the remote preview.
        if (rules.allowedBlocks().size() <= QuickMinePreviewRules.MAX_BLOCK_IDS) {
            NetworkManager.sendToPlayer(player, rules);
        }
    }

    public static void sendState(boolean active) {
        NetworkManager.sendToServer(
                new QuickMineStatePayload(active)
        );
    }

    public static void sendResult(
            ServerPlayer player,
            int blocks
    ) {
        if (!NetworkManager.canPlayerReceive(player, QuickMineResultPayload.TYPE)) {
            return;
        }
        NetworkManager.sendToPlayer(
                player,
                new QuickMineResultPayload(blocks)
        );
    }

    public record QuickMineStatePayload(
            boolean active
    ) implements CustomPacketPayload {

        public static final StreamCodec<
                RegistryFriendlyByteBuf,
                QuickMineStatePayload
                > STREAM_CODEC =
                StreamCodec.of(
                        (buf, payload) ->
                                buf.writeBoolean(payload.active()),

                        buf ->
                                new QuickMineStatePayload(
                                        buf.readBoolean()
                                )
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return QUICKMINE_STATE;
        }
    }

    public record QuickMineResultPayload(
            int blocks
    ) implements CustomPacketPayload {

        public static final Type<QuickMineResultPayload> TYPE =
                new Type<>(
                        ResourceLocation.fromNamespaceAndPath(
                                QuickMine.MOD_ID,
                                "result"
                        )
                );

        public static final StreamCodec<
                RegistryFriendlyByteBuf,
                QuickMineResultPayload
                > STREAM_CODEC =
                StreamCodec.of(
                        (buf, payload) ->
                                buf.writeVarInt(payload.blocks()),

                        buf ->
                                new QuickMineResultPayload(
                                        buf.readVarInt()
                                )
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private QuickMineNetworking() {
    }
}
