package com.example.pastyear;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * 服务端 -> 客户端：玩家体温同步，格式为 "bodyTemp,immune"。
 */
public record TempSyncPayload(String data) implements CustomPacketPayload {
    public static final Type<TempSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PastyearMod.MODID, "temp_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TempSyncPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, TempSyncPayload::data, TempSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
