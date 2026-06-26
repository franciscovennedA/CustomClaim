// packet/MyClaimsResponsePacket.java
package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record MyClaimsResponsePacket(List<ClaimMapResponsePacket.ClaimEntry> claims)
        implements CustomPacketPayload {

    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("customclaim", "my_claims_response");
    public static final Type<MyClaimsResponsePacket> TYPE = new Type<>(ID);

    public static final StreamCodec<FriendlyByteBuf, MyClaimsResponsePacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeInt(pkt.claims().size());
                        for (var e : pkt.claims()) {
                            buf.writeUUID(e.ownerUUID());
                            buf.writeUUID(e.claimId());
                            buf.writeUtf(e.ownerName());
                            buf.writeUtf(e.claimType());
                            buf.writeInt(e.x1()); buf.writeInt(e.z1());
                            buf.writeInt(e.x2()); buf.writeInt(e.z2());
                        }
                    },
                    buf -> {
                        int size = buf.readInt();
                        List<ClaimMapResponsePacket.ClaimEntry> list = new ArrayList<>(size);
                        for (int i = 0; i < size; i++)
                            list.add(new ClaimMapResponsePacket.ClaimEntry(
                                    buf.readUUID(), buf.readUUID(), buf.readUtf(), buf.readUtf(),
                                    buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt()));
                        return new MyClaimsResponsePacket(list);
                    }
            );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}