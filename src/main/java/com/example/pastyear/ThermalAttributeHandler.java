package com.example.pastyear;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

/**
 * 为原版盔甲挂载恒温属性修饰：tooltip 中与护甲值、击退抗性同区显示，
 * 数值与 {@link ThermalInsulation#pieceValue} 一致（整套比例/4）。
 * 其他模组物品可实现 {@link ThermalInsulationProvider} 走同一入口。
 */
@EventBusSubscriber(modid = PastyearMod.MODID)
public final class ThermalAttributeHandler {
    private ThermalAttributeHandler() {
    }

    @SubscribeEvent
    public static void onItemAttributeModifier(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        float value = ThermalInsulation.pieceValue(stack);
        if (value <= 0.0F) {
            return;
        }
        EquipmentSlotGroup group = slotGroupFor(stack);
        if (group == null) {
            return;
        }
        event.addModifier(ThermalAttribute.THERMAL_INSULATION,
                new AttributeModifier(ThermalAttribute.modifierId(), value, AttributeModifier.Operation.ADD_VALUE),
                group);
    }

    private static EquipmentSlotGroup slotGroupFor(ItemStack stack) {
        // 按物品判断槽位（与护甲注册一致）
        if (stack.is(Items.DIAMOND_HELMET) || stack.is(Items.NETHERITE_HELMET) || stack.is(Items.IRON_HELMET)
                || stack.is(Items.CHAINMAIL_HELMET) || stack.is(Items.COPPER_HELMET) || stack.is(Items.GOLDEN_HELMET)
                || stack.is(Items.LEATHER_HELMET) || stack.is(Items.TURTLE_HELMET)) {
            return EquipmentSlotGroup.HEAD;
        }
        if (stack.is(Items.DIAMOND_CHESTPLATE) || stack.is(Items.NETHERITE_CHESTPLATE) || stack.is(Items.IRON_CHESTPLATE)
                || stack.is(Items.CHAINMAIL_CHESTPLATE) || stack.is(Items.COPPER_CHESTPLATE) || stack.is(Items.GOLDEN_CHESTPLATE)
                || stack.is(Items.LEATHER_CHESTPLATE)) {
            return EquipmentSlotGroup.CHEST;
        }
        if (stack.is(Items.DIAMOND_LEGGINGS) || stack.is(Items.NETHERITE_LEGGINGS) || stack.is(Items.IRON_LEGGINGS)
                || stack.is(Items.CHAINMAIL_LEGGINGS) || stack.is(Items.COPPER_LEGGINGS) || stack.is(Items.GOLDEN_LEGGINGS)
                || stack.is(Items.LEATHER_LEGGINGS)) {
            return EquipmentSlotGroup.LEGS;
        }
        if (stack.is(Items.DIAMOND_BOOTS) || stack.is(Items.NETHERITE_BOOTS) || stack.is(Items.IRON_BOOTS)
                || stack.is(Items.CHAINMAIL_BOOTS) || stack.is(Items.COPPER_BOOTS) || stack.is(Items.GOLDEN_BOOTS)
                || stack.is(Items.LEATHER_BOOTS)) {
            return EquipmentSlotGroup.FEET;
        }
        // 其他模组盔甲：按 EQUIPPABLE 槽位回退
        var equippable = stack.get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
        if (equippable != null) {
            EquipmentSlot slot = equippable.slot();
            return switch (slot) {
                case HEAD -> EquipmentSlotGroup.HEAD;
                case CHEST -> EquipmentSlotGroup.CHEST;
                case LEGS -> EquipmentSlotGroup.LEGS;
                case FEET -> EquipmentSlotGroup.FEET;
                default -> null;
            };
        }
        return null;
    }
}
