package com.example.pastyear.mixin;

import com.example.pastyear.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.ComposterBlock;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 把原版堆肥桶的产物由骨粉换成模组堆肥。
 * <p>覆盖两条路径：
 * <ul>
 *   <li>{@code extractProduce}：玩家空手右键取出的掉落物；</li>
 *   <li>{@code getContainer}：漏斗/容器访问时构建的 OutputContainer 内容物。</li>
 * </ul>
 */
@Mixin(ComposterBlock.class)
public abstract class ComposterBlockMixin {

    @Redirect(
            method = "extractProduce",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/item/Items;BONE_MEAL:Lnet/minecraft/world/item/Item;",
                    opcode = Opcodes.GETSTATIC
            )
    )
    private static Item pastyear$compostFromExtractProduce() {
        return ModItems.COMPOST.get();
    }

    @Redirect(
            method = "getContainer",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/item/Items;BONE_MEAL:Lnet/minecraft/world/item/Item;",
                    opcode = Opcodes.GETSTATIC
            )
    )
    private Item pastyear$compostFromGetContainer() {
        return ModItems.COMPOST.get();
    }
}