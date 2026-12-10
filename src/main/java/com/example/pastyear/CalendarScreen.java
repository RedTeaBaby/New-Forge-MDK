package com.example.pastyear;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * 简易时节日历面板（M 键打开）。
 */
public class CalendarScreen extends Screen {
    public CalendarScreen() {
        super(Component.translatable("pastyear.calendar.title"));
    }

    @Override
    protected void init() {
        super.init();
        // 打开日历即请求服务端授予 root 进度（幂等，重复打开无副作用）
        if (Minecraft.getInstance().getConnection() != null) {
            net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new CalendarOpenPayload());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        int panelWidth = 240;
        int panelHeight = 136;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xC8101010);

        graphics.centeredText(this.font, this.title, this.width / 2, top + 8, 0xFFF0C060);

        int season = SeasonClock.season(minecraft.level);
        int hou = SeasonClock.hou(minecraft.level);
        float temperature = SeasonClock.temperature(minecraft.level, minecraft.player.blockPosition());

        Component seasonLine = Component.translatable("pastyear.calendar.season",
                Component.translatable(SeasonClock.seasonKey(season)),
                Component.translatable(SeasonClock.houKey(hou)));
        graphics.centeredText(this.font, seasonLine, this.width / 2, top + 30, 0xFFFFFFFF);

        // 具体日期：第 X 年 · 第 Y 天（当年第 Z / N 天）
        Component dateLine = Component.translatable("pastyear.calendar.date",
                SeasonClock.yearNumber(minecraft.level),
                SeasonClock.dayOfYear(minecraft.level),
                SeasonClock.yearLengthDays());
        graphics.centeredText(this.font, dateLine, this.width / 2, top + 46, 0xFFB8E0FF);

        Component tempLine = Component.translatable("pastyear.calendar.temperature",
                String.format("%.1f", temperature));
        graphics.centeredText(this.font, tempLine, this.width / 2, top + 66, 0xFFCCCCCC);

        if (SeasonClock.isFrost(temperature)) {
            graphics.centeredText(this.font, Component.translatable("pastyear.calendar.frost"),
                    this.width / 2, top + 88, 0xFF7FB8FF);
        } else if (SeasonClock.isDrought(temperature)) {
            graphics.centeredText(this.font, Component.translatable("pastyear.calendar.drought"),
                    this.width / 2, top + 88, 0xFFFF7F50);
        } else {
            graphics.centeredText(this.font, Component.translatable("pastyear.calendar.normal"),
                    this.width / 2, top + 88, 0xFF8FD18F);
        }

        graphics.centeredText(this.font, Component.translatable("pastyear.calendar.close_hint"),
                this.width / 2, top + panelHeight - 18, 0xFF999999);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
