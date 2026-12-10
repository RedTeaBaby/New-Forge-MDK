package com.example.pastyear;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 网络负载注册。
 */
public final class PastyearNetwork {
    private PastyearNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToServer(NutritionRequestPayload.TYPE, NutritionRequestPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        NutritionData data = NutritionData.get(player.level().getServer().overworld());
                        double[] values = data.get(player.getUUID());
                        StringBuilder builder = new StringBuilder();
                        for (int i = 0; i < NutritionData.COUNT; i++) {
                            builder.append(values[i]).append(',');
                        }
                        builder.append(data.tier(player.getUUID()));
                        PacketDistributor.sendToPlayer(player, new NutritionSyncPayload(builder.toString()));
                    }
                }));

        registrar.playToClient(NutritionSyncPayload.TYPE, NutritionSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientNutrition.apply(payload.data())));

        registrar.playToServer(TempRequestPayload.TYPE, TempRequestPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        BodyTempData data = BodyTempData.get(player.level().getServer().overworld());
                        float body = data.get(player.getUUID());
                        boolean immune = player.hasEffect(TempEffects.IMMUNE);
                        TempNetwork.sendTo(player, body, immune);
                    }
                }));

        registrar.playToClient(TempSyncPayload.TYPE, TempSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientBodyTemp.apply(payload.data())));

        registrar.playToServer(CalendarOpenPayload.TYPE, CalendarOpenPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        AdvancementHelper.grant(player, "root", "open_calendar");
                    }
                }));
    }
}
