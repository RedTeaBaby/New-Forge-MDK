package com.example.pastyear.mixin;

import com.example.pastyear.ModItems;
import net.minecraft.world.item.Item;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 漏斗从堆肥桶下方抽取产物时，{@code canTakeItemThroughFace} 会校验物品是否为骨粉。
 * 这里把该判据重定向到模组堆肥，保证漏斗拿到的是堆肥而不是骨粉。
 */
@Mixin(targets = "net.minecraft.world.level.block.ComposterBlock$OutputContainer")
public abstract class ComposterOutputContainerMixin {

    @Redirect(
            method = "canTakeItemThroughFace",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/item/Items;BONE_MEAL:Lnet/minecraft/world/item/Item;",
                    opcode = Opcodes.GETSTATIC
            )
    )
    private Item pastyear$compostFromCanTake() {
        return ModItems.COMPOST.get();
    }
}