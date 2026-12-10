package com.example.pastyear;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * 年岁变迁集成面板：原版容器风格，分模块展示营养、环境与状态。
 * 所有文字均不带阴影，使用深灰字色。
 */
public class NutritionScreen extends Screen {
    private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
    private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
    private static final Identifier FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty");

    private static final String[] LABEL_KEYS = {
            "pastyear.nutrition.fruit",
            "pastyear.nutrition.vegetable",
            "pastyear.nutrition.grain",
            "pastyear.nutrition.protein",
            "pastyear.nutrition.dairy"
    };

    private static final int PANEL_WIDTH = 304;
    private static final int PANEL_HEIGHT = 244;
    private static final int ICON_SIZE = 9;
    private static final int ICON_STEP = 8;
    private static final int KEY_E = 101;

    private static final int COLOR_TEXT = 0xFF404040;
    private static final int COLOR_HINT = 0xFF707070;

    public NutritionScreen() {
        super(Component.translatable("pastyear.nutrition.title"));
    }

    @Override
    protected void init() {
        ClientPacketDistributor.sendToServer(new NutritionRequestPayload());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.keycode() == KEY_E || event.key() == KEY_E) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int left = ((this.width - PANEL_WIDTH) / 2) & ~1;
        int top = ((this.height - PANEL_HEIGHT) / 2) & ~1;
        drawVanillaPanel(graphics, left, top, PANEL_WIDTH, PANEL_HEIGHT);

        drawCentered(graphics, this.title, this.width / 2, top + 8, COLOR_TEXT);
        graphics.fill(left + 10, top + 20, left + PANEL_WIDTH - 10, top + 21, 0xFF8B8B8B);

        // 模块一：营养
        drawText(graphics, Component.translatable("pastyear.panel.section.nutrition"), left + 12, top + 27, COLOR_TEXT);
        int iconsLeft = left + 96;
        int rowY = top + 42;
        for (int i = 0; i < NutritionData.COUNT; i++) {
            double value = Math.max(0.0, Math.min(100.0, ClientNutrition.value(i)));
            drawText(graphics, Component.translatable(LABEL_KEYS[i]), left + 16, rowY + 1, COLOR_TEXT);
            drawHungerIcons(graphics, iconsLeft, rowY, value);
            drawText(graphics, String.format("%.0f%%", value),
                    iconsLeft + ICON_STEP * 10 + 8, rowY + 1, COLOR_TEXT);
            rowY += 20;
        }

        // 模块二：环境
        int dividerY = top + 146;
        graphics.fill(left + 10, dividerY, left + PANEL_WIDTH - 10, dividerY + 1, 0xFF8B8B8B);
        drawText(graphics, Component.translatable("pastyear.panel.section.environment"), left + 12, dividerY + 7, COLOR_TEXT);

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            int season = SeasonClock.season(minecraft.level);
            int hou = SeasonClock.hou(minecraft.level);
            float celsius = SeasonClock.temperature(minecraft.level, minecraft.player.blockPosition());
            Component envLine = Component.translatable("pastyear.panel.environment",
                    String.format("%.1f", celsius),
                    Component.translatable(SeasonClock.seasonKey(season)),
                    Component.translatable(SeasonClock.houKey(hou)),
                    SeasonClock.dayOfYear(minecraft.level));
            drawText(graphics, envLine, left + 16, dividerY + 23, COLOR_TEXT);
        }

        // 模块三：状态
        int statusY = top + 196;
        graphics.fill(left + 10, statusY, left + PANEL_WIDTH - 10, statusY + 1, 0xFF8B8B8B);
        drawText(graphics, Component.translatable("pastyear.panel.section.status"), left + 12, statusY + 7, COLOR_TEXT);
        drawText(graphics, Component.translatable(tierKey(ClientNutrition.tier())), left + 16, statusY + 23, COLOR_TEXT);

        drawCentered(graphics, Component.translatable("pastyear.nutrition.close_hint"),
                this.width / 2, top + PANEL_HEIGHT - 14, COLOR_HINT);
    }

    private void drawText(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
        graphics.text(this.font, text, x, y, color, false);
    }

    private void drawText(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        graphics.text(this.font, text, x, y, color, false);
    }

    private void drawCentered(GuiGraphicsExtractor graphics, Component text, int centerX, int y, int color) {
        graphics.text(this.font, text, centerX - this.font.width(text) / 2, y, color, false);
    }

    private void drawVanillaPanel(GuiGraphicsExtractor graphics, int left, int top, int width, int height) {
        graphics.fill(left, top, left + width, top + height, 0xFF000000);
        graphics.fill(left + 1, top + 1, left + width - 1, top + height - 1, 0xFFC6C6C6);
        graphics.fill(left + 1, top + 1, left + width - 1, top + 2, 0xFFFFFFFF);
        graphics.fill(left + 1, top + 1, left + 2, top + height - 1, 0xFFFFFFFF);
        graphics.fill(left + 1, top + height - 2, left + width - 1, top + height - 1, 0xFF555555);
        graphics.fill(left + width - 2, top + 1, left + width - 1, top + height - 1, 0xFF555555);
    }

    private void drawHungerIcons(GuiGraphicsExtractor graphics, int x, int y, double value) {
        for (int slot = 0; slot < 10; slot++) {
            double need = (slot + 1) * 10.0;
            Identifier sprite;
            if (value >= need) {
                sprite = FOOD_FULL;
            } else if (value >= need - 5.0) {
                sprite = FOOD_HALF;
            } else {
                sprite = FOOD_EMPTY;
            }
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite,
                    x + slot * ICON_STEP, y, ICON_SIZE, ICON_SIZE);
        }
    }

    private static String tierKey(int tier) {
        return switch (tier) {
            case 1 -> "pastyear.nutrition.tier.balanced";
            case 2 -> "pastyear.nutrition.tier.mild";
            case 3 -> "pastyear.nutrition.tier.critical";
            default -> "pastyear.nutrition.tier.normal";
        };
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
