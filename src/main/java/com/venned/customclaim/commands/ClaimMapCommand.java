package com.venned.customclaim.commands;

import com.venned.customclaim.packet.ClaimMapOpenPacket;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class ClaimMapCommand {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(
                        Commands.literal("claimmap")
                                .requires(ctx -> Permissions.check(ctx, "customclaim.claimmap"))
                                .executes(ctx -> {
                                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                                        ctx.getSource().sendSystemMessage(
                                                Component.literal("§cOnly players can use this command."));
                                        return 0;
                                    }
                                    // Tell the client to open the screen
                                    ServerPlayNetworking.send(player, new ClaimMapOpenPacket());
                                    return 1;
                                })
                )
        );
    }
}