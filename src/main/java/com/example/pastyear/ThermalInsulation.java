package com.example.pastyear;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 恒温值计算：汇总玩家装备提供的恒温比例。
 * <p>
 * 内置材质（整套穿满按比例累加）：
 * <ul>
 *   <li>钻石套 70%、下界合金套 85%、铁套 40%、锁子甲 30%、铜套 20%、金套 10%、皮套 5%</li>
 * </ul>
 * 其他模组装备：若物品实现 {@link ThermalInsulationProvider} 即可叠加恒温比例。
 * 总恒温比例最高钳制为 0.95。
 */
public final class ThermalInsulation {
    private ThermalInsulation() {
    }

    /** 单件权重：头/胸/腿/靴按材质整套比例除以 4。 */
    private static float perPiece(float fullSet) {
        return fullSet / 4.0F;
    }

    /**
     * 玩家当前总恒温比例：优先读原生属性 {@link ThermalAttribute#THERMAL_INSULATION}
     * （已含盔甲修饰与其他模组事件挂载），无属性实例时回退到逐件求和。
     */
    public static float total(Player player) {
        var instance = player.getAttribute(ThermalAttribute.THERMAL_INSULATION);
        if (instance != null) {
            return (float) Math.max(0.0F, Math.min(0.95F, instance.getValue()));
        }
        return fillFallback(player);
    }

    private static float fillFallback(Player player) {
        float sum = 0.0F;
        sum += piece(player, EquipmentSlot.HEAD);
        sum += piece(player, EquipmentSlot.CHEST);
        sum += piece(player, EquipmentSlot.LEGS);
        sum += piece(player, EquipmentSlot.FEET);
        return Math.min(sum, 0.95F);
    }

    /** 单件恒温比例（0~1），供悬停提示与体温计算共用。 */
    public static float pieceValue(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0.0F;
        }
        // 其他模组接口：物品自带恒温比例优先
        if (stack.getItem() instanceof ThermalInsulationProvider provider) {
            return Math.max(0.0F, Math.min(1.0F, provider.pastyear$thermalInsulation(stack)));
        }
        return vanillaPiece(stack);
    }

    private static float piece(Player player, EquipmentSlot slot) {
        return pieceValue(player.getItemBySlot(slot));
    }

    /** 按原版物品判断材质与单件恒温值。 */
    private static float vanillaPiece(ItemStack stack) {
        if (stack.is(Items.DIAMOND_HELMET) || stack.is(Items.DIAMOND_CHESTPLATE)
                || stack.is(Items.DIAMOND_LEGGINGS) || stack.is(Items.DIAMOND_BOOTS)) {
            return perPiece(0.70F);
        }
        if (stack.is(Items.NETHERITE_HELMET) || stack.is(Items.NETHERITE_CHESTPLATE)
                || stack.is(Items.NETHERITE_LEGGINGS) || stack.is(Items.NETHERITE_BOOTS)) {
            return perPiece(0.85F);
        }
        if (stack.is(Items.IRON_HELMET) || stack.is(Items.IRON_CHESTPLATE)
                || stack.is(Items.IRON_LEGGINGS) || stack.is(Items.IRON_BOOTS)) {
            return perPiece(0.40F);
        }
        if (stack.is(Items.CHAINMAIL_HELMET) || stack.is(Items.CHAINMAIL_CHESTPLATE)
                || stack.is(Items.CHAINMAIL_LEGGINGS) || stack.is(Items.CHAINMAIL_BOOTS)) {
            return perPiece(0.30F);
        }
        if (stack.is(Items.COPPER_HELMET) || stack.is(Items.COPPER_CHESTPLATE)
                || stack.is(Items.COPPER_LEGGINGS) || stack.is(Items.COPPER_BOOTS)) {
            return perPiece(0.20F);
        }
        if (stack.is(Items.GOLDEN_HELMET) || stack.is(Items.GOLDEN_CHESTPLATE)
                || stack.is(Items.GOLDEN_LEGGINGS) || stack.is(Items.GOLDEN_BOOTS)) {
            return perPiece(0.10F);
        }
        if (stack.is(Items.LEATHER_HELMET) || stack.is(Items.LEATHER_CHESTPLATE)
                || stack.is(Items.LEATHER_LEGGINGS) || stack.is(Items.LEATHER_BOOTS)) {
            return perPiece(0.05F);
        }
        if (stack.is(Items.TURTLE_HELMET)) {
            return perPiece(0.15F);
        }
        return 0.0F;
    }
}
