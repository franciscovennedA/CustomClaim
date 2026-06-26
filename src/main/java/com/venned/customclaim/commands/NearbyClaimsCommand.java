package com.venned.customclaim.commands;

import com.griefdefender.api.GriefDefender;
import com.griefdefender.api.claim.Claim;
import com.griefdefender.util.ForgeUtil;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.UUID;

public class NearbyClaimsCommand {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(
                        Commands.literal("zclaims")
                                .requires(ctx -> Permissions.check(ctx, "customclaim.checkclaims"))


                                .executes(ctx -> {
                                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                                        ctx.getSource().sendSystemMessage(
                                                Component.literal("§cOnly players can use this command."));
                                        return 0;
                                    }
                                    return ejecutarCheck(player, 50);
                                })


                                .then(
                                        Commands.argument("radius", IntegerArgumentType.integer(1, 200))
                                                .executes(ctx -> {
                                                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                                                        ctx.getSource().sendSystemMessage(
                                                                Component.literal("§cOnly players can use this command."));
                                                        return 0;
                                                    }
                                                    int radius = IntegerArgumentType.getInteger(ctx, "radius");
                                                    return ejecutarCheck(player, radius);
                                                })
                                )
                )
        );
    }

    private static int ejecutarCheck(ServerPlayer player, int radius) {
        int px = player.getBlockX();
        int py = player.getBlockY();
        int pz = player.getBlockZ();

        UUID worldUUID = ForgeUtil.getWorldUniqueId(player.level());


        Collection<? extends Claim> allClaims =
                GriefDefender.getCore().getClaimManager(worldUUID).getWorldClaims();


        long count = allClaims.stream()
                .filter(claim -> isNearby(claim, px, pz, radius))
                .count();

        if (count == 0) {
            player.sendSystemMessage(Component.literal(
                    "§7No claims found within §e" + radius + " §7blocks of your position."));
            return 1;
        }

        player.sendSystemMessage(Component.literal(
                "§6§l--- Nearby Claims (radius: §e" + radius + "§6§l) ---"));

        int shown = 0;
        for (Claim claim : allClaims) {
            if (!isNearby(claim, px, pz, radius)) continue;

            String ownerName = claim.getOwnerName() != null ? claim.getOwnerName() : "Wilderness";
            String claimType = claim.getType().getName().toUpperCase();

            int x1 = claim.getLesserBoundaryCorner().getX();
            int z1 = claim.getLesserBoundaryCorner().getZ();
            int x2 = claim.getGreaterBoundaryCorner().getX();
            int z2 = claim.getGreaterBoundaryCorner().getZ();

            int sizeX = Math.abs(x2 - x1) + 1;
            int sizeZ = Math.abs(z2 - z1) + 1;

            int cx = (x1 + x2) / 2;
            int cz = (z1 + z2) / 2;
            int dist = (int) Math.sqrt(Math.pow(px - cx, 2) + Math.pow(pz - cz, 2));

            player.sendSystemMessage(Component.literal(
                    "§7• §e" + ownerName +
                            " §7[§b" + claimType + "§7]" +
                            " §7Size: §a" + sizeX + "x" + sizeZ +
                            " §7| Center: §f(" + cx + ", " + cz + ")" +
                            " §7| Dist: §d~" + dist + "m"
            ));

            if (++shown >= 10) {
                player.sendSystemMessage(Component.literal(
                        "§7... and §e" + (count - shown) + " §7more. Use a smaller radius to narrow results."));
                break;
            }
        }

        player.sendSystemMessage(Component.literal(
                "§6§lTotal: §e" + count + " §6§lclaim(s) found."));
        return 1;
    }


    private static boolean isNearby(Claim claim, int px, int pz, int radius) {
        int x1 = claim.getLesserBoundaryCorner().getX();
        int z1 = claim.getLesserBoundaryCorner().getZ();
        int x2 = claim.getGreaterBoundaryCorner().getX();
        int z2 = claim.getGreaterBoundaryCorner().getZ();

        // Closest point on the AABB to the player
        int closestX = Math.max(x1, Math.min(px, x2));
        int closestZ = Math.max(z1, Math.min(pz, z2));

        double dist = Math.sqrt(Math.pow(px - closestX, 2) + Math.pow(pz - closestZ, 2));
        return dist <= radius;
    }
}