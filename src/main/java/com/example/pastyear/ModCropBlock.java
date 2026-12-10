package com.example.pastyear;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * 通用作物方块：克隆/种子提示使用注册好的种子物品。
 */
public class ModCropBlock extends CropBlock {
    private final Supplier<Item> seed;

    public ModCropBlock(BlockBehaviour.Properties properties, Supplier<Item> seed) {
        super(properties);
        this.seed = seed;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seed.get();
    }
}
