package com.example.pastyear;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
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
 * 青稞饼胚配方：4 个青稞粉 + 1 个水容器（水桶或水瓶）。
 * 合成后返还水桶 / 玻璃瓶（水瓶没有原版合成余留物，需在此处理）。
 * 属原版合成类型，JEI 与配方书可直接识别。
 */
public final class WetDoughRecipe implements CraftingRecipe {

    public static final Identifier SERIALIZER_ID =
            Identifier.fromNamespaceAndPath(PastyearMod.MODID, "wet_dough");

    public static final MapCodec<WetDoughRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    Recipe.CommonInfo.MAP_CODEC.forGetter(o -> o.commonInfo),
                    CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(o -> o.bookInfo)
            ).apply(i, WetDoughRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, WetDoughRecipe> STREAM_CODEC =
            StreamCodec.composite(
                    Recipe.CommonInfo.STREAM_CODEC, o -> o.commonInfo,
                    CraftingRecipe.CraftingBookInfo.STREAM_CODEC, o -> o.bookInfo,
                    WetDoughRecipe::new);

    public static final RecipeSerializer<WetDoughRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final Recipe.CommonInfo commonInfo;
    private final CraftingRecipe.CraftingBookInfo bookInfo;

    public WetDoughRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo) {
        this.commonInfo = commonInfo;
        this.bookInfo = bookInfo;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        int flour = 0;
        int water = 0;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ModItems.HIGHLAND_FLOUR.get())) {
                flour++;
            } else if (isWaterContainer(stack)) {
                water++;
            } else {
                return false;
            }
        }
        return flour == 4 && water == 1;
    }

    /** 水桶，或装水的药水瓶。 */
    private static boolean isWaterContainer(ItemStack stack) {
        if (stack.is(Items.WATER_BUCKET)) {
            return true;
        }
        if (stack.is(Items.POTION)) {
            PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
            return contents != null && contents.is(Potions.WATER);
        }
        return false;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return new ItemStack(ModItems.HIGHLAND_DOUGH.get());
    }

    /** 返还水桶 / 玻璃瓶。 */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(Items.WATER_BUCKET)) {
                remaining.set(i, new ItemStack(Items.BUCKET));
            } else if (stack.is(Items.POTION)) {
                remaining.set(i, new ItemStack(Items.GLASS_BOTTLE));
            }
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<? extends CraftingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<CraftingRecipe> getType() {
        return RecipeType.CRAFTING;
    }

    @Override
    public PlacementInfo placementInfo() {
        Ingredient flour = Ingredient.of(ModItems.HIGHLAND_FLOUR.get());
        Ingredient water = Ingredient.of(Items.WATER_BUCKET);
        return PlacementInfo.create(List.of(flour, flour, flour, flour, water));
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
        SlotDisplay flour = new SlotDisplay.ItemSlotDisplay(ModItems.HIGHLAND_FLOUR.get());
        SlotDisplay water = new SlotDisplay.Composite(List.of(
                new SlotDisplay.ItemSlotDisplay(Items.WATER_BUCKET),
                new SlotDisplay.ItemSlotDisplay(Items.POTION)));
        return List.of(new ShapelessCraftingRecipeDisplay(
                List.of(flour, flour, flour, flour, water),
                new SlotDisplay.ItemSlotDisplay(ModItems.HIGHLAND_DOUGH.get()),
                new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)));
    }
}
