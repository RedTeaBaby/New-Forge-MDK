package com.example.pastyear;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.HolderSet;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;

/**
 * 新鲜度合并配方：两个同类（同一物品）食物放入工作台，
 * 合成后取两者腐败值的中位数，合并为一个堆叠。
 * 属于原版合成类型（RecipeType.CRAFTING），序列化器为 pastyear:rot_merge，
 * 因此 JEI 与配方书都能直接识别。
 */
public final class RotMergeRecipe implements CraftingRecipe {

    /** 用于 JEI 显示的可合并食物标签。 */
    public static final TagKey<Item> MERGEABLE =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(PastyearMod.MODID, "rot_mergeable"));

    /** 配方序列化器注册 id（配方 JSON 的 "type" 字段）。 */
    public static final Identifier SERIALIZER_ID =
            Identifier.fromNamespaceAndPath(PastyearMod.MODID, "rot_merge");

    public static final MapCodec<RotMergeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    Recipe.CommonInfo.MAP_CODEC.forGetter(o -> o.commonInfo),
                    CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(o -> o.bookInfo)
            ).apply(i, RotMergeRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, RotMergeRecipe> STREAM_CODEC =
            StreamCodec.composite(
                    Recipe.CommonInfo.STREAM_CODEC, o -> o.commonInfo,
                    CraftingRecipe.CraftingBookInfo.STREAM_CODEC, o -> o.bookInfo,
                    RotMergeRecipe::new);

    public static final RecipeSerializer<RotMergeRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final Recipe.CommonInfo commonInfo;
    private final CraftingRecipe.CraftingBookInfo bookInfo;

    public RotMergeRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo) {
        this.commonInfo = commonInfo;
        this.bookInfo = bookInfo;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack first = null;
        ItemStack second = null;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            if (first == null) {
                first = stack;
            } else if (second == null) {
                second = stack;
            } else {
                return false;
            }
        }
        if (first == null || second == null) {
            return false;
        }
        if (!first.typeHolder().equals(second.typeHolder())) {
            return false;
        }
        // 不可堆叠的食物（如汤类）无法合并
        if (first.getMaxStackSize() < 2) {
            return false;
        }
        return first.has(DataComponents.FOOD) && second.has(DataComponents.FOOD);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack first = null;
        ItemStack second = null;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            if (first == null) {
                first = stack;
            } else {
                second = stack;
            }
        }
        if (first == null || second == null) {
            return ItemStack.EMPTY;
        }
        int rotA = first.getOrDefault(ModDataComponents.ROT.get(), 100);
        int rotB = second.getOrDefault(ModDataComponents.ROT.get(), 100);
        // 每次合成从两个槽各消耗 1 个（原版合成规则），故产出恒为 2，避免刷物品
        ItemStack result = new ItemStack(first.getItem(), 2);
        result.set(ModDataComponents.ROT.get(), Math.round((rotA + rotB) / 2.0F));
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        return NonNullList.withSize(input.size(), ItemStack.EMPTY);
    }

    @Override
    public RecipeSerializer<? extends CraftingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<CraftingRecipe> getType() {
        // 原版合成类型：工作台/配方书按 RecipeType.CRAFTING 查找
        return RecipeType.CRAFTING;
    }

    @Override
    public PlacementInfo placementInfo() {
        // 两个可合并食物槽位；标签未加载时回退为任意食物
        HolderSet<Item> set = tagSet();
        Ingredient ingredient = set.isBound() && set.size() > 0
                ? Ingredient.of(set)
                : Ingredient.of(Items.WHEAT);
        return PlacementInfo.create(List.of(ingredient, ingredient));
    }

    @Override
    public boolean showNotification() {
        return commonInfo.showNotification();
    }

    @Override
    public String group() {
        return bookInfo.group();
    }

    @Override
    public CraftingBookCategory category() {
        return bookInfo.category();
    }

    @Override
    public List<RecipeDisplay> display() {
        SlotDisplay slot = new SlotDisplay.TagSlotDisplay(tagSet());
        return List.of(new ShapelessCraftingRecipeDisplay(
                List.of(slot, slot),
                slot,
                new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)));
    }

    private static HolderSet<Item> tagSet() {
        return BuiltInRegistries.ITEM.getTags()
                .filter(named -> MERGEABLE.location().equals(named.key().location()))
                .findFirst()
                .<HolderSet<Item>>map(named -> named)
                .orElseGet(HolderSet::empty);
    }
}
