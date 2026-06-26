package com.venned.customclaim.handler;

import com.griefdefender.GDPlayerData;
import com.griefdefender.GriefDefenderPlugin;
import com.griefdefender.api.GriefDefender;
import com.griefdefender.api.claim.Claim;
import com.griefdefender.api.claim.ClaimResult;
import com.griefdefender.claim.GDClaim;
import com.griefdefender.claim.GDClaimManager;
import com.griefdefender.event.GDCauseStackManager;
import com.griefdefender.event.GDRemoveClaimEvent;
import com.griefdefender.permission.GDPermissionUser;
import com.griefdefender.util.ForgeUtil;
import com.venned.customclaim.packet.DeleteClaimRequestPacket;
import com.venned.customclaim.packet.DeleteClaimResponsePacket;
import com.venned.customclaim.packet.DeleteClaimResponsePacket.ChunkDeleteResult;
import com.venned.customclaim.packet.DeleteClaimResponsePacket.DeleteResultType;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;


public class DeleteClaimRequestHandler {

    private static final String PERM_DELETE_OWN   = "customclaim.delete.own";
    private static final String PERM_DELETE_ADMIN = "customclaim.delete.admin";
    private static final int MAX_CHUNKS_PER_REQUEST = 64;

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(
                DeleteClaimRequestPacket.TYPE,
                (packet, ctx) -> {
                    ServerPlayer player = ctx.player();
                    ctx.server().execute(() -> handle(player, packet));
                }
        );
    }

    private static void handle(ServerPlayer player, DeleteClaimRequestPacket packet) {

        boolean canDeleteOwn = Permissions.check(player, PERM_DELETE_OWN);
        boolean canDeleteAdmin = Permissions.check(player, PERM_DELETE_ADMIN);

        if (!canDeleteOwn && !canDeleteAdmin) {
            player.sendSystemMessage(Component.literal("§cYou don't have permission to delete claims."));
            return;
        }

        UUID worldUUID = ForgeUtil.getWorldUniqueId(player.level());
        var claimManager = GriefDefender.getCore().getClaimManager(worldUUID);
        Collection<? extends Claim> worldClaims = claimManager.getWorldClaims();

        List<DeleteClaimRequestPacket.ChunkPos> chunks = packet.chunks();
        if (chunks.size() > MAX_CHUNKS_PER_REQUEST) {
            chunks = chunks.subList(0, MAX_CHUNKS_PER_REQUEST);
        }

        List<ChunkDeleteResult> results = new ArrayList<>();
        Map<Claim, Set<Long>> deleteByClaim = new LinkedHashMap<>();

        for (DeleteClaimRequestPacket.ChunkPos pos : chunks) {
            Claim claim = findClaim(worldClaims, pos.x(), pos.z());

            if (claim == null) {
                results.add(new ChunkDeleteResult(pos.x(), pos.z(), DeleteResultType.NO_CLAIM, ""));
                continue;
            }

            boolean isOwner = player.getUUID().equals(claim.getOwnerUniqueId());

            if (!isOwner && !canDeleteAdmin) {
                String ownerName = claim.getOwnerName() != null ? claim.getOwnerName() : "unknown";
                results.add(new ChunkDeleteResult(pos.x(), pos.z(), DeleteResultType.NOT_YOUR_CLAIM, ownerName));
                continue;
            }

            deleteByClaim.computeIfAbsent(claim, c -> new LinkedHashSet<>())
                    .add(chunkKey(pos.x(), pos.z()));
        }

        for (Map.Entry<Claim, Set<Long>> entry : deleteByClaim.entrySet()) {
            Claim claim = entry.getKey();
            Set<Long> toDelete = entry.getValue();

            Set<Long> remaining = getClaimChunks(claim);
            remaining.removeAll(toDelete);

            if (!remaining.isEmpty() && !isRectangular(remaining)) {
                player.sendSystemMessage(Component.literal(
                        "§cYou cannot unclaim that selection because the claim would cease to be a rectangle/cuboid."));
                for (long key : toDelete) {
                    results.add(new ChunkDeleteResult(keyX(key), keyZ(key), DeleteResultType.ERROR, "Would split claim"));
                }
                continue;
            }

            try {
                ClaimResult result = null;

                if (remaining.isEmpty()) {

                    abandonClaim(player, claim);

                    for (long key : toDelete) {
                        results.add(new ChunkDeleteResult(keyX(key), keyZ(key),
                                DeleteResultType.DELETED, player.getName().getString()));
                    }
                } else {

                    Rect rect = getRectangleBounds(remaining);

                    int newX1 = rect.minCX() * 16;
                    int newZ1 = rect.minCZ() * 16;
                    int newX2 = rect.maxCX() * 16 + 15;
                    int newZ2 = rect.maxCZ() * 16 + 15;

                    int y1 = claim.getLesserBoundaryCorner().getY();
                    int y2 = claim.getGreaterBoundaryCorner().getY();

                    int blocksBefore = calculateBlocksCost(
                            claim.getLesserBoundaryCorner().getX(),
                            claim.getLesserBoundaryCorner().getZ(),
                            claim.getGreaterBoundaryCorner().getX(),
                            claim.getGreaterBoundaryCorner().getZ()
                    );

                    result = claim.resize(newX1, newX2, y1, y2, newZ1, newZ2);

                    if (result != null && result.successful()) {
                        // GD ya refleja el área menor en remaining. Solo modo economía
                        // necesita devolución de dinero proporcional.
                        int blocksAfter = calculateBlocksCost(newX1, newZ1, newX2, newZ2);
                        int blocksReturned = blocksBefore - blocksAfter;
                        if (blocksReturned > 0) {
                            refundEconomyOnly(player, claim, blocksReturned);
                        }
                    }

                    for (long key : toDelete) {
                        results.add(new ChunkDeleteResult(
                                keyX(key),
                                keyZ(key),
                                result != null && result.successful() ? DeleteResultType.DELETED : DeleteResultType.ERROR,
                                result != null && result.successful()
                                        ? player.getName().getString()
                                        : (result != null ? result.getResultType().name() : "Unknown error")
                        ));
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                for (long key : toDelete) {
                    results.add(new ChunkDeleteResult(keyX(key), keyZ(key), DeleteResultType.ERROR, e.getMessage()));
                }
            }
        }

        long deleted  = results.stream().filter(r -> r.result() == DeleteResultType.DELETED).count();
        long notYours = results.stream().filter(r -> r.result() == DeleteResultType.NOT_YOUR_CLAIM).count();
        long noClaim  = results.stream().filter(r -> r.result() == DeleteResultType.NO_CLAIM).count();

        if (deleted > 0)  player.sendSystemMessage(Component.literal("§a✔ Unclaimed §f" + deleted + " §achunk(s)."));
        if (notYours > 0) player.sendSystemMessage(Component.literal("§c✘ §f" + notYours + " §cchunk(s) belong to another player."));
        if (noClaim > 0)  player.sendSystemMessage(Component.literal("§7ℹ §f" + noClaim + " §7chunk(s) had no claim."));

        ServerPlayNetworking.send(player, new DeleteClaimResponsePacket(results));
    }

    private static void abandonClaim(ServerPlayer player, Claim claim) {

        GDClaim gdClaim = (GDClaim) claim;
        UUID ownerId = gdClaim.getOwnerUniqueId();
        GDPermissionUser user = GriefDefenderPlugin.getOrCreateUser(ownerId);


        int claimBlocks = gdClaim.getClaimBlocks();

        GDCauseStackManager.getInstance().pushCause(player);
        GDRemoveClaimEvent.Abandon event = new GDRemoveClaimEvent.Abandon(gdClaim);
        GriefDefender.getEventManager().post(event);
        GDCauseStackManager.getInstance().popCause();

        if (event.cancelled()) {
            player.sendSystemMessage(Component.literal("§cThe claim removal was cancelled by the server."));
            throw new IllegalStateException("Abandon cancelled by event");
        }

        GDPlayerData playerData = user != null ? user.getInternalPlayerData() : null;
        if (playerData == null) {
            return;
        }

        GDClaimManager gdManager = GriefDefenderPlugin.getInstance().dataStore
                .getClaimWorldManager(ForgeUtil.getWorldUniqueId(gdClaim.getWorld()));

        playerData.useRestoreSchematic = event.isRestoring();

        GDCauseStackManager.getInstance().pushCause(player);
        ClaimResult claimResult = gdManager.deleteClaimInternal(gdClaim, false);
        GDCauseStackManager.getInstance().popCause();

        playerData.useRestoreSchematic = false;

        if (!claimResult.successful()) {
            return;
        }


        playerData.onClaimDelete();
        playerData.revertClaimVisual(gdClaim);


        if (!gdClaim.isAdminClaim() && claimBlocks > 0
                && GriefDefenderPlugin.getInstance().isEconomyModeEnabled()) {
            double economyRefund = claimBlocks * 100;
            GriefDefenderPlugin.getInstance().getVaultProvider().depositPlayer(player, economyRefund);
        }
    }

    private static void refundEconomyOnly(ServerPlayer player, Claim claim, int blocksReturned) {
        GDClaim gdClaim = (GDClaim) claim;
        if (gdClaim.isAdminClaim() || blocksReturned <= 0) return;

        if (GriefDefenderPlugin.getInstance().isEconomyModeEnabled()) {
            double economyRefund = blocksReturned * 100;
            GriefDefenderPlugin.getInstance().getVaultProvider().depositPlayer(player, economyRefund);
        }

    }

    private static int calculateBlocksCost(int x1, int z1, int x2, int z2) {
        int width = Math.abs(x2 - x1) + 1;
        int length = Math.abs(z2 - z1) + 1;
        return width * length;
    }

    private static long chunkKey(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
    }

    private record Rect(int minCX, int minCZ, int maxCX, int maxCZ) {}

    private static Claim findClaim(Collection<? extends Claim> claims, int cx, int cz) {
        int x1 = cx * 16, z1 = cz * 16;
        int x2 = x1 + 15, z2 = z1 + 15;
        return claims.stream().filter(c -> overlaps(c, x1, z1, x2, z2)).findFirst().orElse(null);
    }

    private static Set<Long> getClaimChunks(Claim claim) {
        int minCX = Math.floorDiv(claim.getLesserBoundaryCorner().getX(), 16);
        int minCZ = Math.floorDiv(claim.getLesserBoundaryCorner().getZ(), 16);
        int maxCX = Math.floorDiv(claim.getGreaterBoundaryCorner().getX(), 16);
        int maxCZ = Math.floorDiv(claim.getGreaterBoundaryCorner().getZ(), 16);

        Set<Long> chunks = new LinkedHashSet<>();
        for (int cx = minCX; cx <= maxCX; cx++) {
            for (int cz = minCZ; cz <= maxCZ; cz++) {
                chunks.add(chunkKey(cx, cz));
            }
        }
        return chunks;
    }

    private static Rect getRectangleBounds(Set<Long> keys) {
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;

        for (long k : keys) {
            int cx = keyX(k);
            int cz = keyZ(k);
            minX = Math.min(minX, cx);
            maxX = Math.max(maxX, cx);
            minZ = Math.min(minZ, cz);
            maxZ = Math.max(maxZ, cz);
        }

        return new Rect(minX, minZ, maxX, maxZ);
    }

    private static int keyX(long key) {
        return (int) (key >> 32);
    }

    private static int keyZ(long key) {
        return (int) key;
    }

    private static boolean isRectangular(Set<Long> keys) {
        if (keys.isEmpty()) return true;

        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;

        for (long k : keys) {
            int cx = (int) (k >> 32);
            int cz = (int) k;
            minX = Math.min(minX, cx);
            maxX = Math.max(maxX, cx);
            minZ = Math.min(minZ, cz);
            maxZ = Math.max(maxZ, cz);
        }

        int expected = (maxX - minX + 1) * (maxZ - minZ + 1);
        if (keys.size() != expected) return false;

        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                if (!keys.contains(chunkKey(cx, cz))) return false;
            }
        }

        return true;
    }

    private static boolean overlaps(Claim c, int x1, int z1, int x2, int z2) {
        int cx1 = c.getLesserBoundaryCorner().getX();
        int cz1 = c.getLesserBoundaryCorner().getZ();
        int cx2 = c.getGreaterBoundaryCorner().getX();
        int cz2 = c.getGreaterBoundaryCorner().getZ();
        return x1 <= cx2 && x2 >= cx1 && z1 <= cz2 && z2 >= cz1;
    }
}