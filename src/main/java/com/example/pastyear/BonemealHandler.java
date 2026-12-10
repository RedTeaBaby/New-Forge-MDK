package com.example.pastyear;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * 骨粉施肥处理：骨粉对模组作物进行生长加速。
 * 当玩家对作物右键使用骨粉时，有概率跳过生长阶段。
 */
@EventBusSubscriber(modid = PastyearMod.MODID)
public final class BonemealHandler {
    private BonemealHandler() {
    }

    @SubscribeEvent
    public static void onPlayerRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.BONE_MEAL)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = event.getLevel().getBlockState(pos);
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return;
        }
        // 检查作物是否为模组作物
        String key = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (!key.startsWith("pastyear:")) {
            return; // 只处理模组作物
        }
        // 计算当前生长阶段比例
        int maxAge = crop.getMaxAge();
        int currentAge = crop.getAge(state);
        float ageRatio = (float) currentAge / (float) maxAge;
        // 根据当前阶段确定骨粉成功率（原始率，未降低）
        float chance = 0.1f; // 默认最低率
        if (ageRatio < 0.25f) {
            chance = 0.8f;
        } else if (ageRatio < 0.5f) {
            chance = 0.6f;
        } else if (ageRatio < 0.75f) {
            chance = 0.3f;
        } else {
            chance = 0.1f;
        }
        // 随机判断是否加速生长（使用玩家 random，避免 Level.random 受保护）
        if (event.getEntity().getRandom().nextFloat() < chance) {
            // 跳过当前阶段，直接进入下一阶段
            int nextAge = Math.min(currentAge + 1, maxAge);
            // 直接通过状态修改作物年龄，然后通知块更新
            var newState = state.setValue(CropBlock.AGE, Integer.valueOf(nextAge));
            event.getLevel().setBlock(pos, newState, 3);
            // 如果到达最大阶段
            if (nextAge >= maxAge) {
                // 触发该块的 tick，可能触发成熟掉落
                event.getLevel().setBlockAndUpdate(pos, newState);
            }
            // 消耗骨粉
            event.getItemStack().shrink(1);
            event.setCanceled(true);
        }
    }
}