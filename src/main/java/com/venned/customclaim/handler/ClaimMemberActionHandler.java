package com.venned.customclaim.handler;

import com.griefdefender.api.GriefDefender;
import com.griefdefender.api.claim.Claim;
import com.griefdefender.api.claim.TrustType;
import com.griefdefender.api.claim.TrustTypes;
import com.griefdefender.util.ForgeUtil;
import com.venned.customclaim.packet.ClaimMemberActionPacket;
import com.venned.customclaim.packet.ClaimMemberActionResponsePacket;
import com.venned.customclaim.packet.ClaimMembersResponsePacket.TrustLevel;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public class ClaimMemberActionHandler {

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(
                ClaimMemberActionPacket.TYPE,
                (packet, ctx) -> {
                    ServerPlayer player = ctx.player();
                    ctx.server().execute(() -> handle(player, ctx.server(), packet));
                }
        );
    }

    private static void handle(ServerPlayer player, MinecraftServer server,
                               ClaimMemberActionPacket packet) {
        UUID worldUUID = ForgeUtil.getWorldUniqueId(player.level());
        Collection<? extends Claim> all =
                GriefDefender.getCore().getClaimManager(worldUUID).getWorldClaims();

        Optional<? extends Claim> found = all.stream()
                .filter(c -> packet.claimId().equals(c.getUniqueId()))
                .findFirst();

        if (found.isEmpty()) {
            reply(player, packet.claimId(), false, "Claim not found.");
            return;
        }

        Claim claim = found.get();
        boolean isOwner = player.getUUID().equals(claim.getOwnerUniqueId());
        boolean isAdmin = player.hasPermissions(4);

        if (!isOwner && !isAdmin) {
            reply(player, packet.claimId(), false, "You don't own this claim.");
            return;
        }


        String targetName = packet.targetName().trim();
        if (targetName.isEmpty()) {
            reply(player, packet.claimId(), false, "Player name cannot be empty.");
            return;
        }

        UUID targetUUID = resolveUUID(server, targetName);
        if (targetUUID == null) {
            reply(player, packet.claimId(), false,
                    "Player '" + targetName + "' not found. They must have joined this server at least once.");
            return;
        }


        if (targetUUID.equals(claim.getOwnerUniqueId())) {
            reply(player, packet.claimId(), false, "Cannot modify the claim owner's trust.");
            return;
        }

        try {
            switch (packet.action()) {
                case ADD, CHANGE_TRUST -> {

                    removeFromAllTrust(claim, targetUUID);
                    TrustType gdType = toGdTrust(packet.trust());
                    claim.addUserTrust(targetUUID, gdType);
                    String verb = packet.action() == ClaimMemberActionPacket.Action.ADD
                            ? "Added" : "Updated";
                    reply(player, packet.claimId(), true,
                            verb + " §f" + targetName + " §awith trust: §f" + packet.trust().name());
                }
                case REMOVE -> {
                    removeFromAllTrust(claim, targetUUID);
                    reply(player, packet.claimId(), true,
                            "Removed §f" + targetName + " §afrom claim.");
                }
            }
        } catch (Exception e) {
            reply(player, packet.claimId(), false, "Error: " + e.getMessage());
        }
    }

    private static void removeFromAllTrust(Claim claim, UUID uuid) {
        for (TrustType type : new TrustType[]{
                TrustTypes.ACCESSOR, TrustTypes.CONTAINER,
                TrustTypes.BUILDER, TrustTypes.MANAGER }) {
            try { claim.removeUserTrust(uuid, type); } catch (Exception ignored) {}
        }
    }

    private static TrustType toGdTrust(TrustLevel level) {
        return switch (level) {
            case ACCESSOR  -> TrustTypes.ACCESSOR;
            case CONTAINER -> TrustTypes.CONTAINER;
            case BUILDER   -> TrustTypes.BUILDER;
            case MANAGER   -> TrustTypes.MANAGER;
        };
    }


    private static UUID resolveUUID(MinecraftServer server, String name) {

        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.getName().getString().equalsIgnoreCase(name)) {
                return p.getUUID();
            }
        }


        UUID uuid = GriefDefender.getRegistry().lookupUserUniqueId(name);
        if (uuid != null) {
            return uuid;
        }


        return null;
    }
    private static void reply(ServerPlayer player, UUID claimId, boolean ok, String msg) {
        ServerPlayNetworking.send(player,
                new ClaimMemberActionResponsePacket(claimId, ok, msg));
    }
}