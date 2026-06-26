package com.venned.customclaim.handler;

import com.griefdefender.api.GriefDefender;
import com.griefdefender.api.data.PlayerData;
import com.griefdefender.util.ForgeUtil;
import com.venned.customclaim.packet.ClaimBlocksRequestPacket;
import com.venned.customclaim.packet.ClaimBlocksResponsePacket;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public class ClaimBlocksRequestHandler {

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(
                ClaimBlocksRequestPacket.TYPE,
                (packet, ctx) -> {
                    ServerPlayer player = ctx.player();
                    ctx.server().execute(() -> handle(player));
                }
        );
    }

    private static void handle(ServerPlayer player) {
        UUID worldUUID = ForgeUtil.getWorldUniqueId(player.level());
        PlayerData pd = GriefDefender.getCore().getPlayerData(worldUUID, player.getUUID());

        int remaining = 0;
        int total = 0;
        int accrued = 0;
        int initial = 0;
        int bonus = 0;

        if (pd != null) {
            accrued = pd.getAccruedClaimBlocks();
            initial = pd.getInitialClaimBlocks();
            bonus = pd.getBonusClaimBlocks();

            remaining = pd.getRemainingClaimBlocks();
            total = accrued + initial + bonus;

       }

        ServerPlayNetworking.send(player, new ClaimBlocksResponsePacket(remaining, total));
    }
}