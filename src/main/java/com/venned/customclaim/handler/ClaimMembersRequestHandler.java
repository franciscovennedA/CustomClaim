package com.venned.customclaim.handler;

import com.griefdefender.api.GriefDefender;
import com.griefdefender.api.claim.Claim;
import com.griefdefender.api.claim.TrustTypes;
import com.griefdefender.util.ForgeUtil;
import com.venned.customclaim.packet.ClaimMembersRequestPacket;
import com.venned.customclaim.packet.ClaimMembersResponsePacket;
import com.venned.customclaim.packet.ClaimMembersResponsePacket.MemberEntry;
import com.venned.customclaim.packet.ClaimMembersResponsePacket.TrustLevel;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

public class ClaimMembersRequestHandler {

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(
                ClaimMembersRequestPacket.TYPE,
                (packet, ctx) -> {
                    ServerPlayer player = ctx.player();
                    ctx.server().execute(() -> handle(player, packet));
                }
        );
    }

    private static void handle(ServerPlayer player, ClaimMembersRequestPacket packet) {
        UUID worldUUID = ForgeUtil.getWorldUniqueId(player.level());
        Collection<? extends Claim> all =
                GriefDefender.getCore().getClaimManager(worldUUID).getWorldClaims();

        Optional<? extends Claim> found = all.stream()
                .filter(c -> packet.claimId().equals(c.getUniqueId()))
                .findFirst();

        if (found.isEmpty()) {
            ServerPlayNetworking.send(player,
                    new ClaimMembersResponsePacket(packet.claimId(), List.of()));
            return;
        }

        Claim claim = found.get();

        boolean isOwner = player.getUUID().equals(claim.getOwnerUniqueId());
        boolean isAdmin = player.hasPermissions(4);



        if (!isOwner && !isAdmin) {
            ServerPlayNetworking.send(player,
                    new ClaimMembersResponsePacket(packet.claimId(), List.of()));
            return;
        }



        List<MemberEntry> members = new ArrayList<>();

        appendTrust(claim, TrustTypes.ACCESSOR, TrustLevel.ACCESSOR, members);
        appendTrust(claim, TrustTypes.CONTAINER, TrustLevel.CONTAINER, members);
        appendTrust(claim, TrustTypes.BUILDER,   TrustLevel.BUILDER,   members);
        appendTrust(claim, TrustTypes.MANAGER,   TrustLevel.MANAGER,   members);

        ServerPlayNetworking.send(player,
                new ClaimMembersResponsePacket(packet.claimId(), members));
    }

    private static void appendTrust(
            Claim claim,
            com.griefdefender.api.claim.TrustType gdType,
            TrustLevel level,
            List<MemberEntry> out
    ) {
        Set<UUID> uuids = claim.getUserTrusts(gdType);
        if (uuids == null) return;

        for (UUID uuid : uuids) {

            String name = "Unknown";

            var user = GriefDefender.getCore().getUser(uuid);

            if (user != null) {
                String friendly = user.getFriendlyName();

                if (friendly != null && !friendly.isBlank()) {
                    name = friendly;
                }
            }

            out.add(new MemberEntry(uuid, name, level));
        }
    }
}