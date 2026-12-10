package com.example.pastyear;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.saveddata.WeatherData;

/**
 * 季节化天气（降水类型由每个降水位置的群系温度决定，全局天气只控制下不下）：
 * <ul>
 *   <li>按季节 + 群系温度决定是否强制降水：冬季更易下雪（降水且气温低时按雪结算）、
 *       夏季高温群系更易雷雨、干旱群系（沙漠）几乎不下雨；</li>
 *   <li>积雪：冬季在已加载区块加速累积雪层（原版每随机降水 tick +1 层，本模组额外补积），
 *       夏季在高温群系加速融雪（雪层逐层消失）。</li>
 * </ul>
 * <p>
 * 实现方式：不改全局天气状态机（`WeatherData`），每 20 tick 按季节概率为已加载区块
 * 随机挑点做一次“降水结算”：在下雨时调用原版 `tickPrecipitation`（内部按群系温度区分雨/雪并积雪）；
 * 无雨且夏季高温时主动融雪；冬季则在雪天外也补积（模拟小雪/飘雪积雪）。
 */
public final class SeasonWeather {
    private SeasonWeather() {
    }

    /** 每次结算尝试的区块随机点数。 */
    private static final int SAMPLES = 8;

    public static void tick(ServerLevel level) {
        if (!PastyearConfig.ENABLE_SEASON_WEATHER.get()) {
            return;
        }
        int season = SeasonClock.season(level);
        java.util.Random rng = new java.util.Random(level.getGameTime() * 31L + season);

        // 1) 降水结算：在已有玩家附近区块随机采样，调用原版降水逻辑（按位置群系温度区分雨/雪）
        if (level.isRaining()) {
            // 夏季干旱：高温群系（基础温度 ≥1.5）雨天直接跳过（沙漠基本不下雨）
            for (int i = 0; i < SAMPLES; i++) {
                BlockPos pos = randomLoadedPos(level, rng);
                if (pos == null) {
                    continue;
                }
                Biome biome = level.getBiome(pos).value();
                float env = SeasonClock.temperature(level, pos);
                boolean arid = biome.getBaseTemperature() >= 1.5F;
                if (arid && season == SeasonClock.SUMMER) {
                    continue;
                }
                level.tickPrecipitation(pos);
            }
        }

        // 2) 冬季补积雪：仅在正在降雪时（渲染/积雪同源判定为雪）
        if (season == SeasonClock.WINTER && level.isRaining()) {
            for (int i = 0; i < 2; i++) {
                BlockPos pos = randomLoadedPos(level, rng);
                if (pos == null) {
                    continue;
                }
                if (SeasonPrecipitation.at(level, pos) == Biome.Precipitation.SNOW) {
                    addSnowLayer(level, pos);
                }
            }
        }

        // 3) 夏季融雪：高温群系的雪层逐层融化
        if (season == SeasonClock.SUMMER) {
            for (int i = 0; i < SAMPLES; i++) {
                BlockPos pos = randomLoadedPos(level, rng);
                if (pos == null) {
                    continue;
                }
                float env = SeasonClock.temperature(level, pos);
                if (env >= 25.0F) {
                    meltSnowLayer(level, pos);
                }
            }
        }
    }

    /** 在已加载区块中取一个高于地表高度图的随机点（供降水/积雪结算）。 */
    private static BlockPos randomLoadedPos(ServerLevel level, java.util.Random rng) {
        var players = level.players();
        if (players.isEmpty()) {
            return null;
        }
        var player = players.get(rng.nextInt(players.size()));
        int cx = player.blockPosition().getX() + rng.nextInt(81) - 40;
        int cz = player.blockPosition().getZ() + rng.nextInt(81) - 40;
        // 在玩家周围 40 格内找已加载区块
        if (!level.isLoaded(new BlockPos(cx, player.blockPosition().getY(), cz))) {
            return null;
        }
        return new BlockPos(cx, level.getSeaLevel(), cz);
    }

    /** 在指定 xz 地表补一层雪（冬季飘雪积雪）。 */
    private static void addSnowLayer(ServerLevel level, BlockPos xz) {
        BlockPos top = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, xz);
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(top);
        if (state.is(net.minecraft.world.level.block.Blocks.SNOW)) {
            int layers = state.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS);
            if (layers < 8) {
                level.setBlockAndUpdate(top, state.setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, layers + 1));
            }
        } else if (state.isAir() && net.minecraft.world.level.block.Blocks.SNOW.defaultBlockState().canSurvive(level, top)) {
            level.setBlockAndUpdate(top, net.minecraft.world.level.block.Blocks.SNOW.defaultBlockState());
        }
    }

    /** 融掉指定 xz 地表的一层雪。 */
    private static void meltSnowLayer(ServerLevel level, BlockPos xz) {
        BlockPos top = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, xz);
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(top);
        if (state.is(net.minecraft.world.level.block.Blocks.SNOW)) {
            int layers = state.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS);
            if (layers <= 1) {
                level.removeBlock(top, false);
            } else {
                level.setBlockAndUpdate(top, state.setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, layers - 1));
            }
        } else {
            // 雪可能在高度图之下再往下找一格
            BlockPos below = top.below();
            net.minecraft.world.level.block.state.BlockState belowState = level.getBlockState(below);
            if (belowState.is(net.minecraft.world.level.block.Blocks.SNOW)) {
                int layers = belowState.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS);
                if (layers <= 1) {
                    level.removeBlock(below, false);
                } else {
                    level.setBlockAndUpdate(below, belowState.setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, layers - 1));
                }
            }
        }
    }

    /** 当前降水类型（供其他代码/提示使用）：与渲染/积雪同源的季节判定。 */
    public static Biome.Precipitation precipitationAt(Level level, BlockPos pos) {
        return SeasonPrecipitation.at(level, pos);
    }
}
