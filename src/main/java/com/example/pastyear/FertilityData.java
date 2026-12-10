package com.example.pastyear;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * 耕地肥力存档数据：N/P/K 各 0~100，按方块坐标保存。
 * 为便于持久化，使用字符串编码（"x,y,z,n,p,k;..."）。
 */
public class FertilityData extends SavedData {
    public static final int DEFAULT = 50;

    public static final Codec<FertilityData> CODEC = Codec.STRING.xmap(FertilityData::parse, FertilityData::serialize);

    public static final SavedDataType<FertilityData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(PastyearMod.MODID, "fertility"),
            FertilityData::new,
            CODEC);

    private final Map<BlockPos, int[]> values = new HashMap<>();

    public static FertilityData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public int[] get(BlockPos pos) {
        return values.computeIfAbsent(pos.immutable(), p -> new int[]{DEFAULT, DEFAULT, DEFAULT});
    }

    public void add(BlockPos pos, int n, int p, int k) {
        int[] f = get(pos);
        f[0] = clamp(f[0] + n);
        f[1] = clamp(f[1] + p);
        f[2] = clamp(f[2] + k);
        setDirty();
    }

    public boolean isLow(BlockPos pos) {
        int[] f = get(pos);
        return f[0] < 15 || f[1] < 15 || f[2] < 15;
    }

    public void remove(BlockPos pos) {
        if (values.remove(pos) != null) {
            setDirty();
        }
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }

    private String serialize() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<BlockPos, int[]> e : values.entrySet()) {
            BlockPos pos = e.getKey();
            int[] f = e.getValue();
            sb.append(pos.getX()).append(',').append(pos.getY()).append(',').append(pos.getZ())
                    .append(':').append(f[0]).append(',').append(f[1]).append(',').append(f[2]).append(';');
        }
        return sb.toString();
    }

    private static FertilityData parse(String text) {
        FertilityData data = new FertilityData();
        if (text == null || text.isBlank()) {
            return data;
        }
        for (String entry : text.split(";")) {
            if (entry.isBlank()) {
                continue;
            }
            String[] parts = entry.split(":");
            if (parts.length != 2) {
                continue;
            }
            String[] xyz = parts[0].split(",");
            String[] npk = parts[1].split(",");
            if (xyz.length != 3 || npk.length != 3) {
                continue;
            }
            try {
                BlockPos pos = new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
                data.values.put(pos, new int[]{
                        clamp(Integer.parseInt(npk[0])),
                        clamp(Integer.parseInt(npk[1])),
                        clamp(Integer.parseInt(npk[2]))
                });
            } catch (NumberFormatException ignored) {
            }
        }
        return data;
    }
}
