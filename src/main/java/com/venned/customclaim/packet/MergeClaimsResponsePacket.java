package com.venned.customclaim.packet;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

// MergeClaimsResponsePacket — S2C
public record MergeClaimsResponsePacket(boolean success, String message) implements CustomPacketPayload {
    public static final Type<MergeClaimsResponsePacket> TYPE =
            new Type<>(ResourceLocation.tryBuild("customclaim", "merge_claims_response"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MergeClaimsResponsePacket> CODEC =
            CustomPacketPayload.codec(MergeClaimsResponsePacket::write, MergeClaimsResponsePacket::new);

    public MergeClaimsResponsePacket(RegistryFriendlyByteBuf buf) {
        this(buf.readBoolean(), buf.readUtf());
    }
    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(success);
        buf.writeUtf(message);
    }
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}