// packet/ClaimBlocksRequestPacket.java
package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ClaimBlocksRequestPacket() implements CustomPacketPayload {

    public static final Type<ClaimBlocksRequestPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("customclaim", "claim_blocks_request"));

    public static final StreamCodec<FriendlyByteBuf, ClaimBlocksRequestPacket> CODEC =
            StreamCodec.of((buf, pkt) -> {}, buf -> new ClaimBlocksRequestPacket());

    @Override public Type<ClaimBlocksRequestPacket> type() { return TYPE; }
}