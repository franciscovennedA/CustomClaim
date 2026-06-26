package com.venned.customclaim.utils;

import com.griefdefender.api.GriefDefender;
import com.griefdefender.api.claim.Claim;
import com.griefdefender.api.claim.ClaimResult;
import com.griefdefender.api.claim.ClaimResultType;
import com.griefdefender.api.claim.ClaimTypes;
import com.griefdefender.internal.util.NMSUtil;
import com.griefdefender.lib.flowpowered.math.vector.Vector3i;
import com.griefdefender.util.ForgeUtil;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public class ClaimUtils {

    public static ClaimResult claimRadius(ServerPlayer player, int radius) {
        int px = player.getBlockX();
        int pz = player.getBlockZ();

        int minY = NMSUtil.getInstance().getWorldMinHeight(player.level());
        int maxY = NMSUtil.getInstance().getWorldMaxHeight(player.level());

        Vector3i lesser  = new Vector3i(px - radius, minY, pz - radius);
        Vector3i greater = new Vector3i(px + radius, maxY, pz + radius);

        UUID worldUUID = ForgeUtil.getWorldUniqueId(player.level());

        return GriefDefender.getRegistry()
                .createBuilder(Claim.Builder.class)
                .source(player)
                .bounds(lesser, greater)
                .owner(player.getUUID())
                .type(ClaimTypes.BASIC)
                .cuboid(false)
                .requireClaimBlocks(false)
                .resizable(true)
                .parent(null)
                .world(worldUUID)
                .build();
    }
}