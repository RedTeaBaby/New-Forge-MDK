package com.example.pastyear;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * 野生作物自然生成：以族群（密集点式）分布。
 * <p>
 * 世界按 3×3 区块划分为一个“族群区域”，同一区域、同一群系内只生成同一种作物，
 * 使族群跨越区块边界连续蔓延（一处有卷心菜就是一片卷心菜，附近不会散落单株大麦）。
 * 每个族群为 3~5 株集中分布在半径 2 格的小范围内；
 * 小概率第二个不同作物的族群恰好也分布于此地（族群重叠）。
 * <p>
 * 生成概率降低一半：每个区块原版 1/3，本模组 1/6。
 */
@EventBusSubscriber(modid = PastyearMod.MODID)
public final class WildPlantSpawner {
    /** 每区块生成族群的基础概率（1/12，再降低一半）。 */
    private static final int SPAWN_CHANCE = 12;
    /** 族群区域边长（区块数）：同区域同群系生成同种作物。 */
    private static final int REGION_SIZE = 3;
    /** 单个族群的植株数量下限：3~5 株。 */
    private static final int CLUSTER_MIN = 3;
    /** 族群数量随机范围：CLUSTER_MIN + nextInt(3) → 3~5 株。 */
    private static final int CLUSTER_RANGE = 3;
    /** 族群半径（格）：中心 ±2，密集分布。 */
    private static final int CLUSTER_RADIUS = 2;
    /** 已有族群时，第二个不同族群恰好像也分布于此的概率（1/4）。 */
    private static final int OVERLAP_CHANCE = 4;

    private WildPlantSpawner() {
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ChunkPos chunkPos = event.getChunk().getPos();
        RandomSource random = level.getRandom();
        // 生成概率降低一半：原来的 1/3 变为 1/6
        if (random.nextInt(SPAWN_CHANCE) != 0) {
            return;
        }
        BlockPos center = chunkPos.getMiddleBlockPosition(64);
        String biome = level.getBiome(center).unwrapKey()
                .map(key -> key.identifier().toString()).orElse("");

        List<DeferredBlock<Block>> crops = cropsFor(biome);
        if (crops.isEmpty()) {
            return;
        }

        // 族群区域决定作物种类：同区域（及同群系）各区块生成同一种作物，族群跨区块连续
        long regionSeed = regionSeed(
                Math.floorDiv(chunkPos.x(), REGION_SIZE),
                Math.floorDiv(chunkPos.z(), REGION_SIZE));
        int typeIndex = RandomSource.create(regionSeed).nextInt(crops.size());
        spawnCluster(level, chunkPos, random, crops.get(typeIndex));

        // 小概率：另一个不同作物的族群恰好也分布于此地（族群重叠）
        if (crops.size() > 1 && random.nextInt(OVERLAP_CHANCE) == 0) {
            int other = (typeIndex + 1 + random.nextInt(crops.size() - 1)) % crops.size();
            spawnCluster(level, chunkPos, random, crops.get(other));
        }
    }

    /** 族群区域种子：由区域坐标确定性推导，保证同区域各区块取到同一种作物。 */
    private static long regionSeed(long regionX, long regionZ) {
        return regionX * 341873128712L + regionZ * 132897987541L;
    }

    /**
     * 生成一个族群：以区块内随机点为中心，3~5 株同种作物密集分布在半径 2 株范围内。
     * 中心不合适时最多换 3 个中心重试。
     */
    private static void spawnCluster(ServerLevel level, ChunkPos chunkPos, RandomSource random,
                                     DeferredBlock<Block> crop) {
        BlockState state = crop.get().defaultBlockState();
        int target = CLUSTER_MIN + random.nextInt(CLUSTER_RANGE);
        for (int attempt = 0; attempt < 3; attempt++) {
            // 中心留 2 格边距，保证族群不越出区块
            int cx = chunkPos.getMinBlockX() + 2 + random.nextInt(12);
            int cz = chunkPos.getMinBlockZ() + 2 + random.nextInt(12);
            int placed = 0;
            if (place(level, cx, cz, state)) {
                placed++;
            }
            int tries = target * 3;
            for (int i = 0; i < tries && placed < target; i++) {
                int x = cx + random.nextInt(CLUSTER_RADIUS * 2 + 1) - CLUSTER_RADIUS;
                int z = cz + random.nextInt(CLUSTER_RADIUS * 2 + 1) - CLUSTER_RADIUS;
                if (place(level, x, z, state)) {
                    placed++;
                }
            }
            if (placed > 0) {
                return;
            }
        }
    }

    /** 在 (x, z) 的地表尝试放置一株作物，成功返回 true。 */
    private static boolean place(ServerLevel level, int x, int z, BlockState state) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        if (!isSoil(level.getBlockState(pos.below())) || !level.getBlockState(pos).isAir()) {
            return false;
        }
        if (!state.canSurvive(level, pos)) {
            return false;
        }
        level.setBlock(pos, state, 3);
        return true;
    }

    private static boolean isSoil(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL)
                || state.is(Blocks.FARMLAND);
    }

    /** 严寒气候：针叶林、雪原、冰原、高山高原等。 */
    private static boolean isColdBiome(String biome) {
        return biome.contains("taiga") || biome.contains("snowy") || biome.contains("frozen")
                || biome.contains("ice_spikes") || biome.contains("peaks") || biome.contains("grove")
                || biome.contains("stony_slope") || biome.contains("windswept");
    }

    private static List<DeferredBlock<Block>> cropsFor(String biome) {
        if (isColdBiome(biome)) {
            // 严寒气候：青稞 + 芜菁（针叶林原有）
            if (biome.contains("taiga")) {
                return List.of(ModBlocks.WILD_TURNIP, ModBlocks.WILD_HIGHLAND_BARLEY);
            }
            return List.of(ModBlocks.WILD_HIGHLAND_BARLEY);
        }
        if (biome.contains("jungle")) {
            return List.of(ModBlocks.WILD_TOMATO, ModBlocks.WILD_CHICKPEA);
        }
        if (biome.contains("savanna") || biome.contains("badlands")) {
            return List.of(ModBlocks.WILD_BROOMCORN);
        }
        if (biome.contains("river")) {
            return List.of(ModBlocks.WILD_SOY, ModBlocks.WILD_CHICKPEA);
        }
        if (biome.contains("plains") || biome.contains("meadow")) {
            return List.of(ModBlocks.WILD_BARLEY, ModBlocks.WILD_CABBAGE);
        }
        return List.of();
    }
}