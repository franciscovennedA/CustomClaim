package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Client → Server: add, remove, or change trust level of a member.
 */
public record ClaimMemberActionPacket(
        UUID claimId,
        Action action,
        String targetName,  // player name (server resolves to UUID)
        ClaimMembersResponsePacket.TrustLevel trust  // ignored for REMOVE
) implements CustomPacketPayload {

    public enum Action { ADD, REMOVE, CHANGE_TRUST }

    public static final CustomPacketPayload.Type<ClaimMemberActionPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("customclaim", "claim_member_action"));

    public static final StreamCodec<FriendlyByteBuf, ClaimMemberActionPacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeLong(pkt.claimId().getMostSignificantBits());
                        buf.writeLong(pkt.claimId().getLeastSignificantBits());
                        buf.writeInt(pkt.action().ordinal());
                        buf.writeUtf(pkt.targetName(), 64);
                        buf.writeInt(pkt.trust().ordinal());
                    },
                    buf -> new ClaimMemberActionPacket(
                            new UUID(buf.readLong(), buf.readLong()),
                            Action.values()[buf.readInt()],
                            buf.readUtf(64),
                            ClaimMembersResponsePacket.TrustLevel.values()[buf.readInt()]
                    )
            );

    @Override public CustomPacketPayload.Type<ClaimMemberActionPacket> type() { return TYPE; }
}