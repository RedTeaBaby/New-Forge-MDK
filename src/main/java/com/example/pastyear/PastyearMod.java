package com.example.pastyear;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;

/**
 * 年岁变迁（Past Year）主类。
 */
@Mod(PastyearMod.MODID)
public class PastyearMod {
    public static final String MODID = "pastyear";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** ModContainer 实例，供客户端专用类注册配置界面等。 */
    public static ModContainer MOD_CONTAINER;

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.pastyear"))
                    .icon(() -> ModItems.TOMATO.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(ModItems.TOMATO);
                        output.accept(ModItems.COOKED_TOMATO);
                        output.accept(ModItems.TOMATO_SEEDS);
                        output.accept(ModItems.BARLEY);
                        output.accept(ModItems.BARLEY_SEEDS);
                        output.accept(ModItems.SOY);
                        output.accept(ModItems.SOY_SEEDS);
                        output.accept(ModItems.TURNIP);
                        output.accept(ModItems.TURNIP_SEEDS);
                        output.accept(ModItems.CABBAGE);
                        output.accept(ModItems.CABBAGE_SEEDS);
                        output.accept(ModItems.BROOMCORN);
                        output.accept(ModItems.BROOMCORN_SEEDS);
                        output.accept(ModItems.CHICKPEA);
                        output.accept(ModItems.CHICKPEA_SEEDS);
                        output.accept(ModItems.HIGHLAND_BARLEY);
                        output.accept(ModItems.HIGHLAND_BARLEY_SEEDS);
                        output.accept(ModItems.COMPOST);
                        output.accept(ModItems.WOOD_ASH);
                        output.accept(ModItems.ROTTEN_FOOD);
                        output.accept(ModItems.FLOUR);
                        output.accept(ModItems.BARLEY_FLOUR);
                        output.accept(ModItems.BROOMCORN_FLOUR);
                        output.accept(ModItems.HIGHLAND_FLOUR);
                        output.accept(ModItems.BARLEY_BREAD);
                        output.accept(ModItems.BROOMCORN_BREAD);
                        output.accept(ModItems.HIGHLAND_DOUGH);
                        output.accept(ModItems.HIGHLAND_CAKE);
                        output.accept(ModItems.MILLSTONE);
                        output.accept(ModItems.PORRIDGE_BARLEY);
                        output.accept(ModItems.STEW_SOY_PORK);
                        output.accept(ModItems.SALAD_CABBAGE_FRUIT);
                        output.accept(ModItems.RICE_BROOMCORN_CHICKEN);
                        output.accept(ModItems.STEW_TOMATO_COD);
                        output.accept(ModItems.PORRIDGE_FERMENTED_MILK);
                        output.accept(ModItems.BIG_PLATTER);
                        output.accept(ModItems.POPSICLE);
                        output.accept(ModItems.COCOA_PULP);
                        output.accept(ModItems.HOT_COCOA);
                        output.accept(ModItems.MILK_BOTTLE);
                        output.accept(ModItems.WILD_BARLEY);
                        output.accept(ModItems.WILD_SOY);
                        output.accept(ModItems.WILD_TURNIP);
                        output.accept(ModItems.WILD_CABBAGE);
                        output.accept(ModItems.WILD_BROOMCORN);
                        output.accept(ModItems.WILD_TOMATO);
                        output.accept(ModItems.WILD_CHICKPEA);
                        output.accept(ModItems.WILD_HIGHLAND_BARLEY);
                    })
                    .build());

    public PastyearMod(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        TempEffects.EFFECTS.register(modEventBus);
        ThermalAttribute.ATTRIBUTES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        // 注册自定义配方序列化器（pastyear:rot_merge / pastyear:wet_dough），类型仍为原版合成
        modEventBus.addListener(this::registerRecipeSerializers);
        modEventBus.addListener(PastyearNetwork::register);
        modEventBus.addListener(this::addCreative);
        modContainer.registerConfig(ModConfig.Type.LOCAL, PastyearConfig.SPEC);
        MOD_CONTAINER = modContainer;
        LOGGER.info("年岁变迁已加载");
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(ModItems.TOMATO);
            event.accept(ModItems.COOKED_TOMATO);
            event.accept(ModItems.BARLEY_BREAD);
            event.accept(ModItems.BROOMCORN_BREAD);
            event.accept(ModItems.HIGHLAND_CAKE);
        }
    }

    /** 在配方序列化器注册阶段（注册表冻结前）注册自定义序列化器。 */
    private void registerRecipeSerializers(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.RECIPE_SERIALIZER)) {
            event.register(Registries.RECIPE_SERIALIZER,
                    RotMergeRecipe.SERIALIZER_ID, () -> RotMergeRecipe.SERIALIZER);
            event.register(Registries.RECIPE_SERIALIZER,
                    WetDoughRecipe.SERIALIZER_ID, () -> WetDoughRecipe.SERIALIZER);
        }
    }
}
