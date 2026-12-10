package com.example.pastyear;

import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * 野生作物植株：自然生成，只能掉落种子，不能直接收获作物。
 */
public class WildCropBlock extends BushBlock {
    public WildCropBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }
}
