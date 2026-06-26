package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ClaimBlockPriceResponsePacket(int price) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("customclaim", "claim_block_price_response");
    public static final Type<ClaimBlockPriceResponsePacket> TYPE = new Type<>(ID);

    public static final StreamCodec<FriendlyByteBuf, ClaimBlockPriceResponsePacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> buf.writeVarInt(pkt.price()),
                    buf -> new ClaimBlockPriceResponsePacket(buf.readVarInt())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
