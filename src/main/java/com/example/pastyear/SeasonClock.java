package com.example.pastyear;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * 季节/候历计算与作物季候判定。
 * 历法跟随主世界昼夜钟（/time set、/time add 会直接改变它）。
 */
public final class SeasonClock {
    public static final int SPRING = 0;
    public static final int SUMMER = 1;
    public static final int AUTUMN = 2;
    public static final int WINTER = 3;

    private SeasonClock() {
    }

    /** 主世界昼夜钟的累计刻数；/time 指令修改的正是它。 */
    public static long clockTicks(Level level) {
        Holder<WorldClock> clock = level.registryAccess()
                .lookupOrThrow(Registries.WORLD_CLOCK)
                .getOrThrow(WorldClocks.OVERWORLD);
        return level.clockManager().getInstance(clock).totalTicks();
    }

    /** 当前处于一年中的第几候（0..season_hou*year_season-1）。 */
    public static int totalHou(Level level) {
        long period = (long) PastyearConfig.HOU_DAYS.get() * PastyearConfig.DAY_TICKS.get();
        if (period <= 0) {
            return 0;
        }
        int yearHou = Math.max(1, PastyearConfig.SEASON_HOU.get() * PastyearConfig.YEAR_SEASON.get());
        return (int) ((clockTicks(level) / period) % yearHou);
    }

    public static int season(Level level) {
        return totalHou(level) / Math.max(1, PastyearConfig.SEASON_HOU.get());
    }

    public static int hou(Level level) {
        return totalHou(level) % Math.max(1, PastyearConfig.SEASON_HOU.get());
    }

    /** 一个游戏年的总天数 = 每候天数 × 每季候数 × 每年季数。 */
    public static long yearLengthDays() {
        return Math.max(1L, PastyearConfig.HOU_DAYS.get())
                * Math.max(1, PastyearConfig.SEASON_HOU.get())
                * Math.max(1, PastyearConfig.YEAR_SEASON.get());
    }

    /** 从世界起点算起的总游戏日数（向下取整，精确到天）。 */
    public static long totalDays(Level level) {
        return clockTicks(level) / Math.max(1, PastyearConfig.DAY_TICKS.get());
    }

    /** 当前所在年（从 1 开始）。 */
    public static long yearNumber(Level level) {
        return totalDays(level) / yearLengthDays() + 1;
    }

    /** 当年中的第几天（从 1 开始，精确到天）。 */
    public static long dayOfYear(Level level) {
        return totalDays(level) % yearLengthDays() + 1;
    }

    /** 当季中的第几天（从 1 开始）。 */
    public static long dayOfSeason(Level level) {
        long seasonDays = Math.max(1L, PastyearConfig.HOU_DAYS.get())
                * Math.max(1, PastyearConfig.SEASON_HOU.get());
        return totalDays(level) % seasonDays + 1;
    }

    /** 作物判定用的季节偏移（Minecraft 气候温标）。 */
    public static float seasonTempOffset(int season) {
        return switch (season) {
            case SUMMER -> 3.0F;
            case AUTUMN -> -1.0F;
            case WINTER -> -4.0F;
            default -> 0.0F;
        };
    }

    /** 显示用的季节偏移（现实摄氏度）。 */
    public static float seasonRealOffset(int season) {
        return switch (season) {
            case SUMMER -> 10.0F;
            case AUTUMN -> -2.0F;
            case WINTER -> -12.0F;
            default -> 2.0F;
        };
    }

    /** 作物判定用的气候温度（群系基础温度 + 季节偏移，Minecraft 温标）。 */
    public static float climateTemperature(Level level, BlockPos pos) {
        Biome biome = level.getBiome(pos).value();
        return biome.getBaseTemperature() + seasonTempOffset(season(level));
    }

