package com.example.pastyear;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * 客户端请求同步营养数据。
 */
public record NutritionRequestPayload() implements CustomPacketPayload {
    public static final Type<NutritionRequestPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PastyearMod.MODID, "nutrition_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, NutritionRequestPayload> STREAM_CODEC =
            StreamCodec.unit(new NutritionRequestPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
