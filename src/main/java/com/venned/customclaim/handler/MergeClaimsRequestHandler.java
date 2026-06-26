package com.venned.customclaim.handler;

import com.griefdefender.api.GriefDefender;
import com.griefdefender.api.claim.Claim;
import com.griefdefender.api.claim.ClaimResult;
import com.griefdefender.util.ForgeUtil;
import com.venned.customclaim.packet.MergeClaimsRequestPacket;
import com.venned.customclaim.packet.MergeClaimsResponsePacket;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

public class MergeClaimsRequestHandler {

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(
                MergeClaimsRequestPacket.TYPE,
                (packet, ctx) -> {
                    ServerPlayer player = ctx.player();
                    ctx.server().execute(() -> handle(player, packet));
                }
        );
    }

    private static void handle(ServerPlayer player, MergeClaimsRequestPacket packet) {
        UUID worldUUID = ForgeUtil.getWorldUniqueId(player.level());
        var claimManager = GriefDefender.getCore().getClaimManager(worldUUID);
        Collection<? extends Claim> worldClaims = claimManager.getWorldClaims();

        List<MergeClaimsRequestPacket.Point> points = packet.points();
        if (points == null || points.size() < 2) {
            sendFail(player, "Select at least 2 claims to merge.");
            return;
        }


        List<Claim> claims = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        for (MergeClaimsRequestPacket.Point p : points) {
            Claim found = findClaimAt(worldClaims, p.x(), p.z());
            if (found == null) {
                sendFail(player, "One of the claims no longer exists.");
                return;
            }

            if (seen.add(found.getUniqueId())) {
                claims.add(found);
            }
        }

        if (claims.size() < 2) {
            sendFail(player, "Select two different claims. The ones you selected are the same claim.");
            return;
        }


        boolean isAdmin = player.hasPermissions(4);
        for (Claim c : claims) {
            if (!player.getUUID().equals(c.getOwnerUniqueId()) && !isAdmin) {
                sendFail(player, "You do not own all the selected claims.");
                return;
            }
        }


        Set<Long> allChunks = new LinkedHashSet<>();
        for (Claim c : claims) allChunks.addAll(getClaimChunks(c));
        if (allChunks.isEmpty()) {
            sendFail(player, "There are no chunks to merge.");
            return;
        }


        if (!isRectangular(allChunks)) {
            sendFail(player, "The claims do not form a rectangle. They can only be combined if together they form a perfect rectangle.");
            return;
        }


        int minCX = Integer.MAX_VALUE, maxCX = Integer.MIN_VALUE;
        int minCZ = Integer.MAX_VALUE, maxCZ = Integer.MIN_VALUE;
        for (long k : allChunks) {
            int cx = keyX(k), cz = keyZ(k);
            minCX = Math.min(minCX, cx); maxCX = Math.max(maxCX, cx);
            minCZ = Math.min(minCZ, cz); maxCZ = Math.max(maxCZ, cz);
        }
        int newX1 = minCX * 16, newZ1 = minCZ * 16;
        int newX2 = maxCX * 16 + 15, newZ2 = maxCZ * 16 + 15;


        Set<UUID> mergingIds = new HashSet<>();
        for (Claim c : claims) mergingIds.add(c.getUniqueId());
        for (Claim c : worldClaims) {
            if (mergingIds.contains(c.getUniqueId())) continue;
            if (overlaps(c, newX1, newZ1, newX2, newZ2)) {
                sendFail(player, "The area to be joined overlaps with another's claim.");
                return;
            }
        }


        Claim keep = claims.get(0);
        int y1 = keep.getLesserBoundaryCorner().getY();
        int y2 = keep.getGreaterBoundaryCorner().getY();

        for (int i = 1; i < claims.size(); i++) {
            try {
                claimManager.deleteClaim(claims.get(i), false);
            } catch (Exception e) {
                sendFail(player, "Error: " + e.getMessage());
                return;
            }
        }

        ClaimResult res;
        try {
            res = keep.resize(newX1, newX2, y1, y2, newZ1, newZ2);
        } catch (Exception e) {
            sendFail(player, "Error: " + e.getMessage());
            return;
        }

        if (res.successful()) {
            player.sendSystemMessage(Component.literal("§aClaims Merged Success."));
            ServerPlayNetworking.send(player, new MergeClaimsResponsePacket(true, "Claims Merged Success."));
        } else {
            String reason = res.getResultType() != null ? res.getResultType().name() : "unknow";
            sendFail(player, "Fail Merged: " + reason);
        }
    }

    private static void sendFail(ServerPlayer player, String msg) {
        player.sendSystemMessage(Component.literal("§c" + msg));
        ServerPlayNetworking.send(player, new MergeClaimsResponsePacket(false, msg));
    }



    private static Claim findClaimAt(Collection<? extends Claim> claims, int x, int z) {
        for (Claim c : claims) {
            if (overlaps(c, x, z, x, z)) return c;
        }
        return null;
    }

    private static Set<Long> getClaimChunks(Claim claim) {
        int minCX = Math.floorDiv(claim.getLesserBoundaryCorner().getX(), 16);
        int minCZ = Math.floorDiv(claim.getLesserBoundaryCorner().getZ(), 16);
        int maxCX = Math.floorDiv(claim.getGreaterBoundaryCorner().getX(), 16);
        int maxCZ = Math.floorDiv(claim.getGreaterBoundaryCorner().getZ(), 16);
        Set<Long> chunks = new LinkedHashSet<>();
        for (int cx = minCX; cx <= maxCX; cx++)
            for (int cz = minCZ; cz <= maxCZ; cz++)
                chunks.add(chunkKey(cx, cz));
        return chunks;
    }

    private static boolean isRectangular(Set<Long> keys) {
        if (keys.isEmpty()) return true;
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (long k : keys) {
            int cx = keyX(k), cz = keyZ(k);
            minX = Math.min(minX, cx); maxX = Math.max(maxX, cx);
            minZ = Math.min(minZ, cz); maxZ = Math.max(maxZ, cz);
        }
        if (keys.size() != (maxX - minX + 1) * (maxZ - minZ + 1)) return false;
        for (int cx = minX; cx <= maxX; cx++)
            for (int cz = minZ; cz <= maxZ; cz++)
                if (!keys.contains(chunkKey(cx, cz))) return false;
        return true;
    }

    private static boolean overlaps(Claim c, int x1, int z1, int x2, int z2) {
        int cx1 = c.getLesserBoundaryCorner().getX(), cz1 = c.getLesserBoundaryCorner().getZ();
        int cx2 = c.getGreaterBoundaryCorner().getX(), cz2 = c.getGreaterBoundaryCorner().getZ();
        return x1 <= cx2 && x2 >= cx1 && z1 <= cz2 && z2 >= cz1;
    }

    private static long chunkKey(int cx, int cz) { return ((long) cx << 32) | (cz & 0xFFFFFFFFL); }
    private static int keyX(long k) { return (int) (k >> 32); }
    private static int keyZ(long k) { return (int) k; }
}