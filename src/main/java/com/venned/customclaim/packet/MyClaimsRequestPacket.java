package com.venned.customclaim.packet;



import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record MyClaimsRequestPacket() implements CustomPacketPayload {
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("customclaim", "my_claims_request");
    public static final Type<MyClaimsRequestPacket> TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, MyClaimsRequestPacket> CODEC =
            StreamCodec.of((buf, pkt) -> {}, buf -> new MyClaimsRequestPacket());

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}