package com.example.pastyear;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * 磨盘：手持谷物右键磨成对应粉类。
 * 小麦→面粉、大麦→大麦粉、黍米→黍米粉、青稞→青稞粉。
 */
@EventBusSubscriber(modid = PastyearMod.MODID)
public final class CookingHandler {
    private CookingHandler() {
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        ItemStack result = null;
        if (held.is(Items.WHEAT)) {
            held.shrink(1);
            result = new ItemStack(ModItems.FLOUR.get());
        } else if (held.is(ModItems.BARLEY.get())) {
            held.shrink(1);
            result = new ItemStack(ModItems.BARLEY_FLOUR.get());
        } else if (held.is(ModItems.BROOMCORN.get())) {
            held.shrink(1);
            result = new ItemStack(ModItems.BROOMCORN_FLOUR.get());
        } else if (held.is(ModItems.HIGHLAND_BARLEY.get())) {
            held.shrink(1);
            result = new ItemStack(ModItems.HIGHLAND_FLOUR.get());
        }
        if (result == null) {
            return;
        }
        give(player, result);

        // 研磨反馈：磨石音 + 灰色烟尘粒子（在右键位置）
        var level = event.getLevel();
        var pos = event.getPos();
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.GRINDSTONE_USE,
                net.minecraft.sounds.SoundSource.BLOCKS, 0.6F, 0.9F);
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    4, 0.25, 0.15, 0.25, 0.02);
        }
    }

    private static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
    }
}