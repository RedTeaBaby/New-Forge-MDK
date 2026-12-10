package com.example.pastyear;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * 季节降水判定：用“季节修正后的温度”代替原版固定群系温度。
 * <p>
 * 口径与 {@link SeasonClock#climateTemperature} 一致（Minecraft 气候温标），
 * 再叠加与原版 {@code Biome.getHeightAdjustedTemperature} 相同的高空降温，
 * 最后用原版阈值 0.15 区分雨/雪。群系无降水时保持 NONE。
 */
public final class SeasonPrecipitation {
    private SeasonPrecipitation() {
    }

    /** 原版雨雪分界（气候温标）。 */
    public static final float RAIN_THRESHOLD = 0.15F;

    public static Biome.Precipitation at(Level level, BlockPos pos) {
        var holder = level.getBiome(pos);
        Biome biome = holder.value();
        if (!biome.hasPrecipitation()) {
            return Biome.Precipitation.NONE;
        }
        float temp = heightAdjustedSeasonTemperature(level, pos, biome);
        if (temp >= RAIN_THRESHOLD) {
            return Biome.Precipitation.RAIN;
        }
        // 暖生物群系（沙漠/雨林/恶地）永不降雪积雪：低温也按雨结算
        if (WarmBiomes.is(holder)) {
            return Biome.Precipitation.RAIN;
        }
        return Biome.Precipitation.SNOW;
    }

    /** 群系基础温度 + 季节偏移，再按原版噪声做高空降温。 */
    public static float heightAdjustedSeasonTemperature(Level level, BlockPos pos, Biome biome) {
        float adjusted = SeasonClock.climateTemperature(level, pos);
        int snowLevel = level.getSeaLevel() + 17;
        if (pos.getY() > snowLevel) {
            // 与原版 Biome.getHeightAdjustedTemperature 相同的噪声调用无法直接复用私有噪声，
            // 这里只做确定性的线性高度降温（每高 40 格降 0.05），保持单调可预测。
            float extra = (pos.getY() - snowLevel) * 0.05F / 40.0F;
            return adjusted - extra;
        }
        return adjusted;
    }

    /** 该位置是否应按季节判定为下雪（供积雪/结冰逻辑使用）。 */
    public static boolean isSnow(Level level, BlockPos pos) {
        return at(level, pos) == Biome.Precipitation.SNOW;
    }

    /** 该位置是否应按季节判定为下雨。 */
    public static boolean isRain(Level level, BlockPos pos) {
        return at(level, pos) == Biome.Precipitation.RAIN;
    }
}
