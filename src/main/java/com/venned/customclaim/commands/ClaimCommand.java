package com.venned.customclaim.commands;

import com.griefdefender.api.claim.ClaimResult;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.venned.customclaim.Main;
import com.venned.customclaim.utils.ClaimUtils;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import static net.minecraft.commands.Commands.literal;


public class ClaimCommand {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(
                        literal("zclaim")
                                .requires(ctx -> Permissions.check(ctx, "customclaim.claim"))

                                .executes(ctx -> {
                                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                                        ctx.getSource().sendSystemMessage(Component.literal("§cOnly players can use this command."));
                                        return 0;
                                    }
                                    return executeClaim(player, 10);
                                })

                                .then(
                                        Commands.argument("radius", IntegerArgumentType.integer(1, 100))
                                                .executes(ctx -> {
                                                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                                                        ctx.getSource().sendSystemMessage(Component.literal("§cOnly players can use this command."));
                                                        return 0;
                                                    }
                                                    int radius = IntegerArgumentType.getInteger(ctx, "radius");
                                                    return executeClaim(player, radius);
                                                })
                                )



                                .then(literal("reload")
                                        .executes(ctx -> {

                                            Main.instance.config.load();

                                            ctx.getSource().sendSystemMessage(Component.literal("Reload Success"));

                                            return 1;
                                        }))
                )
        );
    }

    private static int executeClaim(ServerPlayer player, int radius) {
        player.sendSystemMessage(Component.literal("§7Creating claim with radius §e" + radius + "§7..."));

        ClaimResult result = ClaimUtils.claimRadius(player, radius);

        if (result.successful()) {
            player.sendSystemMessage(Component.literal(
                    "§a✔ Claim created successfully. " +
                            "§7Area: §e" + (radius * 2 + 1) + "x" + (radius * 2 + 1) + " §7blocks."
            ));
            return 1;
        }

        String reason = switch (result.getResultType()) {
            case OVERLAPPING_CLAIM         -> "§cA claim already exists in that area.";
            case CLAIM_EVENT_CANCELLED     -> "§cClaim creation was cancelled by a plugin.";
            case INSUFFICIENT_CLAIM_BLOCKS -> "§cYou don't have enough claim blocks.";
            case BELOW_MIN_SIZE_X          -> "§cThe area is too small.";
            case ABOVE_MAX_LEVEL           -> "§cThe area exceeds the maximum allowed size.";
            default -> "§cFailed to create claim: §7" + result.getResultType().name();
        };

        player.sendSystemMessage(Component.literal(reason));
        return 0;
    }
}