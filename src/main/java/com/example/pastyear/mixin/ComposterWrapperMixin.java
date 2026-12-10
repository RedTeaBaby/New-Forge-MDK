package com.example.pastyear.mixin;

import com.example.pastyear.ModItems;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.transfer.item.ComposterWrapper;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * NeoForge 的 {@link ComposterWrapper} 用能力（Capability）方式暴露堆肥桶产物，
 * 其内部常量 {@code BONE_MEAL} 在静态初始化时绑定 {@code Items.BONE_MEAL}。
 * 这里把该绑定改指模组堆肥，使模组化管道/物品栏抽取同样得到堆肥。
 * <p>该类只在首次查询方块能力时加载，此时物品注册表早已冻结，可安全取 DeferredItem。
 */
@Mixin(ComposterWrapper.class)
public abstract class ComposterWrapperMixin {

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/world/item/Items;BONE_MEAL:Lnet/minecraft/world/item/Item;",
                    opcode = Opcodes.GETSTATIC
            )
    )
    private static Item pastyear$compostForCapability() {
        return ModItems.COMPOST.get();
    }
}