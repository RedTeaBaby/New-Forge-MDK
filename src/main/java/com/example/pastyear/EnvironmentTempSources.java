package com.example.pastyear;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 环境冷热源（方案二核心，只做火 / 水 / 雨三项）。
 * <p>
 * 输出对环境温度的夹紧区间：热源给下限 floor（环境比它冷就抬到该值），
 * 冷源给上限 ceiling（环境比它热就压到该值）。恒温值经原公式自然生效。
 * 优先级：火 floor 最后应用（点热源 &gt; 水 &gt; 雨），保证烤火可挡雨冷。
 * <p>
 * 冷热源激活时返回 active=true，体温变化速率按配置倍率放大（方案A）。
 * 雨停后湿身残留约 10 秒（{@code enable_wet_residual}）。
 */
public final class EnvironmentTempSources {
    /** 热源下限：站在火/岩浆块上。 */
    public static final float ON_FIRE_FLOOR = 34.0F;
    /** 热源下限：靠近明火 ≤1 格。 */
    public static final float NEAR_FIRE_FLOOR = 30.0F;
    /** 热源下限：靠近明火 ≤3 格。 */
    public static final float MID_FIRE_FLOOR = 26.0F;
    /** 冷源上限：浸在水里。 */
    public static final float WATER_CEILING = 16.0F;
    /** 冷源上限：淋雨（含湿身残留）。 */
    public static final float RAIN_CEILING = 17.0F;
    /** 湿身残留时长（tick），10 秒。 */
    public static final int WET_RESIDUAL_TICKS = 200;

    private static final Map<UUID, Integer> WET_TICKS = new ConcurrentHashMap<>();
    /** 火源扫描缓存：每 10 tick 扫一次（值为 floor，0 表示无热源）。 */
    private static final Map<UUID, Float> FIRE_CACHE = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> FIRE_CACHE_TICK = new ConcurrentHashMap<>();

    private EnvironmentTempSources() {
    }

    /** 修正结果：夹紧后的环境温度 + 是否有冷热源激活（影响速率倍率）。 */
    public record Result(float env, boolean active) {
    }

    public static Result apply(ServerLevel level, ServerPlayer player, float env) {
        if (!PastyearConfig.ENABLE_ENV_TEMP_SOURCES.get()) {
            return new Result(env, false);
        }
        boolean active = false;

        // ---- 冷源上限：水 / 雨（含湿身残留） ----
        float ceiling = Float.POSITIVE_INFINITY;
        if (player.isInWater()) {
            ceiling = Math.min(ceiling, WATER_CEILING);
            active = true;
        }
        boolean raining = isRainingOn(level, player);
        if (raining) {
            ceiling = Math.min(ceiling, RAIN_CEILING);
            active = true;
            if (PastyearConfig.ENABLE_WET_RESIDUAL.get()) {
                WET_TICKS.put(player.getUUID(), WET_RESIDUAL_TICKS);
            }
        } else {
            int wet = WET_TICKS.getOrDefault(player.getUUID(), 0);
            if (wet > 0) {
                ceiling = Math.min(ceiling, RAIN_CEILING);
                active = true;
            }
        }
        if (env > ceiling) {
            env = ceiling;
        }

        // ---- 热源下限：火（最后应用，优先级最高） ----
        float floor = fireFloor(level, player);
        if (floor > 0.0F) {
            active = true;
            if (env < floor) {
                env = floor;
            }
        }
        return new Result(env, active);
    }

    /** 每 tick 调用：湿身残留倒计时（在 TempHandler 中驱动）。 */
    public static void tick(ServerPlayer player) {
        if (WET_TICKS.isEmpty()) {
            return;
        }
        UUID id = player.getUUID();
        int wet = WET_TICKS.getOrDefault(id, 0);
        if (wet > 0) {
            if (wet <= 1) {
                WET_TICKS.remove(id);
            } else {
                WET_TICKS.put(id, wet - 1);
            }
        }
    }

    /** 玩家登出时清理缓存。 */
    public static void clear(UUID id) {
        WET_TICKS.remove(id);
        FIRE_CACHE.remove(id);
        FIRE_CACHE_TICK.remove(id);
    }

    /** 该位置是否正在淋雨：世界在下雨 + 天空可见 + 季节判定为雨（雪不算）。 */
    private static boolean isRainingOn(ServerLevel level, ServerPlayer player) {
        if (!level.isRaining()) {
            return false;
        }
        BlockPos pos = player.blockPosition();
        if (!level.canSeeSky(pos)) {
            return false;
        }
        return SeasonPrecipitation.isRain(level, pos);
    }

    /**
     * 热源下限：0 表示无热源。扫描以玩家为中心 7×7×7，缓存 10 tick。
     * 脚下方块是火/灵魂火/岩浆块/岩浆 → 34；最近热源 ≤1 格 → 30；≤3 格 → 26。
     */
    private static float fireFloor(ServerLevel level, ServerPlayer player) {
        UUID id = player.getUUID();
        long tick = level.getGameTime();
        Long last = FIRE_CACHE_TICK.get(id);
        if (last != null && tick - last < 10L) {
            return FIRE_CACHE.getOrDefault(id, 0.0F);
        }
        BlockPos pos = player.blockPosition();
        float floor = 0.0F;

        // 脚下：直接站在热源上
        if (isHot(level.getBlockState(pos.below()))) {
            floor = ON_FIRE_FLOOR;
        } else {
            double nearest = Double.MAX_VALUE;
            for (int dx = -3; dx <= 3 && floor <= 0.0F; dx++) {
                for (int dy = -2; dy <= 3; dy++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        BlockPos p = pos.offset(dx, dy, dz);
                        if (!isHot(level.getBlockState(p))) {
                            continue;
                        }
                        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (dist < nearest) {
                            nearest = dist;
                        }
                    }
                }
            }
            if (nearest <= 1.0) {
                floor = NEAR_FIRE_FLOOR;
            } else if (nearest <= 3.5) {
                floor = MID_FIRE_FLOOR;
            }
        }
        FIRE_CACHE.put(id, floor);
        FIRE_CACHE_TICK.put(id, tick);
        return floor;
    }

    private static boolean isHot(BlockState state) {
        if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)
                || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.LAVA)) {
            return true;
        }
        // 营火/灵魂营火需点燃状态
        if (state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) {
            return state.getValue(net.minecraft.world.level.block.CampfireBlock.LIT);
        }
        // 点燃的炉子/烟炉/高炉（方块状态 LIT 属性）
        return state.getBlock() instanceof net.minecraft.world.level.block.AbstractFurnaceBlock
                && state.getValue(net.minecraft.world.level.block.AbstractFurnaceBlock.LIT);
    }
}
