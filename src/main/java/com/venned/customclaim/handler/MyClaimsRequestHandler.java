// handler/MyClaimsRequestHandler.java
package com.venned.customclaim.handler;

import com.griefdefender.api.GriefDefender;
import com.griefdefender.api.claim.Claim;
import com.griefdefender.util.ForgeUtil;
import com.venned.customclaim.packet.ClaimMapResponsePacket;
import com.venned.customclaim.packet.MyClaimsRequestPacket;
import com.venned.customclaim.packet.MyClaimsResponsePacket;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class MyClaimsRequestHandler {
    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(
                MyClaimsRequestPacket.TYPE,
                (packet, ctx) -> {
                    ServerPlayer player = ctx.player();
                    ctx.server().execute(() -> {
                        UUID worldUUID = ForgeUtil.getWorldUniqueId(player.level());
                        Collection<? extends Claim> all =
                                GriefDefender.getCore().getClaimManager(worldUUID).getWorldClaims();

                        List<ClaimMapResponsePacket.ClaimEntry> entries = new ArrayList<>();
                        UUID playerUUID = player.getUUID();

                        for (Claim claim : all) {
                            if (!playerUUID.equals(claim.getOwnerUniqueId())) continue;
                            entries.add(new ClaimMapResponsePacket.ClaimEntry(
                                    playerUUID,
                                    claim.getUniqueId(),
                                    claim.getOwnerName() != null ? claim.getOwnerName() : player.getName().getString(),
                                    claim.getDisplayName() != null ? claim.getDisplayName() : "Basic",
                                    claim.getLesserBoundaryCorner().getX(),
                                    claim.getLesserBoundaryCorner().getZ(),
                                    claim.getGreaterBoundaryCorner().getX(),
                                    claim.getGreaterBoundaryCorner().getZ()
                            ));
                        }
                        ServerPlayNetworking.send(player, new MyClaimsResponsePacket(entries));
                    });
                }
        );
    }
}