    /** 显示用温度：把 Minecraft 气候温标换算成现实摄氏度。含昼夜温差（白天 +半差、夜晚 −半差）。 */
    public static float temperature(Level level, BlockPos pos) {
        Holder<Biome> holder = level.getBiome(pos);
        Biome biome = holder.value();
        int season = season(level);
        float temp = biome.getBaseTemperature() * 15.0F + 2.0F + seasonRealOffset(season);
        // 昼夜温差：固定时间维度（如末地）不做调整
        float diff = PastyearConfig.DAY_NIGHT_TEMP_DIFF.get().floatValue();
        if (diff > 0.0F && !level.dimensionType().hasFixedTime()) {
            long dayTicks = Math.max(1, PastyearConfig.DAY_TICKS.get());
            long inDay = Math.floorMod(clockTicks(level), dayTicks);
            // 前半日为白天（原版 0~12000 为昼），后半日为夜晚
            temp += inDay < dayTicks / 2 ? diff / 2.0F : -diff / 2.0F;
        }
        // 暖生物群系（沙漠/雨林/恶地）冬季温度钳底 25℃，永不低于
        if (season == WINTER && WarmBiomes.is(holder)) {
            temp = Math.max(temp, 25.0F);
        }
        return temp;
    }

    public static boolean isFrost(float temperature) {
        return temperature < 0.0F;
    }

    public static boolean isDrought(float temperature) {
        return temperature > 35.0F;
    }

    private static boolean inRange(float value, float min, float max) {
        return value >= min && value <= max;
    }

    /**
     * 作物季候判定。返回生长速率倍率：0 表示不生长，1 正常，其余为衰减倍率。
     *
     * @param cropKey 作物方块注册名，如 minecraft:wheat 或 pastyear:barley
     */
    public static float growthFactor(String cropKey, float temperature, int season, int hou) {
        switch (cropKey) {
            // ---- 原版作物 ----
            case "minecraft:wheat":
                return season == SPRING || (season == SUMMER && hou <= 1) ? 1.0F : 0.0F;
            case "minecraft:potatoes":
            case "minecraft:carrots":
                if (season == SPRING || season == AUTUMN) {
                    return 1.0F;
                }
                if (season == SUMMER && hou == 1) {
                    return 0.4F;
                }
                return 0.0F;
            case "minecraft:beetroots":
                if (season == AUTUMN) {
                    return hou <= 1 ? 1.0F : 0.6F;
                }
                return 0.0F;

            // ---- 新增作物 ----
            case "pastyear:barley":
                return inRange(temperature, 0.0F, 5.0F)
                        && (season == SPRING || (season == SUMMER && hou <= 1)) ? 1.0F : 0.0F;
            case "pastyear:soy":
                return inRange(temperature, 3.0F, 7.0F)
                        && (season == SUMMER || (season == AUTUMN && hou <= 1)) ? 1.0F : 0.0F;
            case "pastyear:turnip":
                return inRange(temperature, -1.0F, 3.0F) && season == AUTUMN ? 1.0F : 0.0F;
            case "pastyear:cabbage":
                return inRange(temperature, 0.0F, 4.0F)
                        && ((season == SPRING && hou == 1) || (season == AUTUMN && hou == 0)) ? 1.0F : 0.0F;
            case "pastyear:broomcorn":
                return inRange(temperature, 4.0F, 8.0F)
                        && (season == SUMMER || (season == AUTUMN && hou <= 1)) ? 1.0F : 0.0F;
            case "pastyear:tomato":
                return inRange(temperature, 4.0F, 8.0F) && season == SUMMER ? 1.0F : 0.0F;
            case "pastyear:chickpea":
                return inRange(temperature, 2.0F, 6.0F)
                        && ((season == SPRING && hou == 2) || season == SUMMER) ? 1.0F : 0.0F;
            case "pastyear:highland_barley":
                // 青稞：严寒作物，低温 + 秋冬春皆可生长（冬小麦式）
                return inRange(temperature, -6.0F, 4.0F) && season != SUMMER ? 1.0F : 0.0F;
            default:
                return 1.0F;
        }
    }

    public static String seasonKey(int season) {
        return "pastyear.season." + switch (season) {
            case SUMMER -> "summer";
            case AUTUMN -> "autumn";
            case WINTER -> "winter";
            default -> "spring";
        };
    }

    public static String houKey(int hou) {
        return "pastyear.hou." + switch (hou) {
            case 1 -> "middle";
            case 2 -> "late";
            default -> "early";
        };
    }
}
