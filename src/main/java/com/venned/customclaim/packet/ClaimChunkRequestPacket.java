package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * C2S — Client sends a list of chunk coords it wants to claim.
 * Each entry is a (chunkX, chunkZ) pair.
 */
public record ClaimChunkRequestPacket(List<ChunkPos> chunks) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("customclaim", "claim_chunk_request");
    public static final Type<ClaimChunkRequestPacket> TYPE = new Type<>(ID);

    public record ChunkPos(int x, int z) {}

    public static final StreamCodec<FriendlyByteBuf, ClaimChunkRequestPacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeVarInt(pkt.chunks().size());
                        for (ChunkPos p : pkt.chunks()) {
                            buf.writeInt(p.x());
                            buf.writeInt(p.z());
                        }
                    },
                    buf -> {
                        int size = buf.readVarInt();
                        List<ChunkPos> list = new ArrayList<>(size);
                        for (int i = 0; i < size; i++)
                            list.add(new ChunkPos(buf.readInt(), buf.readInt()));
                        return new ClaimChunkRequestPacket(list);
                    }
            );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}