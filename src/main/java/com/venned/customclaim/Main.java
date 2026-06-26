package com.venned.customclaim;

import com.venned.customclaim.commands.ClaimCommand;
import com.venned.customclaim.commands.ClaimMapCommand;
import com.venned.customclaim.commands.NearbyClaimsCommand;
import com.venned.customclaim.config.ConfigLoader;
import com.venned.customclaim.config.YamlConfig;
import com.venned.customclaim.handler.*;
import com.venned.customclaim.packet.PacketRegistry;
import net.fabricmc.api.ModInitializer;

public class Main implements ModInitializer {

    public ConfigLoader configLoader;

    public static Main instance;
    public YamlConfig config;

    @Override
    public void onInitialize() {

        PacketRegistry.registerServer();

        instance = this;


        ClaimMapRequestHandler.register();
        ClaimChunkRequestHandler.register();
        DeleteClaimRequestHandler.register();

        MergeClaimsRequestHandler.register();

        ClaimMembersRequestHandler.register();
        ClaimMemberActionHandler.register();


        ClaimCommand.register();
        ClaimMapCommand.register();
        NearbyClaimsCommand.register();

        MyClaimsRequestHandler.register();

        ClaimBlocksRequestHandler.register();
        BuyClaimBlocksRequestHandler.register();

        configLoader = new ConfigLoader();
        configLoader.createConfigIfNotExists();

        config = new YamlConfig(configLoader.getConfigPath());
        config.load();


        ClaimBlockPriceRequestHandler.register();

    }

    public YamlConfig getConfig() {
        return config;
    }
}