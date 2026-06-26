package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BuyClaimBlocksResponsePacket(
        boolean success,
        String message,
        int amount,
        int priceEach,
        int totalPrice,
        int remaining,
        int total
) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("customclaim", "buy_claim_blocks_response");
    public static final Type<BuyClaimBlocksResponsePacket> TYPE = new Type<>(ID);

    public static final StreamCodec<FriendlyByteBuf, BuyClaimBlocksResponsePacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeBoolean(pkt.success());
                        buf.writeUtf(pkt.message());
                        buf.writeVarInt(pkt.amount());
                        buf.writeVarInt(pkt.priceEach());
                        buf.writeVarInt(pkt.totalPrice());
                        buf.writeVarInt(pkt.remaining());
                        buf.writeVarInt(pkt.total());
                    },
                    buf -> new BuyClaimBlocksResponsePacket(
                            buf.readBoolean(),
                            buf.readUtf(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt(),
                            buf.readVarInt()
                    )
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
