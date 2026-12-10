package com.example.pastyear;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 体温网络发送辅助。
 */
public final class TempNetwork {
    private TempNetwork() {
    }

    public static void sendTo(ServerPlayer player, float bodyTemp, boolean immune) {
        String data = bodyTemp + "," + (immune ? "1" : "0");
        PacketDistributor.sendToPlayer(player, new TempSyncPayload(data));
    }
}
