package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record ClaimMapResponsePacket(List<ClaimEntry> entries) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClaimMapResponsePacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("customclaim", "claim_map_response"));

    /**
     * @param claimId   GriefDefender claim UUID (used for member management)
     * @param ownerUUID owner UUID
     * @param ownerName owner display name
     * @param claimType BASIC / TOWN / ADMIN
     * @param x1 z1 x2 z2  block-coordinate bounding box
     */
    public record ClaimEntry(
            UUID claimId,
            UUID ownerUUID,
            String ownerName,
            String claimType,
            int x1, int z1, int x2, int z2
    ) {}

    public static final StreamCodec<FriendlyByteBuf, ClaimMapResponsePacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeInt(pkt.entries().size());
                        for (ClaimEntry e : pkt.entries()) {
                            // claimId
                            buf.writeLong(e.claimId().getMostSignificantBits());
                            buf.writeLong(e.claimId().getLeastSignificantBits());
                            // ownerUUID
                            buf.writeLong(e.ownerUUID().getMostSignificantBits());
                            buf.writeLong(e.ownerUUID().getLeastSignificantBits());
                            buf.writeUtf(e.ownerName(), 64);
                            buf.writeUtf(e.claimType(), 32);
                            buf.writeInt(e.x1()); buf.writeInt(e.z1());
                            buf.writeInt(e.x2()); buf.writeInt(e.z2());
                        }
                    },
                    buf -> {
                        int count = buf.readInt();
                        List<ClaimEntry> list = new ArrayList<>(count);
                        for (int i = 0; i < count; i++) {
                            UUID claimId  = new UUID(buf.readLong(), buf.readLong());
                            UUID ownerUUID = new UUID(buf.readLong(), buf.readLong());
                            String name   = buf.readUtf(64);
                            String type   = buf.readUtf(32);
                            int x1=buf.readInt(), z1=buf.readInt();
                            int x2=buf.readInt(), z2=buf.readInt();
                            list.add(new ClaimEntry(claimId, ownerUUID, name, type, x1, z1, x2, z2));
                        }
                        return new ClaimMapResponsePacket(list);
                    }
            );

    @Override public CustomPacketPayload.Type<ClaimMapResponsePacket> type() { return TYPE; }
}