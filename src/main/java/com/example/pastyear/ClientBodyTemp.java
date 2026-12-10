package com.example.pastyear;

/**
 * 客户端体温缓存（由 TempSyncPayload 更新）。
 */
public final class ClientBodyTemp {
    private static volatile float bodyTemp = BodyTempData.DEFAULT_TEMP;
    private static volatile boolean immune;

    private ClientBodyTemp() {
    }

    public static void apply(String data) {
        String[] parts = data.split(",");
        if (parts.length != 2) {
            return;
        }
        try {
            bodyTemp = Float.parseFloat(parts[0]);
            immune = "1".equals(parts[1]);
        } catch (NumberFormatException ignored) {
        }
    }

    public static float bodyTemp() {
        return bodyTemp;
    }

    public static boolean immune() {
        return immune;
    }
}
