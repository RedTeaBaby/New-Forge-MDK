package com.example.pastyear;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/**
 * 耕地肥力：成熟收割扣减、堆肥/草木灰右键补充、锄头右键查看。
 */
@EventBusSubscriber(modid = PastyearMod.MODID)
public final class FertilityHandler {
    private FertilityHandler() {
    }

    @SubscribeEvent
    public static void onCropHarvest(BreakBlockEvent event) {
        if (!PastyearConfig.ENABLE_FERTILITY.get()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockState state = event.getState();
        if (!(state.getBlock() instanceof CropBlock crop) || crop.getAge(state) < crop.getMaxAge()) {
            return;
        }
        String key = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        int[] delta = consumeFor(key);
        if (delta == null) {
            return;
        }
        FertilityData data = FertilityData.get(level);
        boolean low = data.isLow(event.getPos().below());
        data.add(event.getPos().below(), delta[0], delta[1], delta[2]);

        // 肥力充足稳定掉种子；肥力不足时种子掉率减半
        ItemStack seed = seedFor(key);
        if (!seed.isEmpty() && (!low || level.getRandom().nextFloat() < 0.5F)) {
            Block.popResource(level, event.getPos(), seed);
        }
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!PastyearConfig.ENABLE_FERTILITY.get()) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        ItemStack stack = event.getItemStack();

        // 肥料点作物：不作用于植株，仅聊天栏提示“用于土地而非植株”
        if (!state.is(Blocks.FARMLAND) && state.getBlock() instanceof CropBlock
                && (stack.is(ModItems.COMPOST.get()) || stack.is(ModItems.ROTTEN_FOOD.get())
                        || stack.is(ModItems.WOOD_ASH.get()))) {
            if (!level.isClientSide()) {
                ServerPlayer player = (ServerPlayer) event.getEntity();
                player.sendSystemMessage(Component.translatable("pastyear.msg.fertilizer.soil_only"));
            }
            event.setCanceled(true);
            return;
        }

        if (level.isClientSide() || !state.is(Blocks.FARMLAND)) {
            return;
        }
        ServerLevel server = (ServerLevel) level;
        FertilityData data = FertilityData.get(server);

        if (stack.is(ModItems.COMPOST.get())) {
            data.add(pos, 15, 10, 10);
            stack.shrink(1);
            event.setCanceled(true);
            AdvancementHelper.grant((ServerPlayer) event.getEntity(), "fertilize", "fertilized");
        } else if (stack.is(ModItems.ROTTEN_FOOD.get())) {
            // 腐烂食物仅可作为堆肥使用
            data.add(pos, 12, 8, 8);
            stack.shrink(1);
            event.setCanceled(true);
        } else if (stack.is(ModItems.WOOD_ASH.get())) {
            data.add(pos, 0, 18, 12);
            stack.shrink(1);
            event.setCanceled(true);
        } else if (stack.is(ItemTags.HOES)) {
            int[] f = data.get(pos);
            ((ServerPlayer) event.getEntity()).sendOverlayMessage(
                    Component.literal("N: " + f[0] + "  P: " + f[1] + "  K: " + f[2]));
            event.setCanceled(true);
        }
    }

    /** 肥料入土后的 NPK 增量（与 onRightClick 施肥一致）；非肥料返回 null。 */
    public static int[] npkFor(ItemStack stack) {
        if (stack.is(ModItems.COMPOST.get())) {
            return new int[]{15, 10, 10};
        }
        if (stack.is(ModItems.ROTTEN_FOOD.get())) {
            return new int[]{12, 8, 8};
        }
        if (stack.is(ModItems.WOOD_ASH.get())) {
            return new int[]{0, 18, 12};
        }
        return null;
    }

    /** 收割肥力变化：禾谷 / 块根 / 豆科。 */
    private static int[] consumeFor(String cropKey) {
        return switch (cropKey) {
            case "minecraft:wheat", "pastyear:barley", "pastyear:broomcorn",
                 "pastyear:highland_barley" -> new int[]{-12, -4, -4};
            case "minecraft:potatoes", "minecraft:carrots", "minecraft:beetroots",
                 "pastyear:turnip", "pastyear:cabbage", "pastyear:tomato" -> new int[]{-6, -6, -6};
            case "pastyear:soy", "pastyear:chickpea" -> new int[]{8, -5, -5};
            default -> null;
        };
    }

    private static ItemStack seedFor(String cropKey) {
        Item seed = switch (cropKey) {
            case "pastyear:barley" -> ModItems.BARLEY_SEEDS.get();
            case "pastyear:soy" -> ModItems.SOY_SEEDS.get();
            case "pastyear:turnip" -> ModItems.TURNIP_SEEDS.get();
            case "pastyear:cabbage" -> ModItems.CABBAGE_SEEDS.get();
            case "pastyear:broomcorn" -> ModItems.BROOMCORN_SEEDS.get();
            case "pastyear:tomato" -> ModItems.TOMATO_SEEDS.get();
            case "pastyear:chickpea" -> ModItems.CHICKPEA_SEEDS.get();
            case "pastyear:highland_barley" -> ModItems.HIGHLAND_BARLEY_SEEDS.get();
            default -> null;
        };
        return seed == null ? ItemStack.EMPTY : new ItemStack(seed);
    }
}
