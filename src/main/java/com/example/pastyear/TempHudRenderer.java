package com.example.pastyear;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * 体温计 HUD：使用作者提供的贴图 {@code assets/pastyear/textures/gui/temp_gauge.png}（16×16）。
 * <p>
 * 外形为竖置玻璃管（下端圆泡、上端收尖），贴图本身是空心的玻璃外壳：
 * 中间空出的内腔（x=7..8 列）由本类按体温填充变色液体液柱，温度泡始终满色；
 * 颜色随体温变化：冷时蓝色，舒适（5~35℃）时绿色并伴呼吸光泽，热时橙→红→深红。
 * 到达冷/热阈值时整支温度计颤抖并让颜色向外溢出；「冷热不侵」时整支为金色并缓慢呼吸。
 * <p>
 * 位置：血量 UI 与饱食度 UI 之间的空档、经验条与等级数字之上。
 * 贴图高 16px，泡底置于 {@code height-44}，不与经验条（顶 {@code height-29}）、等级字（顶约 {@code height-35}）冲突。
 */
public final class TempHudRenderer {
    private TempHudRenderer() {
    }

    /** 作者贴图（16×16，透明底玻璃外壳）。 */
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(PastyearMod.MODID, "textures/gui/temp_gauge.png");

    private static final int W = 16;
    private static final int H = 16;
    /** 玻璃管内腔列（贴图坐标）。 */
    private static final int INNER_X0 = 7;
    private static final int INNER_X1 = 9;
    /** 内腔上下行（贴图坐标，含泡内腔）。 */
    private static final int INNER_TOP = 2;
    private static final int INNER_BUBBLE_BOTTOM = 13;
    private static final float MIN_DISPLAY = -10.0F;
    private static final float MAX_DISPLAY = 42.0F;

    // 颜色梯度（按体温）：-10 深蓝 → 0 蓝 → 5 浅蓝 → 20 绿（舒适）→ 34 黄绿 → 35 橙黄（燥热一档）→ 36 橙 → 37 红（中暑二档）→ 38 深红（热衰竭三档）→ 42 深红
    // 热侧停靠点与 TempHandler 阈值对齐：>35 一档、≥37 二档、≥38 三档；冷侧阈值（≤5 / ≤0 / ≤-5）
    /** 渐变停靠点：档位处引用 PastyearTemp 阈值常量，其余为显示用插值点。 */
    private static final float[] STOPS = {-10.0F, PastyearTemp.COLD_2, PastyearTemp.COLD_1, 20.0F, 34.0F,
            PastyearTemp.HEAT_1, 36.0F, PastyearTemp.HEAT_2, PastyearTemp.HEAT_3, 42.0F};
    private static final int[] COLORS = {
            0xFF0D47A1, 0xFF42A5F5, 0xFF90CAF9, 0xFF66BB6A, 0xFF9CCC65,
            0xFFFFB74D, 0xFFFF9800, 0xFFF44336, 0xFF8B0000, 0xFF8B0000
    };

