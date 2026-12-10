package com.example.pastyear;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * 客户端请求同步体温数据。
 */
public record TempRequestPayload() implements CustomPacketPayload {
    public static final Type<TempRequestPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PastyearMod.MODID, "temp_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TempRequestPayload> STREAM_CODEC =
            StreamCodec.unit(new TempRequestPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}