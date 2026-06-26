package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;


public record DeleteClaimResponsePacket(List<ChunkDeleteResult> results) implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("customclaim", "delete_claim_response");
    public static final Type<DeleteClaimResponsePacket> TYPE = new Type<>(ID);

    public enum DeleteResultType {
        DELETED, NOT_YOUR_CLAIM, NO_CLAIM, NO_PERMISSION, ERROR
    }

    public record ChunkDeleteResult(int chunkX, int chunkZ, DeleteResultType result, String ownerName) {}

    public static final StreamCodec<FriendlyByteBuf, DeleteClaimResponsePacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeVarInt(pkt.results().size());
                        for (ChunkDeleteResult r : pkt.results()) {
                            buf.writeInt(r.chunkX());
                            buf.writeInt(r.chunkZ());
                            buf.writeUtf(r.result().name());
                            buf.writeUtf(r.ownerName() != null ? r.ownerName() : "");
                        }
                    },
                    buf -> {
                        int size = buf.readVarInt();
                        List<ChunkDeleteResult> list = new ArrayList<>(size);
                        for (int i = 0; i < size; i++) {
                            list.add(new ChunkDeleteResult(
                                    buf.readInt(),
                                    buf.readInt(),
                                    DeleteResultType.valueOf(buf.readUtf()),
                                    buf.readUtf()
                            ));
                        }
                        return new DeleteClaimResponsePacket(list);
                    }
            );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}