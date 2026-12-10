package com.example.pastyear;

import java.util.function.Supplier;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 模组物品注册：番茄系食物、8 种作物的种子与产物、肥料、粉类与面包。
 * 大麦与小麦不可直接食用，须磨粉后烧制为面包。
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PastyearMod.MODID);

    // ---- 番茄 ----
    public static final DeferredItem<Item> TOMATO = ITEMS.registerSimpleItem("tomato",
            p -> p.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.6f).build())
                    .compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
    public static final DeferredItem<Item> COOKED_TOMATO = ITEMS.registerSimpleItem("cooked_tomato",
            p -> p.food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.8f).build()));
    public static final DeferredItem<Item> TOMATO_SEEDS = seed("tomato_seeds", () -> ModBlocks.TOMATO);

    // ---- 大麦（不可直接食用，磨粉后烧制） ----
    public static final DeferredItem<Item> BARLEY_SEEDS = seed("barley_seeds", () -> ModBlocks.BARLEY);
    public static final DeferredItem<Item> BARLEY = ITEMS.registerSimpleItem("barley",
            p -> p.compostable(ContextIntProviders.COMPOSTABLE_LOW));

    // ---- 黄豆 ----
    public static final DeferredItem<Item> SOY_SEEDS = seed("soy_seeds", () -> ModBlocks.SOY);
    public static final DeferredItem<Item> SOY = ITEMS.registerSimpleItem("soy",
            p -> p.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build())
                    .compostable(ContextIntProviders.COMPOSTABLE_LOW));

    // ---- 芜菁 ----
    public static final DeferredItem<Item> TURNIP_SEEDS = seed("turnip_seeds", () -> ModBlocks.TURNIP);
    public static final DeferredItem<Item> TURNIP = ITEMS.registerSimpleItem("turnip",
            p -> p.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4f).build())
                    .compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));

    // ---- 卷心菜 ----
    public static final DeferredItem<Item> CABBAGE_SEEDS = seed("cabbage_seeds", () -> ModBlocks.CABBAGE);
    public static final DeferredItem<Item> CABBAGE = ITEMS.registerSimpleItem("cabbage",
            p -> p.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4f).build())
                    .compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));

    // ---- 黍米 ----
    public static final DeferredItem<Item> BROOMCORN_SEEDS = seed("broomcorn_seeds", () -> ModBlocks.BROOMCORN);
    public static final DeferredItem<Item> BROOMCORN = ITEMS.registerSimpleItem("broomcorn",
            p -> p.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build()));

    // ---- 鹰嘴豆（原小扁豆） ----
    public static final DeferredItem<Item> CHICKPEA_SEEDS = seed("chickpea_seeds", () -> ModBlocks.CHICKPEA);
    public static final DeferredItem<Item> CHICKPEA = ITEMS.registerSimpleItem("chickpea",
            p -> p.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build())
                    .compostable(ContextIntProviders.COMPOSTABLE_LOW));

    // ---- 青稞（严寒作物，不可直接食用） ----
    public static final DeferredItem<Item> HIGHLAND_BARLEY_SEEDS = seed("highland_barley_seeds", () -> ModBlocks.HIGHLAND_BARLEY);
    public static final DeferredItem<Item> HIGHLAND_BARLEY = ITEMS.registerSimpleItem("highland_barley",
            p -> p.compostable(ContextIntProviders.COMPOSTABLE_LOW));

    // ---- 肥料 ----
    /** 堆肥：由原版堆肥桶产出（产物已由 mixin 从骨粉替换为本物品）。 */
    public static final DeferredItem<Item> COMPOST = ITEMS.registerSimpleItem("compost");
    public static final DeferredItem<Item> WOOD_ASH = ITEMS.registerSimpleItem("wood_ash",
            p -> p.compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));

    // ---- 腐烂食物 ----
    /** 食物新鲜度归零后的统一转化物，仅可作为堆肥使用，最大堆叠 64。 */
    public static final DeferredItem<Item> ROTTEN_FOOD = ITEMS.registerSimpleItem("rotten_food",
            p -> p.stacksTo(64).compostable(ContextIntProviders.COMPOSTABLE_ALWAYS_ADD_ONE));

    // ---- 料理方块物品 ----
    public static final DeferredItem<BlockItem> MILLSTONE =
            ITEMS.registerSimpleBlockItem("millstone", ModBlocks.MILLSTONE);

    // ---- 粉类与面包（小麦磨面粉，烧制得面包；其余谷物同理） ----
    public static final DeferredItem<Item> FLOUR = ITEMS.registerSimpleItem("flour");
    public static final DeferredItem<Item> BARLEY_FLOUR = ITEMS.registerSimpleItem("barley_flour");
    public static final DeferredItem<Item> BROOMCORN_FLOUR = ITEMS.registerSimpleItem("broomcorn_flour");
    public static final DeferredItem<Item> HIGHLAND_FLOUR = ITEMS.registerSimpleItem("highland_flour");

    public static final DeferredItem<Item> BARLEY_BREAD = bread("barley_bread");
    public static final DeferredItem<Item> BROOMCORN_BREAD = bread("broomcorn_bread");

    // ---- 青稞饼（4 青稞粉 + 水 → 饼胚，烤制得饼） ----
    public static final DeferredItem<Item> HIGHLAND_DOUGH = ITEMS.registerSimpleItem("highland_dough");
    public static final DeferredItem<Item> HIGHLAND_CAKE = ITEMS.registerSimpleItem("highland_cake",
            p -> p.food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.7f).build()));

    // ---- 料理 ----
    public static final DeferredItem<Item> PORRIDGE_BARLEY = dish("porridge_barley", 5, 0.6F);
    public static final DeferredItem<Item> STEW_SOY_PORK = dish("stew_soy_pork", 7, 0.8F);
    public static final DeferredItem<Item> SALAD_CABBAGE_FRUIT = dish("salad_cabbage_fruit", 4, 0.3F);
    public static final DeferredItem<Item> RICE_BROOMCORN_CHICKEN = dish("rice_broomcorn_chicken", 7, 0.8F);
    public static final DeferredItem<Item> STEW_TOMATO_COD = dish("stew_tomato_cod", 6, 0.6F);
    public static final DeferredItem<Item> PORRIDGE_FERMENTED_MILK = dish("porridge_fermented_milk", 5, 0.6F);
    /** 大杂烩：任意蔬菜 + 肉类 + 牛奶 + 任意谷物 + 任意水果合成；饱食度 6，食用回复生命 10 点并五维各 +10。 */
    public static final DeferredItem<Item> BIG_PLATTER = ITEMS.registerSimpleItem("big_platter",
            p -> p.food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.8f).build())
                    .usingConvertsTo(Items.BOWL));

    // ---- 体温食物（冰棒 / 可可果浆 / 热可可） ----
    /** 冰棒：木棍 + 冰 + 任意水果；饱食度 2，食用降温（下限不低于寒冷一档阈值）。 */
    public static final DeferredItem<Item> POPSICLE = ITEMS.registerSimpleItem("popsicle",
            p -> p.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build()));
    /** 可可果浆：可可豆 + 水瓶 ×3（不返还），烤制为热可可；不可直接食用。 */
    public static final DeferredItem<Item> COCOA_PULP = ITEMS.registerSimpleItem("cocoa_pulp");
    /** 热可可：烤制可可果浆；饱食度 2，食用回暖（上限不超过燥热一档阈值）；饮用音效。 */
    public static final DeferredItem<Item> HOT_COCOA = ITEMS.registerSimpleItem("hot_cocoa",
            p -> p.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build(),
                    net.minecraft.world.item.component.Consumables.DEFAULT_DRINK));

    /** 牛奶瓶：手持玻璃瓶挤奶获得（与挤奶桶同一判定），饮用补乳制品营养；喝用药水音效，饮用后返还玻璃瓶。 */
    public static final DeferredItem<Item> MILK_BOTTLE = ITEMS.registerSimpleItem("milk_bottle",
            p -> p.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build(),
                            net.minecraft.world.item.component.Consumables.DEFAULT_DRINK)
                    .usingConvertsTo(Items.GLASS_BOTTLE));

    // ---- 野生植株方块物品（创造模式可取，便于摆放/查看） ----
    public static final DeferredItem<BlockItem> WILD_BARLEY =
            ITEMS.registerSimpleBlockItem("wild_barley", ModBlocks.WILD_BARLEY);
    public static final DeferredItem<BlockItem> WILD_SOY =
            ITEMS.registerSimpleBlockItem("wild_soy", ModBlocks.WILD_SOY);
    public static final DeferredItem<BlockItem> WILD_TURNIP =
            ITEMS.registerSimpleBlockItem("wild_turnip", ModBlocks.WILD_TURNIP);
    public static final DeferredItem<BlockItem> WILD_CABBAGE =
            ITEMS.registerSimpleBlockItem("wild_cabbage", ModBlocks.WILD_CABBAGE);
    public static final DeferredItem<BlockItem> WILD_BROOMCORN =
            ITEMS.registerSimpleBlockItem("wild_broomcorn", ModBlocks.WILD_BROOMCORN);
    public static final DeferredItem<BlockItem> WILD_TOMATO =
            ITEMS.registerSimpleBlockItem("wild_tomato", ModBlocks.WILD_TOMATO);
    public static final DeferredItem<BlockItem> WILD_CHICKPEA =
            ITEMS.registerSimpleBlockItem("wild_chickpea", ModBlocks.WILD_CHICKPEA);
    public static final DeferredItem<BlockItem> WILD_HIGHLAND_BARLEY =
            ITEMS.registerSimpleBlockItem("wild_highland_barley", ModBlocks.WILD_HIGHLAND_BARLEY);

    private ModItems() {
    }

    private static DeferredItem<Item> seed(String name, Supplier<DeferredBlock<Block>> block) {
        return ITEMS.registerItem(name, p -> new BlockItem(block.get().get(),
                p.useItemDescriptionPrefix().compostable(ContextIntProviders.COMPOSTABLE_LOW)));
    }

    private static DeferredItem<Item> bread(String name) {
        return ITEMS.registerSimpleItem(name, p -> p
                .food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6f).build()));
    }

    private static DeferredItem<Item> dish(String name, int nutrition, float saturation) {
        return ITEMS.registerSimpleItem(name, p -> p
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())
                .usingConvertsTo(Items.BOWL));
    }
}
