package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * S2C — Server responds with per-chunk results.
 *
 * ResultType:
 *   SUCCESS          — chunk claimed OK
 *   OVERLAPPING      — already claimed by another owner
 *   ALREADY_YOURS    — you already own this chunk
 *   MAX_EXCEEDED     — would exceed your max claim size
 *   CANCELLED        — a plugin cancelled the event
 *   ERROR            — generic GriefDefender error (name included)
 */
public record ClaimChunkResponsePacket(List<ChunkResult> results) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("customclaim", "claim_chunk_response");
    public static final Type<ClaimChunkResponsePacket> TYPE = new Type<>(ID);

    public enum ResultType { SUCCESS, OVERLAPPING, ALREADY_YOURS, MAX_EXCEEDED, CANCELLED, ERROR }

    public record ChunkResult(int chunkX, int chunkZ, ResultType result, String ownerName) {}

    public static final StreamCodec<FriendlyByteBuf, ClaimChunkResponsePacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeVarInt(pkt.results().size());
                        for (ChunkResult r : pkt.results()) {
                            buf.writeInt(r.chunkX());
                            buf.writeInt(r.chunkZ());
                            buf.writeUtf(r.result().name());
                            buf.writeUtf(r.ownerName() != null ? r.ownerName() : "");
                        }
                    },
                    buf -> {
                        int size = buf.readVarInt();
                        List<ChunkResult> list = new ArrayList<>(size);
                        for (int i = 0; i < size; i++) {
                            list.add(new ChunkResult(
                                    buf.readInt(),
                                    buf.readInt(),
                                    ResultType.valueOf(buf.readUtf()),
                                    buf.readUtf()
                            ));
                        }
                        return new ClaimChunkResponsePacket(list);
                    }
            );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}