package com.venned.customclaim.handler;

import com.griefdefender.api.GriefDefender;
import com.griefdefender.api.claim.Claim;
import com.griefdefender.api.claim.ClaimResult;
import com.griefdefender.api.claim.ClaimTypes;
import com.griefdefender.api.data.PlayerData;
import com.griefdefender.internal.util.NMSUtil;
import com.griefdefender.lib.flowpowered.math.vector.Vector3i;
import com.griefdefender.util.ForgeUtil;
import com.venned.customclaim.packet.ClaimChunkRequestPacket;
import com.venned.customclaim.packet.ClaimChunkResponsePacket;
import com.venned.customclaim.packet.ClaimChunkResponsePacket.ChunkResult;
import com.venned.customclaim.packet.ClaimChunkResponsePacket.ResultType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

/**
 * Handles chunk claim requests from the map UI.
 *
 * ───────────────────────────────────────────────────────────────────────────
 *  FIX DEL DUPE (importante):
 *
 *  GriefDefender calcula los bloques restantes en vivo:
 *      remaining = initial + accrued + bonus
 *                  − Σ(area de cada claim cuyo data.requiresClaimBlocks() == true)
 *
 *  Es decir, GD ya descuenta el área del claim AUTOMÁTICAMENTE al crearlo y la
 *  devuelve sola al borrarlo. Por eso NO se debe tocar 'accrued' a mano.
 *
 *  Antes este handler usaba requireClaimBlocks(false) (el claim no contaba para
 *  GD) y luego restaba accrued manualmente. Eso, combinado con el reembolso
 *  manual del DeleteClaimRequestHandler, producía bloques duplicados.
 *
 *  Ahora: requireClaimBlocks(true) y CERO manipulación manual de accrued.
 *  GD cobra al crear y rechaza si no alcanza. El rollback simplemente borra el
 *  claim (GD devuelve el área solo).
 * ───────────────────────────────────────────────────────────────────────────
 */
public class ClaimChunkRequestHandler {

