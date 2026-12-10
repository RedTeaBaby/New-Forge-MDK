package com.example.pastyear;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemUtils;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * 牛奶瓶挤奶：手持玻璃瓶右键成年奶牛/哞菇（与挤奶桶同一判定，走 AbstractCow 基类），
 * 玻璃瓶替换为牛奶瓶。仅主手生效；客户端仅做手臂摆动同步，实际替换在服务端。
 */
@EventBusSubscriber(modid = PastyearMod.MODID)
public final class MilkBottleHandler {
    private MilkBottleHandler() {
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!(event.getTarget() instanceof AbstractCow cow) || cow.isBaby()) {
            return;
        }
        if (!event.getItemStack().is(Items.GLASS_BOTTLE)) {
            return;
        }
        // 阻止后续普通交互，返回 SUCCESS 播放挤奶成功动画
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (event.getLevel().isClientSide()) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.getEntity();
        ItemStack filled = ItemUtils.createFilledResult(
                event.getItemStack(), player, new ItemStack(ModItems.MILK_BOTTLE.get()));
        player.setItemInHand(InteractionHand.MAIN_HAND, filled);
        cow.playSound(SoundEvents.COW_MILK, 1.0F, 1.0F);
    }
}
