package net.thonyy.quickmine.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.thonyy.quickmine.MiningShape;
import net.thonyy.quickmine.QuickMine;
import net.thonyy.quickmine.QuickMineState;
import net.thonyy.quickmine.SaplingProtection;
import net.thonyy.quickmine.client.QuickMineClientNetworking;

import java.util.List;

public final class QuickMineNetworking {

    public static final CustomPacketPayload.Type<QuickMineStatePayload> QUICKMINE_STATE =
            new CustomPacketPayload.Type<>(
                    Identifier.fromNamespaceAndPath(
                            QuickMine.MOD_ID,
                            "state_v2"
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
                                    isActive,
                                    MiningShape.byId(payload.shape())
                            );
                            if (isActive) {
                                sendPreviewRules(player);
                            }
                        }
                    });
                }
        );

        NetworkManager.registerReceiver(
                NetworkManager.Side.C2S,
                AttackReleasedPayload.TYPE,
                AttackReleasedPayload.STREAM_CODEC,
                (payload, context) -> context.queue(
                        () -> SaplingProtection.release(context.getPlayer().getUUID()))
        );

        if (Platform.getEnvironment() == Env.CLIENT) {
            QuickMineClientNetworking.register();
        } else {
            NetworkManager.registerS2CPayloadType(QuickMineResultPayload.TYPE, QuickMineResultPayload.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(QuickMinePreviewRules.TYPE, QuickMinePreviewRules.STREAM_CODEC);
            NetworkManager.registerS2CPayloadType(ReplantedSaplingsPayload.TYPE, ReplantedSaplingsPayload.STREAM_CODEC);
        }
    }

    public static void sendPreviewRules(ServerPlayer player) {
        if (!NetworkManager.canPlayerReceive(player, QuickMinePreviewRules.TYPE)) {
            return;
        }
        QuickMinePreviewRules rules = QuickMinePreviewRules.current();
        if (rules.fitsInPacket()) {
            NetworkManager.sendToPlayer(player, rules);
        }
    }

    public static void sendState(boolean active, MiningShape shape) {
        NetworkManager.sendToServer(
                new QuickMineStatePayload(active, shape.id())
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

    /** Keeps the player's current click off the saplings; a client that cannot report the release gets no lock. */
    public static void protectSaplings(ServerPlayer player, List<BlockPos> saplings) {
        if (saplings.isEmpty() || !NetworkManager.canPlayerReceive(player, ReplantedSaplingsPayload.TYPE)) {
            return;
        }
        SaplingProtection.protect(player.getUUID(), saplings);
        NetworkManager.sendToPlayer(player, new ReplantedSaplingsPayload(saplings));
    }

    public static void sendAttackReleased() {
        if (NetworkManager.canServerReceive(AttackReleasedPayload.TYPE)) {
            NetworkManager.sendToServer(AttackReleasedPayload.INSTANCE);
        }
    }

    /** @param shape the {@link MiningShape#id()}; unknown values fall back to the vein */
    public record QuickMineStatePayload(
            boolean active,
            int shape
    ) implements CustomPacketPayload {

        public static final StreamCodec<
                RegistryFriendlyByteBuf,
                QuickMineStatePayload
                > STREAM_CODEC =
                StreamCodec.of(
                        (buf, payload) -> {
                            buf.writeBoolean(payload.active());
                            buf.writeVarInt(payload.shape());
                        },

                        buf ->
                                new QuickMineStatePayload(
                                        buf.readBoolean(),
                                        buf.readVarInt()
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
                        Identifier.fromNamespaceAndPath(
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

    /** S2C: saplings QuickMine just planted for this player (at most one per trunk block of a 2x2 tree). */
    public record ReplantedSaplingsPayload(List<BlockPos> positions) implements CustomPacketPayload {
        public static final Type<ReplantedSaplingsPayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(QuickMine.MOD_ID, "replanted_saplings"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ReplantedSaplingsPayload> STREAM_CODEC =
                BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(4))
                        .map(ReplantedSaplingsPayload::new, ReplantedSaplingsPayload::positions).cast();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** C2S: the player let go of the attack button after a {@link ReplantedSaplingsPayload}. */
    public record AttackReleasedPayload() implements CustomPacketPayload {
        public static final AttackReleasedPayload INSTANCE = new AttackReleasedPayload();
        public static final Type<AttackReleasedPayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(QuickMine.MOD_ID, "attack_released"));
        public static final StreamCodec<RegistryFriendlyByteBuf, AttackReleasedPayload> STREAM_CODEC =
                StreamCodec.unit(INSTANCE);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private QuickMineNetworking() {
    }
}
