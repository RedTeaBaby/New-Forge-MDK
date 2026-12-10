package com.example.pastyear;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * 食物悬停提示：在原版提示面板中显示营养增量与新鲜度（腐烂）。
 */
@EventBusSubscriber(modid = PastyearMod.MODID)
public final class RotTooltipHandler {
    private static final String[] DIM_KEYS = {
            "pastyear.nutrition.fruit",
            "pastyear.nutrition.vegetable",
            "pastyear.nutrition.grain",
            "pastyear.nutrition.protein",
            "pastyear.nutrition.dairy"
    };

    private RotTooltipHandler() {
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();

        // 肥料 NPK 提示：说明入土后提供的三元素增量
        int[] npk = FertilityHandler.npkFor(stack);
        if (npk != null) {
            List<Component> lines = event.getToolTip();
            if (!lines.isEmpty()) {
                lines.add(Component.empty().withStyle(ChatFormatting.GRAY));
            }
            lines.add(Component.translatable("pastyear.tooltip.fertility",
                            "N+" + npk[0] + "  P+" + npk[1] + "  K+" + npk[2])
                    .withStyle(ChatFormatting.GREEN));
        }

        if (!stack.has(DataComponents.FOOD)) {
            return;
        }
        boolean showNutrition = PastyearConfig.ENABLE_NUTRITION.get();
        boolean showRot = PastyearConfig.ENABLE_FOOD_ROT.get();
        boolean showTemp = PastyearConfig.ENABLE_FOOD_TEMP.get();
        if (!showNutrition && !showRot && !showTemp) {
            return;
        }

        List<Component> lines = event.getToolTip();
        if (!lines.isEmpty()) {
            // 空一行，避免与原版属性文字挤在一起
            lines.add(Component.empty().withStyle(ChatFormatting.GRAY));
        }
        if (showNutrition) {
            lines.add(nutritionLine(stack));
        }
        if (showRot) {
            lines.add(rotLine(stack));
        }
        if (showTemp) {
            Component temp = tempLine(stack);
            if (temp != null) {
                lines.add(temp);
            }
        }
    }

    /**
     * 体温食物效果行：冰棒 −9℃（下限 5℃）、热可可 +9℃（上限 35℃），
     * 数值与 TempHandler/PastyearTemp 常量同源。非体温食物返回 null。
     */
    private static Component tempLine(ItemStack stack) {
        if (stack.is(ModItems.POPSICLE.get())) {
            return Component.translatable("pastyear.tooltip.temp.cool",
                            "-" + (int) TempHandler.FOOD_OFFSET, (int) PastyearTemp.COLD_1)
                    .withStyle(ChatFormatting.AQUA);
        }
        if (stack.is(ModItems.HOT_COCOA.get())) {
            return Component.translatable("pastyear.tooltip.temp.warm",
                            "+" + (int) TempHandler.FOOD_OFFSET, (int) PastyearTemp.HEAT_1)
                    .withStyle(ChatFormatting.GOLD);
        }
        return null;
    }

    /** 五维营养增量行，例如：营养：谷物+10 蔬菜+5。 */
    private static Component nutritionLine(ItemStack stack) {
        int[] gains = NutritionHandler.gainsFor(stack);
        MutableComponent joined = Component.empty();
        boolean first = true;
        for (int i = 0; i < gains.length; i++) {
            if (gains[i] > 0) {
                if (!first) {
                    joined.append(" ");
                }
                joined.append(Component.translatable(DIM_KEYS[i])).append("+" + gains[i]);
                first = false;
            }
        }
        return Component.translatable("pastyear.tooltip.nutrition", joined)
                .withStyle(ChatFormatting.GRAY);
    }

    /** 新鲜度行，按阶段着色。 */
    private static Component rotLine(ItemStack stack) {
        int rot = stack.getOrDefault(ModDataComponents.ROT.get(), 100);
        ChatFormatting color;
        String stage;
        if (rot >= 75) {
            color = ChatFormatting.GREEN;
            stage = "pastyear.tooltip.rot.fresh";
        } else if (rot >= 25) {
            color = ChatFormatting.GOLD;
            stage = "pastyear.tooltip.rot.aged";
        } else {
            color = ChatFormatting.RED;
            stage = "pastyear.tooltip.rot.spoiled";
        }
        return Component.translatable("pastyear.tooltip.rot",
                rot + "%", Component.translatable(stage))
                .withStyle(color);
    }
}