package com.example.pastyear;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * 客户端入口：注册日历按键、HUD（季节信息 + 体温计 + 冷热光晕）、营养面板入口与数据同步。
 * 仅在客户端加载（Dist.CLIENT），按事件类型自动分挂 MOD/GAME 总线。
 */
@EventBusSubscriber(modid = PastyearMod.MODID, value = Dist.CLIENT)
public final class PastyearClient {

    /** GLFW_KEY_M = 77（M 键），不引入 lwjgl 依赖直接用键码。 */
    private static final int GLFW_KEY_M = 77;

    /** 打开时节日历的按键（默认 M，可在按键设置中改）。 */
    private static final KeyMapping CALENDAR_KEY = new KeyMapping(
            "key.pastyear.calendar", InputConstants.Type.KEYBOARD, GLFW_KEY_M, KeyMapping.Category.MISC);

    private PastyearClient() {
        // 注册配置界面（Mod 列表 → 年岁变迁 → 配置）。
        // 此类仅在客户端加载（Dist.CLIENT），不会影响服务端。
        java.util.function.Supplier<net.neoforged.neoforge.client.gui.IConfigScreenFactory> factory =
                () -> (container, parent) ->
                        new net.neoforged.neoforge.client.gui.ConfigurationScreen(container, parent);
        PastyearMod.MOD_CONTAINER.registerExtensionPoint(
                net.neoforged.neoforge.client.gui.IConfigScreenFactory.class, factory);
    }

    // ---------------- 按键注册 ----------------

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(CALENDAR_KEY);
    }

    /** 注册 F3 季节条目：自成一组，不占用原版行，随 F3 默认显示。 */
    @SubscribeEvent
    public static void onRegisterDebugEntries(
            net.neoforged.neoforge.client.event.RegisterDebugEntriesEvent event) {
        SeasonDebugEntry entry = new SeasonDebugEntry();
        event.register(SeasonDebugEntry.GROUP_ID, entry);
        event.includeInProfile(SeasonDebugEntry.GROUP_ID,
                net.minecraft.client.gui.components.debug.DebugScreenProfile.DEFAULT,
                net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.IN_OVERLAY);
    }

    // ---------------- 客户端 tick：开面板 + 定期拉取数据 ----------------

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        while (CALENDAR_KEY.consumeClick()) {
            minecraft.gui.setScreen(new CalendarScreen());
        }

        // 每 2 秒向服务端请求一次体温数据（营养数据由面板打开时按需请求）
        if (minecraft.player.tickCount % 40 == 0) {
            ClientPacketDistributor.sendToServer(new TempRequestPayload());
        }
    }

    // ---------------- 背包面板加入口按钮 ----------------

    /** 营养面板按钮：贴在背包面板正下方、与面板左缘对齐（配方书开关移动面板时每帧跟随）。 */
    private static Button nutritionButton;

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        nutritionButton = Button.builder(
                        Component.translatable("pastyear.nutrition.button"),
                        button -> minecraft.gui.setScreen(new NutritionScreen()))
                .bounds(screen.getLeftPos(), panelBottomY(screen), 96, 18)
                .build();
        event.addListener(nutritionButton);
    }

    /** 面板正下方 y；下方空间不足时改挂面板上方。 */
    private static int panelBottomY(InventoryScreen screen) {
        Minecraft minecraft = Minecraft.getInstance();
        int below = screen.getTopPos() + screen.getImageHeight() + 4;
        if (below + 18 <= minecraft.getWindow().getGuiScaledHeight()) {
            return below;
        }
        return Math.max(4, screen.getTopPos() - 22);
    }

    /** 每帧同步按钮位置：配方书开关会改变 leftPos，初始化时的坐标会过期。 */
    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) {
            nutritionButton = null;
            return;
        }
        if (nutritionButton == null) {
            return;
        }
        nutritionButton.setX(screen.getLeftPos());
        nutritionButton.setY(panelBottomY(screen));
    }

    // ---------------- HUD：季节信息 + 体温计 + 冷热光晕 ----------------

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        GuiGraphicsExtractor graphics = event.getGuiGraphics();

        renderTemperatureGauge(graphics, minecraft);
        renderTempVignette(graphics, minecraft);
    }

    /** 血量与饱食度之间的体温计（经验条之上，不与等级数字冲突）。 */
    private static void renderTemperatureGauge(GuiGraphicsExtractor graphics, Minecraft minecraft) {
        if (!PastyearConfig.ENABLE_BODY_TEMP.get()) {
            return;
        }
        TempHudRenderer.render(
                graphics,
                minecraft.getWindow().getGuiScaledWidth(),
                minecraft.getWindow().getGuiScaledHeight(),
                minecraft.player.tickCount,
                ClientBodyTemp.bodyTemp(),
                ClientBodyTemp.immune());
    }

    /** 冷热屏幕边缘光晕：按体温档位在四边绘制半透明色带，越极端越明显。 */
    private static void renderTempVignette(GuiGraphicsExtractor graphics, Minecraft minecraft) {
        if (!PastyearConfig.ENABLE_BODY_TEMP.get()) {
            return;
        }
        float body = ClientBodyTemp.bodyTemp();
        boolean immune = ClientBodyTemp.immune();
        if (immune) {
            return;
        }

        int color;
        int alpha;
        if (body <= PastyearTemp.COLD_3) {
            color = 0x0D47A1;
            alpha = 110;
        } else if (body <= PastyearTemp.COLD_2) {
            color = 0x1976D2;
            alpha = 85;
        } else if (body <= PastyearTemp.COLD_1) {
            color = 0x42A5F5;
            alpha = 60;
        } else if (body >= PastyearTemp.HEAT_3) {
            color = 0x8B0000;
            alpha = 110;
        } else if (body >= PastyearTemp.HEAT_2) {
            color = 0xF44336;
            alpha = 85;
        } else if (body >= PastyearTemp.HEAT_1) {
            color = 0xFF9800;
            alpha = 60;
        } else {
            return;
        }

        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int band = 14;
        int argb = (alpha << 24) | (color & 0xFFFFFF);

        // 上下
        graphics.fillGradient(0, 0, width, band, argb, argb & 0x00FFFFFF);
        graphics.fillGradient(0, height - band, width, height, argb & 0x00FFFFFF, argb);
        // 左右
        graphics.fillGradient(0, 0, band, height, argb, argb & 0x00FFFFFF);
        graphics.fillGradient(width - band, 0, width, height, argb & 0x00FFFFFF, argb);
    }
}
