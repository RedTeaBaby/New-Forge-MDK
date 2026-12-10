package com.example.pastyear;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/**
 * 作物生长季节钩子：按季节调整生长因子，仲夏高温抑制、仲冬寒冷抑制，
 * 春秋两季最优生长。
 */
@EventBusSubscriber(modid = PastyearMod.MODID)
public final class CropSeasonHandler {
    private CropSeasonHandler() {
    }

    // 季节生长修正系数：按季节调整基础生长因子
    // 0.0F = 完全阻止生长, 1.0F = 正常生长, >1.0F = 促生长, <1.0F = 抑制生长
    private static final float[] SEASON_GROWTH_MODIFIERS = {
            // 春季 (Season 0):  optimal growth
            1.2f,
            // 夏季 (Season 1):  high heat stress, reduced growth
            0.7f,
            // 秋季 (Season 2):  optimal growth  
            1.1f,
            // 冬季 (Season 3):  frozen, growth nearly stops
            0.2f
    };

    @SubscribeEvent
    public static void onCropGrow(CropGrowEvent.Pre event) {
        if (!PastyearConfig.ENABLE_SEASON.get()) {
            return;
        }
        if (!(event.getLevel() instanceof Level level)) {
            return;
        }
        BlockState state = event.getState();
        if (!(state.getBlock() instanceof CropBlock)) {
            return;
        }

        String cropKey = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        float temperature = SeasonClock.climateTemperature(level, event.getPos());
        int season = SeasonClock.season(level);
        int hou = SeasonClock.hou(level);

        // 基础生长因子
        float factor = SeasonClock.growthFactor(cropKey, temperature, season, hou);

        // 应用季节修正系数
        factor *= SEASON_GROWTH_MODIFIERS[season];

        if (PastyearConfig.ENABLE_FERTILITY.get() && level instanceof net.minecraft.server.level.ServerLevel server) {
            if (FertilityData.get(server).isLow(event.getPos().below())) {
                factor *= 0.3F;
            }
        }

        if (factor <= 0.0F) {
            event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
            return;
        }
        if (factor < 1.0F && level.getRandom().nextFloat() > factor) {
            event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
        }
    }
}