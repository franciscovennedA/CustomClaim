package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ClaimBlockPriceRequestPacket() implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("customclaim", "claim_block_price_request");
    public static final Type<ClaimBlockPriceRequestPacket> TYPE = new Type<>(ID);

    public static final StreamCodec<FriendlyByteBuf, ClaimBlockPriceRequestPacket> CODEC =
            StreamCodec.unit(new ClaimBlockPriceRequestPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
