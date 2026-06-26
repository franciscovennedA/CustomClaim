package com.venned.customclaim.packet;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record MergeClaimsRequestPacket(List<Point> points) implements CustomPacketPayload {

    public record Point(int x, int z) {}

    public static final CustomPacketPayload.Type<MergeClaimsRequestPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.tryBuild("customclaim", "merge_claims_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MergeClaimsRequestPacket> CODEC =
            CustomPacketPayload.codec(MergeClaimsRequestPacket::write, MergeClaimsRequestPacket::new);

    public MergeClaimsRequestPacket(RegistryFriendlyByteBuf buf) {
        this(readPoints(buf));
    }

    private static List<Point> readPoints(RegistryFriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Point> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int x = buf.readVarInt();
            int z = buf.readVarInt();
            list.add(new Point(x, z));
        }
        return list;
    }

    public void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(this.points.size());
        for (Point p : this.points) {
            buf.writeVarInt(p.x());
            buf.writeVarInt(p.z());
        }
    }

    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}