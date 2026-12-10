package com.example.pastyear;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 恒温值接口：其他模组可让物品实现本接口，为玩家提供单件装备的恒温比例。
 * 返回值范围 0~1，表示该件装备抵消外界温度偏差的比例（0.175 ≈ 钻石单件）。
 */
public interface ThermalInsulationProvider {
    float pastyear$thermalInsulation(ItemStack stack);
}
