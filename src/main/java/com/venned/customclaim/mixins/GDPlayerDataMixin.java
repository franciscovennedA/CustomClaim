package com.venned.customclaim.mixins;

import com.griefdefender.GDPlayerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GDPlayerData.class)
public class GDPlayerDataMixin {

    @Inject(
            method = "setAccruedClaimBlocksSync(I)Z",
            at = @At("HEAD"),
            remap = false
    )
    private void onSetAccruedClaimBlocksSync(int amount,CallbackInfoReturnable<Boolean> cir) {
        GDPlayerData playerData = (GDPlayerData) (Object) this;
        int currentAmount = playerData.getAccruedClaimBlocks();
        int difference = amount - currentAmount;

    }

    @Inject(
            method = "getAccruedClaimBlocks",
            at = @At("HEAD"),
            remap = false
    )
    private void onGetAccruedClaimBlocks(CallbackInfoReturnable<Integer> cir) {
        long time = System.currentTimeMillis();
        if (time % 10000 < 100) { // ~cada 10 seg
            GDPlayerData playerData = (GDPlayerData) (Object) this;
            System.out.println("[ACCRUED-GET] Player: " + playerData.playerID +
                    " | Amount: " + playerData.getAccruedClaimBlocks());
        }
    }

    @Inject(
            method = "setAccruedClaimBlocksSync(IZ)Z",
            at = @At("HEAD"),
            remap = false
    )
    private void onSetAccruedClaimBlocksSyncWithCheckMax(int amount, boolean checkMax, CallbackInfoReturnable<Boolean> cir) {
        GDPlayerData playerData = (GDPlayerData) (Object) this;
        int currentAmount = playerData.getAccruedClaimBlocks();
        int difference = amount - currentAmount;

    }

    @Inject(
            method = "setBonusClaimBlocksSync(I)Z",
            at = @At("HEAD"),
            remap = false
    )
    private void onSetBonusClaimBlocksSync(int amount, CallbackInfoReturnable<Boolean> cir) {
        GDPlayerData playerData = (GDPlayerData) (Object) this;
        int currentAmount = playerData.getBonusClaimBlocks();
        int difference = amount - currentAmount;

    }
}