    private static final int MAX_CHUNKS_PER_REQUEST = 64;

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(
                ClaimChunkRequestPacket.TYPE,
                (packet, ctx) -> {
                    ServerPlayer player = ctx.player();
                    ctx.server().execute(() -> handle(player, packet));
                }
        );
    }

    private static void handle(ServerPlayer player, ClaimChunkRequestPacket packet) {
        UUID worldUUID = ForgeUtil.getWorldUniqueId(player.level());
        int minY = NMSUtil.getInstance().getWorldMinHeight(player.level());
        int maxY = NMSUtil.getInstance().getWorldMaxHeight(player.level());

        List<ClaimChunkRequestPacket.ChunkPos> chunks = new ArrayList<>(packet.chunks());
        if (chunks.isEmpty()) {
            ServerPlayNetworking.send(player, new ClaimChunkResponsePacket(List.of()));
            return;
        }
        if (chunks.size() > MAX_CHUNKS_PER_REQUEST) {
            chunks = chunks.subList(0, MAX_CHUNKS_PER_REQUEST);
        }


        int totalBlocksNeeded = chunks.size() * 256;
        PlayerData pd = GriefDefender.getCore().getPlayerData(worldUUID, player.getUUID());
        if (pd != null) {
            int remaining = pd.getRemainingClaimBlocks();
            if (remaining < totalBlocksNeeded) {
                player.sendSystemMessage(Component.literal(
                        "§cNot enough claim blocks. You need §f" + totalBlocksNeeded
                                + " §cbut only have §f" + remaining + "§c available."
                ));
                List<ChunkResult> denied = chunks.stream()
                        .map(c -> new ChunkResult(c.x(), c.z(), ResultType.MAX_EXCEEDED, ""))
                        .toList();
                ServerPlayNetworking.send(player, new ClaimChunkResponsePacket(denied));
                return;
            }
        }


        List<List<ClaimChunkRequestPacket.ChunkPos>> groups = groupConnected(chunks);

        List<ChunkResult> results = new ArrayList<>();

        for (List<ClaimChunkRequestPacket.ChunkPos> group : groups) {


            List<Rect> rects = decomposeToRects(group);

            List<long[]> claimedCoords = new ArrayList<>();
            boolean groupFailed = false;
            ResultType failType = ResultType.ERROR;
            String failOwner = "";

            for (Rect rect : rects) {
                int x1 = rect.minX * 16, z1 = rect.minZ * 16;
                int x2 = rect.maxX * 16 + 15, z2 = rect.maxZ * 16 + 15;

                Optional<? extends Claim> existing = GriefDefender.getCore()
                        .getClaimManager(worldUUID)
                        .getWorldClaims()
                        .stream()
                        .filter(c -> overlaps(c, x1, z1, x2, z2))
                        .findFirst();

                if (existing.isPresent()) {
                    Claim c = existing.get();
                    if (player.getUUID().equals(c.getOwnerUniqueId())) {
                        failType = ResultType.ALREADY_YOURS;
                        failOwner = player.getName().getString();
                    } else {
                        failType = ResultType.OVERLAPPING;
                        failOwner = c.getOwnerName() != null ? c.getOwnerName() : "unknown";
                    }
                    groupFailed = true;
                    break;
                }


                ClaimResult cr = GriefDefender.getRegistry()
                        .createBuilder(Claim.Builder.class)
                        .source(player)
                        .bounds(new Vector3i(x1, minY, z1), new Vector3i(x2, maxY, z2))
                        .owner(player.getUUID())
                        .type(ClaimTypes.BASIC)
                        .cuboid(false)
                        .requireClaimBlocks(true)
                        .resizable(true)
                        .parent(null)
                        .world(worldUUID)
                        .build();

                if (cr.successful()) {

                    claimedCoords.add(new long[]{x1, z1, x2, z2});

                } else {
                    failType = switch (cr.getResultType()) {
                        case ABOVE_MAX_LEVEL       -> ResultType.MAX_EXCEEDED;
                        case CLAIM_EVENT_CANCELLED -> ResultType.CANCELLED;
                        default                    -> ResultType.ERROR;
                    };
                    failOwner = cr.getResultType().name();
                    groupFailed = true;

                    player.sendSystemMessage(Component.literal(
                            "§cCould not create claim: §f" + cr.getResultType().name()
                                    + "§c. Try a simpler shape or check your claim blocks."
                    ));
                    break;
                }
            }

            // ── 5. Rollback if any rect in the group failed ───────────────────
            if (groupFailed) {
                for (long[] coords : claimedCoords) {
                    int rx1 = (int) coords[0], rz1 = (int) coords[1], rx2 = (int) coords[2], rz2 = (int) coords[3];
                    GriefDefender.getCore()
                            .getClaimManager(worldUUID)
                            .getWorldClaims()
                            .stream()
                            .filter(c -> player.getUUID().equals(c.getOwnerUniqueId())
                                    && c.getLesserBoundaryCorner().getX() == rx1
                                    && c.getLesserBoundaryCorner().getZ() == rz1
                                    && c.getGreaterBoundaryCorner().getX() == rx2
                                    && c.getGreaterBoundaryCorner().getZ() == rz2)
                            .findFirst()
                            .ifPresent(toDelete -> {
                                try {

                                    GriefDefender.getCore()
                                            .getClaimManager(worldUUID)
                                            .deleteClaim(toDelete, false);
                                } catch (Exception ignored) {
                                    System.err.println("[CustomClaim] Error during rollback: " + ignored.getMessage());
                                }
                            });
                }

                ResultType ft = failType;
                String fo = failOwner;
                group.forEach(c -> results.add(new ChunkResult(c.x(), c.z(), ft, fo)));
            } else {

                Set<Long> groupKeys = new HashSet<>();
                group.forEach(c -> groupKeys.add(chunkKey(c.x(), c.z())));

                for (Rect rect : rects) {
                    for (int cx = rect.minX; cx <= rect.maxX; cx++) {
                        for (int cz = rect.minZ; cz <= rect.maxZ; cz++) {
                            long k = chunkKey(cx, cz);
                            if (groupKeys.contains(k)) {
                                results.add(new ChunkResult(cx, cz, ResultType.SUCCESS,
                                        player.getName().getString()));
                            }
                        }
                    }
                }
            }
        }

        ServerPlayNetworking.send(player, new ClaimChunkResponsePacket(results));
    }


    private static List<Rect> decomposeToRects(List<ClaimChunkRequestPacket.ChunkPos> chunks) {
        Set<Long> chunkSet = new HashSet<>();
        for (var c : chunks) chunkSet.add(chunkKey(c.x(), c.z()));

        Map<Integer, List<Integer>> rowMap = new TreeMap<>();
        for (var c : chunks) rowMap.computeIfAbsent(c.z(), k -> new ArrayList<>()).add(c.x());
        rowMap.values().forEach(Collections::sort);

        List<Rect> strips = new ArrayList<>();
        for (var entry : rowMap.entrySet()) {
            int z = entry.getKey();
            List<Integer> xs = entry.getValue();
            int start = xs.get(0), prev = start;
            for (int i = 1; i < xs.size(); i++) {
                int cur = xs.get(i);
                if (cur != prev + 1) {
                    strips.add(new Rect(start, z, prev, z));
                    start = cur;
                }
                prev = cur;
            }
            strips.add(new Rect(start, z, prev, z));
        }

        return mergeVertical(strips);
    }

    private static List<Rect> mergeVertical(List<Rect> rects) {
        boolean merged = true;
        while (merged) {
            merged = false;
            outer:
            for (int i = 0; i < rects.size(); i++) {
                Rect a = rects.get(i);
                for (int j = i + 1; j < rects.size(); j++) {
                    Rect b = rects.get(j);
                    if (a.minX == b.minX && a.maxX == b.maxX
                            && (a.maxZ + 1 == b.minZ || b.maxZ + 1 == a.minZ)) {
                        rects.remove(j);
                        rects.remove(i);
                        rects.add(new Rect(a.minX, Math.min(a.minZ, b.minZ),
                                a.maxX, Math.max(a.maxZ, b.maxZ)));
                        merged = true;
                        break outer;
                    }
                }
            }
        }
        return rects;
    }


    private static List<List<ClaimChunkRequestPacket.ChunkPos>> groupConnected(
            List<ClaimChunkRequestPacket.ChunkPos> chunks) {

        Map<Long, ClaimChunkRequestPacket.ChunkPos> map = new HashMap<>();
        for (var c : chunks) map.put(chunkKey(c.x(), c.z()), c);

        Set<Long> visited = new HashSet<>();
        List<List<ClaimChunkRequestPacket.ChunkPos>> groups = new ArrayList<>();
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

        for (var start : chunks) {
            long sk = chunkKey(start.x(), start.z());
            if (visited.contains(sk)) continue;
            List<ClaimChunkRequestPacket.ChunkPos> group = new ArrayList<>();
            Queue<ClaimChunkRequestPacket.ChunkPos> queue = new LinkedList<>();
            queue.add(start);
            visited.add(sk);
            while (!queue.isEmpty()) {
                var cur = queue.poll();
                group.add(cur);
                for (int[] d : dirs) {
                    long nk = chunkKey(cur.x() + d[0], cur.z() + d[1]);
                    if (!visited.contains(nk) && map.containsKey(nk)) {
                        visited.add(nk);
                        queue.add(map.get(nk));
                    }
                }
            }
            groups.add(group);
        }
        return groups;
    }


    private static boolean overlaps(Claim c, int x1, int z1, int x2, int z2) {
        int cx1 = c.getLesserBoundaryCorner().getX(), cz1 = c.getLesserBoundaryCorner().getZ();
        int cx2 = c.getGreaterBoundaryCorner().getX(), cz2 = c.getGreaterBoundaryCorner().getZ();
        return x1 <= cx2 && x2 >= cx1 && z1 <= cz2 && z2 >= cz1;
    }

    private static long chunkKey(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    private static class Rect {
        final int minX, minZ, maxX, maxZ;
        Rect(int minX, int minZ, int maxX, int maxZ) {
            this.minX = minX; this.minZ = minZ; this.maxX = maxX; this.maxZ = maxZ;
        }
        @Override public String toString() {
            return "[" + minX + "," + minZ + " → " + maxX + "," + maxZ + "]";
        }
    }
}