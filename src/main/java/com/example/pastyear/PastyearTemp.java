package com.example.pastyear;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * 体温核心工具类：环境温度查询、舒适区间与极端档位判定。
 * <p>
 * 极端档位（0/40℃）用于温度计颤抖与溢出表现，与 TempHandler 的效果档位（5/35℃）相互独立。
 * 环境温度由 {@link SeasonClock#temperature} 计算（含季节偏移、昼夜温差、暖群系冬季钳底）。
 */
public final class PastyearTemp {
    private PastyearTemp() {
    }

    /**
     * 冷热效果档位阈值（℃）：全模组唯一来源，TempHandler 判定、客户端 vignette、
     * 温度计渐变停靠点与食物钳位一律引用此处，避免字面量散落造成边界不一致。
     * <p>
     * 冷档按体温闭区间向下取（≤），热档一档按体温开区间向上取（>），
     * 因此正好 5.0℃ / 35.0℃ 只算舒适、不触发寒意或燥热。
     */
    public static final float COLD_3 = -5.0F;
    public static final float COLD_2 = 0.0F;
    public static final float COLD_1 = 5.0F;
    public static final float HEAT_1 = 35.0F;
    public static final float HEAT_2 = 37.0F;
    public static final float HEAT_3 = 38.0F;

    /** 舒适温度区间（°C）：即寒冷一档到燥热一档之间。 */
    public static final float COMFORT_MIN = COLD_1;
    public static final float COMFORT_MAX = HEAT_1;

    /** 极端冷阈值（°C）。低于此值视为极端寒冷（触发温度计颤抖/溢出）。 */
    public static final float EXTREME_COLD = 0.0F;
    /** 极端热阈值（°C）。高于此值视为极端炎热（触发温度计颤抖/溢出）。 */
    public static final float EXTREME_HOT = 40.0F;

    /**
     * 计算玩家对某位置的环境温度（°C）。
     */
    public static float environmentTemperature(Level level, BlockPos pos) {
        return SeasonClock.temperature(level, pos);
    }

    /**
     * 体温是否处于极端寒冷（触发温度计颤抖/溢出）。
     */
    public static boolean isExtremeCold(float bodyTemp) {
        return bodyTemp < EXTREME_COLD;
    }

    /**
     * 体温是否处于极端炎热（触发温度计颤抖/溢出）。
     */
    public static boolean isExtremeHot(float bodyTemp) {
        return bodyTemp > EXTREME_HOT;
    }

    /**
     * 舒适区间判断。
     */
    public static boolean isComfort(float bodyTemp) {
        return bodyTemp >= COMFORT_MIN && bodyTemp <= COMFORT_MAX;
    }
}