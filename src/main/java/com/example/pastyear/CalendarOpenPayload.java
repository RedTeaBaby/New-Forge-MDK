package com.example.pastyear;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * 客户端打开时节日历时通知服务端（用于授予 root 进度）。
 */
public record CalendarOpenPayload() implements CustomPacketPayload {
    public static final Type<CalendarOpenPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(PastyearMod.MODID, "calendar_open"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CalendarOpenPayload> STREAM_CODEC =
            StreamCodec.unit(new CalendarOpenPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
