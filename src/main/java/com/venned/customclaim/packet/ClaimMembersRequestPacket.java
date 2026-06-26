package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Client → Server: "send me the members of this claim."
 * claimId is the UUID of the GriefDefender claim.
 */
public record ClaimMembersRequestPacket(UUID claimId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClaimMembersRequestPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("customclaim", "claim_members_request"));

    public static final StreamCodec<FriendlyByteBuf, ClaimMembersRequestPacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeLong(pkt.claimId().getMostSignificantBits());
                        buf.writeLong(pkt.claimId().getLeastSignificantBits());
                    },
                    buf -> new ClaimMembersRequestPacket(new UUID(buf.readLong(), buf.readLong()))
            );

    @Override public CustomPacketPayload.Type<ClaimMembersRequestPacket> type() { return TYPE; }
}