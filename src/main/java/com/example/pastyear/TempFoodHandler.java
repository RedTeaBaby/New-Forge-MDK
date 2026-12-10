package com.example.pastyear;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * 体温食物入口：仅冰棒与热可可生效（其他食物不挂温度效果）。
 * <ul>
 *   <li>冰棒 → 清凉 60s（目标 −9℃，下限不越过寒冷一档）</li>
 *   <li>热可可 → 温热 60s（目标 +9℃，上限不越过燥热一档）</li>
 * </ul>
 * 新鲜度联动：偏移 × 新鲜度系数（新鲜 1.0 / 陈化 0.5 / 腐坏 0 不施加）；
 * 冷热效果互斥，后吃覆盖先吃；冷热不侵期间偏移被 TempHandler 忽略。
 */
@EventBusSubscriber(modid = PastyearMod.MODID)
public final class TempFoodHandler {
    /** 效果时长：60 秒。 */
    private static final int DURATION = 1200;

    private TempFoodHandler() {
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!PastyearConfig.ENABLE_FOOD_TEMP.get()) {
            return;
        }
        ItemStack stack = event.getItem();
        boolean popsicle = stack.is(ModItems.POPSICLE.get());
        boolean cocoa = stack.is(ModItems.HOT_COCOA.get());
        if (!popsicle && !cocoa) {
            return;
        }

        // 新鲜度系数：新鲜 1.0、陈化 0.5、腐坏 0（腐坏另有恶心+伤害，见 NutritionHandler）
        float factor = 1.0F;
        if (PastyearConfig.ENABLE_FOOD_ROT.get()) {
            int rot = stack.getOrDefault(ModDataComponents.ROT.get(), 100);
            if (rot >= 75) {
                factor = 1.0F;
            } else if (rot >= 25) {
                factor = 0.5F;
            } else {
                factor = 0.0F;
            }
        }
        if (factor <= 0.0F) {
            return;
        }
        // amplifier 0 = 新鲜（全额偏移）、1 = 陈化（半额偏移），时长均为 60s
        int amplifier = factor >= 1.0F ? 0 : 1;

        // 冷热互斥：先移除另一侧
        if (popsicle) {
            player.removeEffect(TempEffects.WARMING);
            player.addEffect(new MobEffectInstance(TempEffects.COOLING, DURATION, amplifier));
        } else {
            player.removeEffect(TempEffects.COOLING);
            player.addEffect(new MobEffectInstance(TempEffects.WARMING, DURATION, amplifier));
        }
    }
}
