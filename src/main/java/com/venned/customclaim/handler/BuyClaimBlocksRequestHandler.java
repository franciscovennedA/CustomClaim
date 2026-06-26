package com.venned.customclaim.handler;

import com.griefdefender.api.GriefDefender;
import com.griefdefender.api.data.PlayerData;
import com.venned.customclaim.packet.BuyClaimBlocksRequestPacket;
import com.venned.customclaim.packet.BuyClaimBlocksResponsePacket;
import com.venned.customclaim.utils.EconomyUtils;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class BuyClaimBlocksRequestHandler {

    private static final int PRICE_PER_BLOCK = 100;
    private static final int MAX_BUY_AMOUNT = 100_000;

    private BuyClaimBlocksRequestHandler() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(
                BuyClaimBlocksRequestPacket.TYPE,
                (packet, context) -> context.server().execute(() -> handle(context.player(), packet))
        );
    }

    private static void handle(ServerPlayer player, BuyClaimBlocksRequestPacket packet) {
        int amount = packet.amount();

        if (amount <= 0) {
            send(player, false, "Invalid quantity.", amount, 0, 0);
            return;
        }

        if (amount > MAX_BUY_AMOUNT) {
            send(player, false, "Too high amount.", amount, 0, 0);
            return;
        }

        int totalPrice = amount * PRICE_PER_BLOCK;

        EconomyResult economy = chargePlayer(player, totalPrice);
        if (!economy.success()) {
            send(player, false, economy.message(), amount, totalPrice, 0);
            return;
        }


        PlayerData data = GriefDefender.getCore().getPlayerData(
                GriefDefender.getCore().getWorldUniqueId(player.level()),
                player.getUUID()
        );

        if (data == null) {
            send(player, false, "Your PlayerData could not be loaded.", amount, totalPrice, 0);
            return;
        }

        int newBonus = data.getBonusClaimBlocks() + amount;

        data.setBonusClaimBlocks(newBonus).whenComplete((result, ex) -> {
            player.server.execute(() -> {
                if (ex != null) {
                    send(player, false, "Error adding ClaimBlocks.", amount, totalPrice, 0);
                    return;
                }

                if (result == null || !result.successful()) {
                    send(player, false, "GriefDefend I reject the purchase", amount, totalPrice, 0);
                    return;
                }

                int remaining = data.getRemainingClaimBlocks();
                int total = data.getMaxClaimableBlocks();

                ServerPlayNetworking.send(player, new BuyClaimBlocksResponsePacket(
                        true,
                        "Purchase made correctly.",
                        amount,
                        PRICE_PER_BLOCK,
                        totalPrice,
                        remaining,
                        total
                ));
            });
        });
    }

    private static void send(ServerPlayer player, boolean success, String message, int amount, int totalPrice, int total) {
        ServerPlayNetworking.send(player, new BuyClaimBlocksResponsePacket(
                success,
                message,
                amount,
                PRICE_PER_BLOCK,
                totalPrice,
                0,
                total
        ));
    }

    private static EconomyResult chargePlayer(ServerPlayer player, int totalPrice) {
        try {
            if (!EconomyUtils.hasMoney(player, totalPrice)) {
                double balance = EconomyUtils.getMoney(player);
                return new EconomyResult(
                        false,
                        "Not enough money. Need $" + totalPrice + ", you have $" + (int) balance + "."
                );
            }

            EconomyUtils.takeMoney(player, totalPrice);

            System.out.println("[CustomClaim] Charged $" + totalPrice
                    + " from " + player.getName().getString());

            return new EconomyResult(true, "OK");
        } catch (Exception e) {
            e.printStackTrace();
            return new EconomyResult(false, "Economy error. Try again later.");
        }
    }


    private record EconomyResult(boolean success, String message) {}
}
