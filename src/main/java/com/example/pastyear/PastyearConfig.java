package com.example.pastyear;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 年岁变迁全局配置（pastyear-common.toml）。
 */
public final class PastyearConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // 功能开关
    public static final ModConfigSpec.BooleanValue ENABLE_SEASON = BUILDER
            .comment("是否启用四季候历系统")
            .define("enable_season", true);
    public static final ModConfigSpec.BooleanValue ENABLE_FERTILITY = BUILDER
            .comment("是否启用耕地 N/P/K 肥力系统")
            .define("enable_fertility", true);
    public static final ModConfigSpec.BooleanValue ENABLE_NUTRITION = BUILDER
            .comment("是否启用五维营养系统")
            .define("enable_nutrition", true);
    public static final ModConfigSpec.BooleanValue ENABLE_FOOD_ROT = BUILDER
            .comment("是否启用食物新鲜度腐烂")
            .define("enable_food_rot", true);
    public static final ModConfigSpec.BooleanValue ENABLE_BODY_TEMP = BUILDER
            .comment("是否启用玩家体温系统")
            .define("enable_body_temp", true);

    // 历法
    public static final ModConfigSpec.IntValue DAY_TICKS = BUILDER
            .comment("一个游戏日的刻数")
            .defineInRange("day_ticks", 24000, 2400, 240000);
    public static final ModConfigSpec.IntValue HOU_DAYS = BUILDER
            .comment("一候包含的游戏日数（每季共 18 天：3 候 × 6 天）")
            .defineInRange("hou_days", 6, 1, 30);
    public static final ModConfigSpec.IntValue SEASON_HOU = BUILDER
            .comment("一季包含的候数（每季共 18 天：3 候 × 6 天）")
            .defineInRange("season_hou", 3, 1, 12);
    public static final ModConfigSpec.IntValue YEAR_SEASON = BUILDER
            .comment("一年包含的季节数")
            .defineInRange("year_season", 4, 1, 8);

    // 营养
    public static final ModConfigSpec.IntValue NUTRI_MAX = BUILDER
            .comment("单项营养上限")
            .defineInRange("nutri_max", 100, 10, 1000);
    public static final ModConfigSpec.DoubleValue NUTRI_DECAY_PER_DAY = BUILDER
            .comment("每个游戏日每项营养的衰减量")
            .defineInRange("nutri_decay_per_day", 2.5, 0.0, 100.0);
    public static final ModConfigSpec.IntValue NUTRI_BUFF_THRESHOLD = BUILDER
            .comment("均衡 buff 阈值（五项均需达到）")
            .defineInRange("nutri_buff_threshold", 60, 0, 1000);
    public static final ModConfigSpec.IntValue NUTRI_UNBALANCED_THRESHOLD = BUILDER
            .comment("轻度失衡阈值")
            .defineInRange("nutri_unbalanced_threshold", 30, 0, 1000);
    public static final ModConfigSpec.IntValue NUTRI_CRITICAL_THRESHOLD = BUILDER
            .comment("严重营养不良阈值")
            .defineInRange("nutri_critical_threshold", 10, 0, 1000);

    // 腐烂
    /** 每次日出/日落结算时新鲜度的衰减量。 */
    public static final ModConfigSpec.IntValue ROT_SETTLEMENT_AMOUNT = BUILDER
            .comment("每次日出/日落结算时新鲜度的衰减量")
            .defineInRange("rot_settlement_amount", 9, 1, 100);

    // 体温
    public static final ModConfigSpec.DoubleValue BODY_TEMP_RATE = BUILDER
            .comment("体温每 tick 向环境温度移动的最大值（℃）")
            .defineInRange("body_temp_rate", 0.01, 0.001, 0.5);

    // 环境冷热源（主动升降温途径）
    public static final ModConfigSpec.BooleanValue ENABLE_ENV_TEMP_SOURCES = BUILDER
            .comment("是否启用环境冷热源（火升温下限 / 水与雨降温上限）")
            .define("enable_env_temp_sources", true);
    public static final ModConfigSpec.DoubleValue ENV_RATE_MULTIPLIER = BUILDER
            .comment("冷热源激活时体温变化速率倍率（方案A）")
            .defineInRange("env_rate_multiplier", 3.0, 1.0, 10.0);
    public static final ModConfigSpec.BooleanValue ENABLE_WET_RESIDUAL = BUILDER
            .comment("离开雨后湿身残留降温（约 10 秒）")
            .define("enable_wet_residual", true);
    public static final ModConfigSpec.DoubleValue DAY_NIGHT_TEMP_DIFF = BUILDER
            .comment("日间与夜间的环境温差（℃），白天 +一半、夜晚 −一半")
            .defineInRange("day_night_temp_diff", 2.0, 0.0, 10.0);
    public static final ModConfigSpec.BooleanValue ENABLE_FOOD_TEMP = BUILDER
            .comment("是否启用体温食物（冰棒降温 / 热可可回暖，仅这两个物品）")
            .define("enable_food_temp", true);

    // 天气
    public static final ModConfigSpec.BooleanValue ENABLE_SEASON_WEATHER = BUILDER
            .comment("是否启用季节化天气（雨/雪按季节+群系温度判定，冬季积雪、夏季融雪）")
            .define("enable_season_weather", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private PastyearConfig() {
    }
}
