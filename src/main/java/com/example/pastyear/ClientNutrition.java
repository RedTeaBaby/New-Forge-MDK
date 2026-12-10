package com.example.pastyear;

/**
 * 客户端营养数据缓存。
 */
public final class ClientNutrition {
    private static final double[] VALUES = createInitial();
    private static int tier;

    private ClientNutrition() {
    }

    private static double[] createInitial() {
        double[] values = new double[NutritionData.COUNT];
        java.util.Arrays.fill(values, 50.0);
        return values;
    }

    public static void apply(String data) {
        String[] parts = data.split(",");
        if (parts.length != NutritionData.COUNT + 1) {
            return;
        }
        try {
            for (int i = 0; i < NutritionData.COUNT; i++) {
                VALUES[i] = Double.parseDouble(parts[i]);
            }
            tier = Integer.parseInt(parts[NutritionData.COUNT]);
        } catch (NumberFormatException ignored) {
        }
    }

    public static double value(int index) {
        return VALUES[index];
    }

    public static int tier() {
        return tier;
    }
}
