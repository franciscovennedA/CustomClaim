// packet/ClaimBlocksResponsePacket.java
package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ClaimBlocksResponsePacket(int remaining, int total) implements CustomPacketPayload {

    public static final Type<ClaimBlocksResponsePacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("customclaim", "claim_blocks_response"));

    public static final StreamCodec<FriendlyByteBuf, ClaimBlocksResponsePacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> { buf.writeInt(pkt.remaining()); buf.writeInt(pkt.total()); },
                    buf -> new ClaimBlocksResponsePacket(buf.readInt(), buf.readInt())
            );

    @Override public Type<ClaimBlocksResponsePacket> type() { return TYPE; }
}