package com.venned.customclaim.handler;

import com.griefdefender.api.GriefDefender;
import com.griefdefender.api.claim.Claim;
import com.griefdefender.util.ForgeUtil;
import com.venned.customclaim.packet.ClaimMapRequestPacket;
import com.venned.customclaim.packet.ClaimMapResponsePacket;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

/**
 * Registered on the SERVER side.
 *
 * Listens for {@link ClaimMapRequestPacket}, queries GriefDefender,
 * and sends back a {@link ClaimMapResponsePacket}.
 */
public class ClaimMapRequestHandler {

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(
                ClaimMapRequestPacket.TYPE,
                (packet, ctx) -> {
                    ServerPlayer player = ctx.player();


                    ctx.server().execute(() -> {
                        UUID worldUUID = ForgeUtil.getWorldUniqueId(player.level());

                        Collection<? extends Claim> all =
                                GriefDefender.getCore()
                                        .getClaimManager(worldUUID)
                                        .getWorldClaims();

                        int radiusBlocks = packet.radiusChunks() * 16;
                        int centerX = packet.chunkX() * 16 + 8;
                        int centerZ = packet.chunkZ() * 16 + 8;

                        List<ClaimMapResponsePacket.ClaimEntry> entries = new ArrayList<>();

                        for (Claim claim : all) {
                            int x1 = claim.getLesserBoundaryCorner().getX();
                            int z1 = claim.getLesserBoundaryCorner().getZ();
                            int x2 = claim.getGreaterBoundaryCorner().getX();
                            int z2 = claim.getGreaterBoundaryCorner().getZ();

                            // Closest point on AABB to the request center
                            int cx = Math.max(x1, Math.min(centerX, x2));
                            int cz = Math.max(z1, Math.min(centerZ, z2));
                            double dist = Math.sqrt(Math.pow(centerX - cx, 2.0) + Math.pow(centerZ - cz, 2.0));

                            if (dist <= radiusBlocks) {
                                UUID   ownerUUID = claim.getOwnerUniqueId() != null
                                        ? claim.getOwnerUniqueId()
                                        : new UUID(0, 0);
                                String ownerName = claim.getOwnerName() != null
                                        ? claim.getOwnerName()
                                        : "Wilderness";
                                String type =       claim.getDisplayName() != null ? claim.getDisplayName() : "Basic";

                                entries.add(new ClaimMapResponsePacket.ClaimEntry(
                                        ownerUUID, claim.getUniqueId(),  ownerName, type,
                                        x1, z1, x2, z2
                                ));
                            }
                        }

                        // Reply to that specific player only
                        ServerPlayNetworking.send(player,
                                new ClaimMapResponsePacket(entries));
                    });
                }
        );
    }
}