    public static void render(GuiGraphicsExtractor graphics, int guiWidth, int guiHeight, int tickCount, float bodyTemp, boolean immune) {
        int x = guiWidth / 2 - W / 2;
        int y = guiHeight - 44 - H;

        boolean extreme = !immune && (PastyearTemp.isExtremeCold(bodyTemp) || PastyearTemp.isExtremeHot(bodyTemp));
        int shakeX = 0;
        int shakeY = 0;
        if (extreme) {
            int seed = tickCount * 312871;
            shakeX = ((seed >> 3) & 1) * 2 - 1;
            shakeY = ((seed >> 5) & 1) * 2 - 1;
        }
        int drawX = x + shakeX;
        int drawY = y + shakeY;

        int liquid = immune ? goldAt(tickCount) : colorAt(bodyTemp);

        // 1) 先在玻璃内腔画变色液体：温度泡满色，竖管按体温比例由下往上填充
        float frac = clamp((bodyTemp - MIN_DISPLAY) / (MAX_DISPLAY - MIN_DISPLAY), 0.0F, 1.0F);
        int innerBottom = drawY + INNER_BUBBLE_BOTTOM;
        int innerTop = drawY + INNER_TOP;
        int liquidTop = innerBottom - Math.round(frac * (innerBottom - innerTop));
        if (liquidTop < innerTop) {
            liquidTop = innerTop;
        }
        int innerX0 = drawX + INNER_X0;
        int innerX1 = drawX + INNER_X1;
        // 温度泡内腔（下部圆腔）始终满色
        graphics.fill(innerX0, innerBottom - 4, innerX1, innerBottom + 1, liquid);
        if (liquidTop < innerBottom) {
            graphics.fill(innerX0, liquidTop, innerX1, innerBottom + 1, liquid);
        }
        // 舒适区呼吸光泽：内腔一道高光缓慢上下滑动
        if (!immune && PastyearTemp.isComfort(bodyTemp)) {
            int span = Math.max(1, innerBottom - innerTop - 2);
            int shine = innerTop + 1 + (tickCount / 3) % span;
            graphics.fill(innerX0, shine, innerX1, shine + 1, 0x66FFFFFF);
        }

        // 2) 再画作者贴图作为玻璃外壳（盖住液体边缘，呈现玻璃质感）
        // 免疫时整支金色：用金色 tint 染贴图
        int tint = immune ? goldTintAt(tickCount) : 0xFFFFFFFF;
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, drawX, drawY, 0.0F, 0.0F, W, H, W, H, tint);

        // 3) 极端阈值溢出：液体从管顶与泡两侧向外渗
        if (extreme) {
            graphics.fill(innerX0, drawY - 2, innerX1, drawY, liquid);
            graphics.fill(drawX + INNER_X0 - 2, liquidTop, drawX + INNER_X0 - 1, Math.min(innerBottom, liquidTop + 4), liquid);
            graphics.fill(drawX + INNER_X1 + 1, liquidTop, drawX + INNER_X1 + 2, Math.min(innerBottom, liquidTop + 4), liquid);
            graphics.fill(drawX + INNER_X0 - 2, innerBottom - 4, drawX + INNER_X0 - 1, innerBottom + 1, liquid);
            graphics.fill(drawX + INNER_X1 + 1, innerBottom - 4, drawX + INNER_X1 + 2, innerBottom + 1, liquid);
        }
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    /** 金色液体（冷热不侵）：缓慢呼吸的金黄。 */
    private static int goldAt(int tickCount) {
        int phase = tickCount % 40;
        float pulse = phase < 20 ? phase / 20.0F : (40 - phase) / 20.0F;
        int r = (int) (0xD9 + pulse * 0x26F);
        int g = (int) (0xA8 + pulse * 0x20F);
        int b = (int) (0x2E + pulse * 0x1FF);
        return 0xFF000000 | (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }

    /** 金色 tint（冷热不侵时染玻璃贴图）。 */
    private static int goldTintAt(int tickCount) {
        int phase = tickCount % 40;
        float pulse = phase < 20 ? phase / 20.0F : (40 - phase) / 20.0F;
        int r = (int) (0xE8 + pulse * 0x17F);
        int g = (int) (0xC9 + pulse * 0x12F);
        int b = (int) (0x4D + pulse * 0x1FF);
        return 0xFF000000 | (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }

    private static int colorAt(float temp) {
        if (temp <= STOPS[0]) {
            return COLORS[0];
        }
        for (int i = 0; i < STOPS.length - 1; i++) {
            if (temp <= STOPS[i + 1]) {
                float t = (temp - STOPS[i]) / (STOPS[i + 1] - STOPS[i]);
                return lerpColor(COLORS[i], COLORS[i + 1], t);
            }
        }
        return COLORS[COLORS.length - 1];
    }

    private static int lerpColor(int c1, int c2, float t) {
        int a1 = (c1 >> 24) & 0xFF, r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >> 24) & 0xFF, r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * t);
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
