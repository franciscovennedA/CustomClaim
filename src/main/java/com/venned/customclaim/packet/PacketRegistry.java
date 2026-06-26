package com.venned.customclaim.packet;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class PacketRegistry {

    private PacketRegistry() {}

    /** Call this in your SERVER ModInitializer (Main.onInitialize). */
    public static void registerServer() {
        // C2S — client sends this to request claim data
        PayloadTypeRegistry.playC2S().register(
                ClaimMapRequestPacket.TYPE,
                ClaimMapRequestPacket.CODEC
        );


        PayloadTypeRegistry.playC2S().register(MyClaimsRequestPacket.TYPE,  MyClaimsRequestPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(MyClaimsResponsePacket.TYPE, MyClaimsResponsePacket.CODEC);


        PayloadTypeRegistry.playC2S().register(ClaimChunkRequestPacket.TYPE,  ClaimChunkRequestPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(DeleteClaimRequestPacket.TYPE,   DeleteClaimRequestPacket.CODEC);  // ← nuevo

        PayloadTypeRegistry.playC2S().register(ClaimMembersRequestPacket.TYPE, ClaimMembersRequestPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(ClaimMemberActionPacket.TYPE, ClaimMemberActionPacket.CODEC);



        PayloadTypeRegistry.playC2S().register(ClaimBlocksRequestPacket.TYPE, ClaimBlocksRequestPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(ClaimBlocksResponsePacket.TYPE, ClaimBlocksResponsePacket.CODEC);

        PayloadTypeRegistry.playC2S().register(BuyClaimBlocksRequestPacket.TYPE, BuyClaimBlocksRequestPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(BuyClaimBlocksResponsePacket.TYPE, BuyClaimBlocksResponsePacket.CODEC);
        PayloadTypeRegistry.playC2S().register(ClaimBlockPriceRequestPacket.TYPE, ClaimBlockPriceRequestPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(ClaimBlockPriceResponsePacket.TYPE, ClaimBlockPriceResponsePacket.CODEC);

        PayloadTypeRegistry.playC2S().register(MergeClaimsRequestPacket.TYPE,  MergeClaimsRequestPacket.CODEC);   // ← nuevo
        PayloadTypeRegistry.playS2C().register(MergeClaimsResponsePacket.TYPE, MergeClaimsResponsePacket.CODEC);  // ← nuevo


        PayloadTypeRegistry.playS2C().register(
                ClaimMapOpenPacket.TYPE,
                ClaimMapOpenPacket.CODEC
        );
        PayloadTypeRegistry.playS2C().register(
                ClaimMapResponsePacket.TYPE,
                ClaimMapResponsePacket.CODEC
        );
        PayloadTypeRegistry.playS2C().register(ClaimChunkResponsePacket.TYPE, ClaimChunkResponsePacket.CODEC);
        PayloadTypeRegistry.playS2C().register(DeleteClaimResponsePacket.TYPE,  DeleteClaimResponsePacket.CODEC); // ← nuevo
        PayloadTypeRegistry.playS2C().register(ClaimMemberActionResponsePacket.TYPE, ClaimMemberActionResponsePacket.CODEC);
        PayloadTypeRegistry.playS2C().register(ClaimMembersResponsePacket.TYPE, ClaimMembersResponsePacket.CODEC);

    }
}