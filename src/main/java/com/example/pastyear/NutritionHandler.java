package com.example.pastyear;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 五维营养：进食加值、每日衰减、三档奖惩；并处理食物新鲜度腐烂。
 */
@EventBusSubscriber(modid = PastyearMod.MODID)
public final class NutritionHandler {
    private static final Identifier HEALTH_ID = Identifier.fromNamespaceAndPath(PastyearMod.MODID, "nutrition_health");
    private static final Identifier ATTACK_ID = Identifier.fromNamespaceAndPath(PastyearMod.MODID, "nutrition_attack");
    private static final Identifier MINING_ID = Identifier.fromNamespaceAndPath(PastyearMod.MODID, "nutrition_mining");

    private NutritionHandler() {
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getItem();
        if (!stack.has(DataComponents.FOOD) || !PastyearConfig.ENABLE_NUTRITION.get()) {
            return;
        }

        int rot = stack.getOrDefault(ModDataComponents.ROT.get(), 100);
        float factor = 1.0F;
        if (PastyearConfig.ENABLE_FOOD_ROT.get()) {
            if (rot >= 75) {
                factor = 1.0F;
            } else if (rot >= 25) {
                factor = 0.5F;
            } else {
                factor = 0.0F;
                player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
                player.hurtServer((ServerLevel) player.level(), player.damageSources().magic(), 2.0F);
            }
        }

        int[] gains = gainsFor(stack);
        NutritionData.get(((ServerLevel) player.level()).getServer().overworld())
                .add(player.getUUID(), gains, factor);

        // 青稞饼：食用获得 1 分钟抗性
        if (stack.is(ModItems.HIGHLAND_CAKE.get())) {
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 0));
        }
        // 金苹果 30 秒、附魔金苹果 60 秒冷热不侵
        if (stack.is(net.minecraft.world.item.Items.GOLDEN_APPLE)) {
            player.addEffect(new MobEffectInstance(TempEffects.IMMUNE, 600, 0));
        } else if (stack.is(net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE)) {
            player.addEffect(new MobEffectInstance(TempEffects.IMMUNE, 1200, 0));
        }
        // 大杂烩：食用后回复 10 点生命（饱食度 6 与五维增益已在物品/营养表定义）
        if (stack.is(ModItems.BIG_PLATTER.get())) {
            player.heal(10.0F);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        NutritionData data = NutritionData.get(level.getServer().overworld());

        if (PastyearConfig.ENABLE_NUTRITION.get()) {
            // 与季节同源：使用主世界时钟，/time 指令推进时间也会结算营养衰减
            long day = SeasonClock.clockTicks(level) / Math.max(1, PastyearConfig.DAY_TICKS.get());
            if (data.decay(player.getUUID(), day)) {
                applyTier(player, data.tier(player.getUUID()));
            }
            if (player.tickCount % 20 == 0) {
                applyTier(player, data.tier(player.getUUID()));
            }
            applyTierEffects(player, data.tier(player.getUUID()));
        }

        if (PastyearConfig.ENABLE_FOOD_ROT.get()) {
            settleRot(player, level, data);
        }
    }

    /**
     * 食物腐败按游戏日出/日落结算：夏季每个游戏日结算两次（日出与日落），
     * 春秋两季每个游戏日只结算一次（日出），冬季不结算。
     */
    private static void settleRot(ServerPlayer player, ServerLevel level, NutritionData data) {
        long halfDay = Math.max(1, PastyearConfig.DAY_TICKS.get() / 2L);
        long halfIndex = SeasonClock.clockTicks(level) / halfDay;
        long last = data.getRotHalfDay(player.getUUID());
        if (last < 0) {
            data.setRotHalfDay(player.getUUID(), halfIndex);
            return;
        }
        if (halfIndex <= last) {
            return;
        }
        int season = SeasonClock.season(level);
        boolean settle;
        if (season == SeasonClock.SUMMER) {
            settle = true;
        } else if (season == SeasonClock.SPRING || season == SeasonClock.AUTUMN) {
            // 仅每个游戏日的日出（半日序号为偶数）结算一次
            settle = halfIndex % 2 == 0;
        } else {
            settle = false;
        }
        if (settle) {
            decayInventory(player, level);
        }
        data.setRotHalfDay(player.getUUID(), halfIndex);
    }

    /** 均衡：自然恢复速度约 +25%；轻度失衡：饥饿消耗约 +20%。 */
    private static void applyTierEffects(ServerPlayer player, int tier) {
        if (tier == 1 && player.tickCount % 80 == 0
                && player.getFoodData().getFoodLevel() >= 18
                && player.getHealth() < player.getMaxHealth()) {
            player.heal(0.25F);
        }
        if (tier == 2 && player.tickCount % 20 == 0) {
            player.getFoodData().addExhaustion(0.02F);
        }
    }

    private static void applyTier(ServerPlayer player, int tier) {        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            if (tier == 1) {
                health.addOrUpdateTransientModifier(new AttributeModifier(HEALTH_ID, 4.0,
                        AttributeModifier.Operation.ADD_VALUE));
            } else if (tier == 3) {
                health.addOrUpdateTransientModifier(new AttributeModifier(HEALTH_ID, -10.0,
                        AttributeModifier.Operation.ADD_VALUE));
            } else {
                health.removeModifier(HEALTH_ID);
            }
        }
        boolean critical = tier == 3;
        applySpeed(player, Attributes.ATTACK_SPEED, ATTACK_ID, critical ? -0.15 : 0.0);
        applySpeed(player, Attributes.MINING_EFFICIENCY, MINING_ID, critical ? -0.15 : 0.0);
    }

    private static void applySpeed(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                   Identifier id, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (amount == 0.0) {
            instance.removeModifier(id);
        } else {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void decayInventory(ServerPlayer player, ServerLevel level) {
        int base = Math.max(1, PastyearConfig.ROT_SETTLEMENT_AMOUNT.get());
        var random = level.getRandom();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.has(DataComponents.FOOD)) {
                continue;
            }
            int rot = stack.getOrDefault(ModDataComponents.ROT.get(), 100);
            if (rot <= 0) {
                continue;
            }
            // 每次结算的衰减量在 [base/2, base*3/2] 内随机，避免固定值
            int half = Math.max(1, base / 2);
            int delta = half + random.nextInt(Math.max(1, base * 3 / 2 - half + 1));
            int next = Math.max(0, rot - delta);
            if (next == 0) {
                // 腐败程度归零：统一转化为腐烂食物
                ItemStack rotten = new ItemStack(ModItems.ROTTEN_FOOD.get(), stack.getCount());
                player.getInventory().setItem(i, rotten);
            } else {
                stack.set(ModDataComponents.ROT.get(), next);
            }
        }
    }

    /** 食物对应的五维营养增量；悬停提示也复用此表。 */
    static int[] gainsFor(ItemStack stack) {
        int[] gains = new int[NutritionData.COUNT];
        Item item = stack.getItem();
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        switch (id) {
            case "minecraft:bread", "pastyear:broomcorn", "pastyear:barley_bread",
                 "pastyear:broomcorn_bread" -> gains[NutritionData.GRAIN] = 10;
            case "pastyear:highland_cake" -> gains[NutritionData.GRAIN] = 10;
            case "minecraft:cooked_porkchop", "minecraft:cooked_beef", "minecraft:cooked_chicken",
                 "minecraft:cooked_cod", "minecraft:cooked_salmon", "minecraft:egg",
                 "pastyear:soy", "pastyear:chickpea" -> gains[NutritionData.PROTEIN] = 10;
            case "minecraft:apple", "minecraft:sweet_berries" -> gains[NutritionData.FRUIT] = 10;
            case "minecraft:carrot", "minecraft:beetroot", "pastyear:tomato",
                 "pastyear:cooked_tomato", "pastyear:turnip", "pastyear:cabbage" ->
                    gains[NutritionData.VEGETABLE] = 10;
            case "minecraft:milk_bucket" -> gains[NutritionData.DAIRY] = 10;
            case "minecraft:rabbit_stew" -> {
                gains[NutritionData.PROTEIN] = 10;
                gains[NutritionData.VEGETABLE] = 10;
            }
            case "minecraft:mushroom_stew", "minecraft:beetroot_soup" ->
                    gains[NutritionData.VEGETABLE] = 10;
            case "minecraft:golden_apple" -> {
                // 金苹果：五维各 +10
                for (int i = 0; i < NutritionData.COUNT; i++) {
                    gains[i] = 10;
                }
            }
            case "minecraft:enchanted_golden_apple" -> {
                // 附魔金苹果：五维各 +20
                for (int i = 0; i < NutritionData.COUNT; i++) {
                    gains[i] = 20;
                }
            }
            case "pastyear:big_platter" -> {
                // 大杂烩：五维各 +10（饱食度与生命在物品定义处配置）
                for (int i = 0; i < NutritionData.COUNT; i++) {
                    gains[i] = 10;
                }
            }
            case "pastyear:popsicle" -> gains[NutritionData.FRUIT] = 5;
            case "pastyear:milk_bottle" -> gains[NutritionData.DAIRY] = 10;
            case "minecraft:golden_carrot" -> gains[NutritionData.FRUIT] = 10;
            case "pastyear:porridge_barley" -> {
                gains[NutritionData.GRAIN] = 10;
                gains[NutritionData.VEGETABLE] = 10;
            }
            case "pastyear:stew_soy_pork" -> gains[NutritionData.PROTEIN] = 10;
            case "pastyear:salad_cabbage_fruit" -> {
                gains[NutritionData.VEGETABLE] = 10;
                gains[NutritionData.FRUIT] = 10;
            }
            case "pastyear:rice_broomcorn_chicken" -> {
                gains[NutritionData.GRAIN] = 10;
                gains[NutritionData.PROTEIN] = 10;
                gains[NutritionData.VEGETABLE] = 10;
            }
            case "pastyear:stew_tomato_cod" -> {
                gains[NutritionData.VEGETABLE] = 10;
                gains[NutritionData.PROTEIN] = 10;
            }
            case "pastyear:porridge_fermented_milk" -> {
                gains[NutritionData.GRAIN] = 10;
                gains[NutritionData.DAIRY] = 10;
            }
            default -> {
            }
        }
        // 原版通用标签兜底：任何带分类标签的食物都能补给对应营养
        if (stack.is(Tags.Items.FOODS_FRUIT)) {
            gains[NutritionData.FRUIT] = Math.max(gains[NutritionData.FRUIT], 10);
        }
        if (stack.is(Tags.Items.FOODS_VEGETABLE) || stack.is(Tags.Items.FOODS_SOUP)) {
            gains[NutritionData.VEGETABLE] = Math.max(gains[NutritionData.VEGETABLE], 10);
        }
        if (stack.is(Tags.Items.FOODS_BERRY)) {
            gains[NutritionData.FRUIT] = Math.max(gains[NutritionData.FRUIT], 10);
        }
        if (stack.is(Tags.Items.FOODS_BREAD) || stack.is(Tags.Items.FOODS_COOKIE)
                || stack.is(Tags.Items.FOODS_PIE)) {
            gains[NutritionData.GRAIN] = Math.max(gains[NutritionData.GRAIN], 10);
        }
        if (stack.is(Tags.Items.FOODS_RAW_MEAT) || stack.is(Tags.Items.FOODS_COOKED_MEAT)
                || stack.is(Tags.Items.FOODS_RAW_FISH) || stack.is(Tags.Items.FOODS_COOKED_FISH)) {
            gains[NutritionData.PROTEIN] = Math.max(gains[NutritionData.PROTEIN], 10);
        }
        // 仍未归类的食物按基础热量计（谷物 +5），保证任何食物都能补营养
        boolean any = false;
        for (int gain : gains) {
            if (gain > 0) {
                any = true;
                break;
            }
        }
        if (!any) {
            gains[NutritionData.GRAIN] = 5;
        }
        return gains;
    }
}
