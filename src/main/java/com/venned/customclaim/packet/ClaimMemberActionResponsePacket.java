package com.venned.customclaim.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** Server → Client: result of an add/remove/change-trust action. */
public record ClaimMemberActionResponsePacket(
        UUID claimId,
        boolean success,
        String message
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClaimMemberActionResponsePacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("customclaim", "claim_member_action_response"));

    public static final StreamCodec<FriendlyByteBuf, ClaimMemberActionResponsePacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeLong(pkt.claimId().getMostSignificantBits());
                        buf.writeLong(pkt.claimId().getLeastSignificantBits());
                        buf.writeBoolean(pkt.success());
                        buf.writeUtf(pkt.message(), 256);
                    },
                    buf -> new ClaimMemberActionResponsePacket(
                            new UUID(buf.readLong(), buf.readLong()),
                            buf.readBoolean(),
                            buf.readUtf(256)
                    )
            );

    @Override public CustomPacketPayload.Type<ClaimMemberActionResponsePacket> type() { return TYPE; }
}