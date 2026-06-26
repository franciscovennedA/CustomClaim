package com.venned.customclaim.packet;


import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** S2C — Server tells the client to open the ClaimMapScreen. */
public record ClaimMapOpenPacket() implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("customclaim", "claim_map_open");

    public static final Type<ClaimMapOpenPacket> TYPE = new Type<>(ID);

    public static final StreamCodec<FriendlyByteBuf, ClaimMapOpenPacket> CODEC =
            StreamCodec.of((buf, pkt) -> {}, buf -> new ClaimMapOpenPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}