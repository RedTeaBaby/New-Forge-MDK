package com.example.pastyear;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * 玩家体温存档（°C）。默认 36.5℃（人体核心温度）。
 */
public class BodyTempData extends SavedData {
    public static final Codec<BodyTempData> CODEC =
            Codec.STRING.xmap(BodyTempData::parse, BodyTempData::serialize);

    public static final SavedDataType<BodyTempData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(PastyearMod.MODID, "body_temp"),
            BodyTempData::new,
            CODEC);

    /** 默认体温（人体核心温度）。 */
    public static final float DEFAULT_TEMP = 36.5F;

    private final Map<UUID, Float> temps = new HashMap<>();

    public static BodyTempData get(net.minecraft.server.level.ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(TYPE);
    }

    public float get(UUID player) {
        return temps.getOrDefault(player, DEFAULT_TEMP);
    }

    public void set(UUID player, float value) {
        temps.put(player, value);
        setDirty();
    }

    private String serialize() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<UUID, Float> e : temps.entrySet()) {
            sb.append(e.getKey()).append('=').append(Math.round(e.getValue() * 10.0) / 10.0).append(';');
        }
        return sb.toString();
    }

    private static BodyTempData parse(String text) {
        BodyTempData data = new BodyTempData();
        if (text == null || text.isBlank()) {
            return data;
        }
        for (String entry : text.split(";")) {
            if (entry.isBlank()) {
                continue;
            }
            String[] parts = entry.split("=");
            if (parts.length != 2) {
                continue;
            }
            try {
                data.temps.put(UUID.fromString(parts[0]), Float.parseFloat(parts[1]));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return data;
    }
}
