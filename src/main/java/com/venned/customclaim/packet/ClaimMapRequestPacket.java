package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;


public record ClaimMapRequestPacket(int chunkX, int chunkZ, int radiusChunks) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("customclaim", "claim_map_request");

    public static final Type<ClaimMapRequestPacket> TYPE = new Type<>(ID);

    /** Codec: write 3 ints, read 3 ints. */
    public static final StreamCodec<FriendlyByteBuf, ClaimMapRequestPacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeInt(pkt.chunkX());
                        buf.writeInt(pkt.chunkZ());
                        buf.writeInt(pkt.radiusChunks());
                    },
                    buf -> new ClaimMapRequestPacket(buf.readInt(), buf.readInt(), buf.readInt())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}