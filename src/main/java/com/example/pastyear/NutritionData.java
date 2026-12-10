package com.example.pastyear;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * 玩家五维营养存档：fruit / vegetable / grain / protein / dairy。
 */
public class NutritionData extends SavedData {
    public static final int FRUIT = 0;
    public static final int VEGETABLE = 1;
    public static final int GRAIN = 2;
    public static final int PROTEIN = 3;
    public static final int DAIRY = 4;
    public static final int COUNT = 5;

    public static final Codec<NutritionData> CODEC = Codec.STRING.xmap(NutritionData::parse, NutritionData::serialize);

    public static final SavedDataType<NutritionData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(PastyearMod.MODID, "nutrition"),
            NutritionData::new,
            CODEC);

    private final Map<UUID, double[]> values = new HashMap<>();
    private final Map<UUID, Long> lastDay = new HashMap<>();
    private final Map<UUID, Long> lastRotHalfDay = new HashMap<>();

    public static NutritionData get(net.minecraft.server.level.ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(TYPE);
    }

    public double[] get(UUID player) {
        return values.computeIfAbsent(player, u -> initialValues());
    }

    /** 玩家最近一次已结算的新鲜度半日序号，-1 表示尚未初始化。 */
    public long getRotHalfDay(UUID player) {
        return lastRotHalfDay.getOrDefault(player, -1L);
    }

    public void setRotHalfDay(UUID player, long halfDay) {
        lastRotHalfDay.put(player, halfDay);
        setDirty();
    }

    /** 新玩家初始营养：五项各 50。 */
    private static double[] initialValues() {
        double[] v = new double[COUNT];
        java.util.Arrays.fill(v, 50.0);
        return v;
    }

    public void add(UUID player, int[] gains, float factor) {
        double[] v = get(player);
        double max = PastyearConfig.NUTRI_MAX.get();
        for (int i = 0; i < COUNT; i++) {
            if (gains[i] > 0) {
                v[i] = Math.min(max, v[i] + gains[i] * factor);
            }
        }
        setDirty();
    }

    /** 每个游戏日衰减一次，返回是否发生了衰减。 */
    public boolean decay(UUID player, long currentDay) {
        Long last = lastDay.get(player);
        if (last == null) {
            // 老存档兼容：未曾初始化过的全零数据补为 50
            double[] initial = get(player);
            boolean allZero = true;
            for (double value : initial) {
                if (value != 0.0) {
                    allZero = false;
                    break;
                }
            }
            if (allZero) {
                java.util.Arrays.fill(initial, 50.0);
            }
            lastDay.put(player, currentDay);
            setDirty();
            return false;
        }
        long days = currentDay - last;
        if (days <= 0) {
            return false;
        }
        double[] v = get(player);
        double amount = PastyearConfig.NUTRI_DECAY_PER_DAY.get() * Math.min(days, 30L);
        for (int i = 0; i < COUNT; i++) {
            v[i] = Math.max(0.0, v[i] - amount);
        }
        lastDay.put(player, currentDay);
        setDirty();
        return true;
    }

    /** 0 普通，1 均衡，2 轻度失衡，3 严重营养不良。 */
    public int tier(UUID player) {
        double[] v = get(player);
        double buff = PastyearConfig.NUTRI_BUFF_THRESHOLD.get();
        double unbalanced = PastyearConfig.NUTRI_UNBALANCED_THRESHOLD.get();
        double critical = PastyearConfig.NUTRI_CRITICAL_THRESHOLD.get();

        boolean anyCritical = false;
        boolean anyUnbalanced = false;
        boolean allBuff = true;
        for (double value : v) {
            if (value < critical) {
                anyCritical = true;
            }
            if (value < unbalanced) {
                anyUnbalanced = true;
            }
            if (value < buff) {
                allBuff = false;
            }
        }
        if (anyCritical) {
            return 3;
        }
        if (allBuff) {
            return 1;
        }
        if (anyUnbalanced) {
            return 2;
        }
        return 0;
    }

    private String serialize() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<UUID, double[]> e : values.entrySet()) {
            double[] v = e.getValue();
            sb.append(e.getKey()).append('|').append(lastDay.getOrDefault(e.getKey(), 0L)).append('|')
                    .append(lastRotHalfDay.getOrDefault(e.getKey(), -1L)).append('|')
                    .append(round(v[0])).append(',').append(round(v[1])).append(',')
                    .append(round(v[2])).append(',').append(round(v[3])).append(',')
                    .append(round(v[4])).append(';');
        }
        return sb.toString();
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static NutritionData parse(String text) {
        NutritionData data = new NutritionData();
        if (text == null || text.isBlank()) {
            return data;
        }
        for (String entry : text.split(";")) {
            if (entry.isBlank()) {
                continue;
            }
            String[] parts = entry.split("\\|");
            if (parts.length != 4 && parts.length != 3) {
                continue;
            }
            try {
                UUID id = UUID.fromString(parts[0]);
                long day = Long.parseLong(parts[1]);
                long rotHalfDay = parts.length == 4 ? Long.parseLong(parts[2]) : -1L;
                String[] nums = parts[parts.length - 1].split(",");
                if (nums.length != COUNT) {
                    continue;
                }
                double[] v = new double[COUNT];
                boolean allZero = true;
                for (int i = 0; i < COUNT; i++) {
                    v[i] = Math.max(0.0, Double.parseDouble(nums[i]));
                    if (v[i] != 0.0) {
                        allZero = false;
                    }
                }
                if (allZero) {
                    java.util.Arrays.fill(v, 50.0);
                }
                data.values.put(id, v);
                data.lastDay.put(id, day);
                data.lastRotHalfDay.put(id, rotHalfDay);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return data;
    }
}
