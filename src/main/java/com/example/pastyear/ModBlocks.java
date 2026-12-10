package com.example.pastyear;

import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 模组方块注册。
 */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PastyearMod.MODID);

    public static final DeferredBlock<Block> BARLEY = crop("barley", () -> ModItems.BARLEY_SEEDS);
    public static final DeferredBlock<Block> SOY = crop("soy", () -> ModItems.SOY_SEEDS);
    public static final DeferredBlock<Block> TURNIP = crop("turnip", () -> ModItems.TURNIP_SEEDS);
    public static final DeferredBlock<Block> CABBAGE = crop("cabbage", () -> ModItems.CABBAGE_SEEDS);
    public static final DeferredBlock<Block> BROOMCORN = crop("broomcorn", () -> ModItems.BROOMCORN_SEEDS);
    public static final DeferredBlock<Block> TOMATO = crop("tomato", () -> ModItems.TOMATO_SEEDS);
    public static final DeferredBlock<Block> CHICKPEA = crop("chickpea", () -> ModItems.CHICKPEA_SEEDS);
    /** 青稞：只在严寒气候（针叶林、高原、雪原等）自然生成的谷物作物。 */
    public static final DeferredBlock<Block> HIGHLAND_BARLEY = crop("highland_barley", () -> ModItems.HIGHLAND_BARLEY_SEEDS);

    // 磨盘（模型非满方块：noOcclusion 防止邻块接触面被剔除，模型边界面带 cullface 防共面闪烁）
    public static final DeferredBlock<Block> MILLSTONE = BLOCKS.registerSimpleBlock("millstone",
            p -> p.mapColor(MapColor.STONE).strength(2.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.STONE).noOcclusion());

    // 野生作物植株
    public static final DeferredBlock<Block> WILD_BARLEY = wild("wild_barley");
    public static final DeferredBlock<Block> WILD_SOY = wild("wild_soy");
    public static final DeferredBlock<Block> WILD_TURNIP = wild("wild_turnip");
    public static final DeferredBlock<Block> WILD_CABBAGE = wild("wild_cabbage");
    public static final DeferredBlock<Block> WILD_BROOMCORN = wild("wild_broomcorn");
    public static final DeferredBlock<Block> WILD_TOMATO = wild("wild_tomato");
    public static final DeferredBlock<Block> WILD_CHICKPEA = wild("wild_chickpea");
    public static final DeferredBlock<Block> WILD_HIGHLAND_BARLEY = wild("wild_highland_barley");

    private ModBlocks() {
    }

    private static DeferredBlock<Block> crop(String name, Supplier<DeferredItem<Item>> seed) {
        return BLOCKS.registerBlock(name, p -> new ModCropBlock(p, () -> seed.get().get()), cropProperties());
    }

    private static DeferredBlock<Block> wild(String name) {
        return BLOCKS.registerBlock(name, WildCropBlock::new,
                p -> p.mapColor(MapColor.PLANT).noCollision().instabreak().sound(SoundType.GRASS));
    }

    private static UnaryOperator<BlockBehaviour.Properties> cropProperties() {
        return p -> p.mapColor(MapColor.PLANT)
                .noCollision()
                .randomTicks()
                .instabreak()
                .sound(SoundType.CROP);
    }
}
