package com.example.pastyear;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * 服务端 -> 客户端：营养五项数值与档位（逗号分隔）。
 */
public record NutritionSyncPayload(String data) implements CustomPacketPayload {
    public static final Type<NutritionSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PastyearMod.MODID, "nutrition_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NutritionSyncPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, NutritionSyncPayload::data, NutritionSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
