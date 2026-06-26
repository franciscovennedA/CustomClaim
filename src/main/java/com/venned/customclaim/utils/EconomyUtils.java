package com.venned.customclaim.utils;

import eu.pb4.common.economy.api.CommonEconomy;
import eu.pb4.common.economy.api.EconomyAccount;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

public class EconomyUtils {


    public static ResourceLocation DOLLARS_ID = ResourceLocation.fromNamespaceAndPath("pokehub-economy", "dollars");

    public static boolean hasMoney(Player player, double amount) {
        EconomyAccount account = CommonEconomy.getAccount((ServerPlayer) player, DOLLARS_ID);
        assert account != null;

        int balance = Math.toIntExact(account.balance());
        return balance >= amount;
    }



    public static Double getMoney(Player player){
        EconomyAccount account = CommonEconomy.getAccount((ServerPlayer) player, DOLLARS_ID);
        assert account != null;

        return (double) Math.toIntExact(account.balance());
    }


    public static void takeMoney(Player player, double amount){
        EconomyAccount account = CommonEconomy.getAccount((ServerPlayer) player, DOLLARS_ID);
        assert account != null;

        int balance = Math.toIntExact(account.balance());
        account.setBalance((long) (balance - amount));


    }




}