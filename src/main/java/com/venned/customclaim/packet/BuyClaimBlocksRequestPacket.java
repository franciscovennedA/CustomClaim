package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BuyClaimBlocksRequestPacket(int amount) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("customclaim", "buy_claim_blocks_request");
    public static final Type<BuyClaimBlocksRequestPacket> TYPE = new Type<>(ID);

    public static final StreamCodec<FriendlyByteBuf, BuyClaimBlocksRequestPacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> buf.writeVarInt(pkt.amount()),
                    buf -> new BuyClaimBlocksRequestPacket(buf.readVarInt())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
