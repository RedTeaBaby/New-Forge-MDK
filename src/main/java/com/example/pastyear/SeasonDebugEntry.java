package com.example.pastyear;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * F3 调试屏季节条目：显示季节 · 候、当年天数与环境温度。
 * <p>
 * 走原版 F3 的 entry 体系（自成一组），不占用任何原版行，因此与原版 F3 信息互不冲突；
 * 通过 {@code includeInProfile(..., IN_OVERLAY)} 随 F3 默认显示。
 */
public final class SeasonDebugEntry implements DebugScreenEntry {

    /** 本条目所属分组（F3 中的独立小节标题）。 */
    public static final Identifier GROUP_ID = Identifier.fromNamespaceAndPath(PastyearMod.MODID, "season");

    @Override
    public void display(DebugScreenDisplayer displayer, @Nullable Level level,
                        @Nullable LevelChunk clientChunk, @Nullable LevelChunk serverChunk) {
        if (level == null) {
            return;
        }
        int season = SeasonClock.season(level);
        int hou = SeasonClock.hou(level);
        long day = SeasonClock.dayOfYear(level);

        String seasonName = net.minecraft.network.chat.Component
                .translatable(SeasonClock.seasonKey(season)).getString();
        String houName = net.minecraft.network.chat.Component
                .translatable(SeasonClock.houKey(hou)).getString();

        displayer.addLine("季节: " + seasonName + " · " + houName + "  第" + day + "天");

        Player player = Minecraft.getInstance().player;
        if (player != null) {
            float temp = SeasonClock.temperature(level, player.blockPosition());
            displayer.addLine(String.format("温度: %.1f℃", temp));
        }
    }
}
