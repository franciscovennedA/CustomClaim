package com.venned.customclaim.handler;

import com.venned.customclaim.Main;
import com.venned.customclaim.packet.ClaimBlockPriceRequestPacket;
import com.venned.customclaim.packet.ClaimBlockPriceResponsePacket;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ClaimBlockPriceRequestHandler {

    private ClaimBlockPriceRequestHandler() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(
                ClaimBlockPriceRequestPacket.TYPE,
                (packet, context) -> context.server().execute(() -> {
                    int price = getClaimBlockPrice();
                    ServerPlayNetworking.send(context.player(), new ClaimBlockPriceResponsePacket(price));
                })
        );
    }

    public static int getClaimBlockPrice() {
        return Math.max(0, Main.instance.config.getInt("claim-block-price", 100));
    }
}
