package com.venned.customclaim.packet;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record ClaimMembersResponsePacket(UUID claimId, List<MemberEntry> members)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ClaimMembersResponsePacket> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath("customclaim", "claim_members_response")
            );

    public enum TrustLevel { ACCESSOR, CONTAINER, BUILDER, MANAGER }

    public record MemberEntry(UUID uuid, String name, TrustLevel trust) {}

    public static final StreamCodec<RegistryFriendlyByteBuf, ClaimMembersResponsePacket> CODEC =
            StreamCodec.of(
                    (buf, pkt) -> {
                        buf.writeUUID(pkt.claimId());
                        buf.writeVarInt(pkt.members().size());
                        for (MemberEntry m : pkt.members()) {
                            buf.writeUUID(m.uuid());
                            buf.writeUtf(m.name() == null ? "" : m.name());
                            buf.writeVarInt(m.trust().ordinal());
                        }
                    },
                    buf -> {
                        UUID claimId = buf.readUUID();
                        int count = buf.readVarInt();
                        List<MemberEntry> members = new ArrayList<>(count);

                        for (int i = 0; i < count; i++) {
                            UUID uuid = buf.readUUID();
                            String name = buf.readUtf(32767);
                            TrustLevel trust = TrustLevel.values()[buf.readVarInt()];
                            members.add(new MemberEntry(uuid, name, trust));
                        }

                        return new ClaimMembersResponsePacket(claimId, members);
                    }
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}