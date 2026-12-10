package com.example.pastyear;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/**
 * 暖生物群系（沙漠/雨林/恶地及其变体，见 {@code data/pastyear/tags/worldgen/biome/warm_biomes.json}）：
 * <ul>
 *   <li>冬季显示温度钳底 25℃（昼夜与季节偏移叠加后不再低于 25）；</li>
 *   <li>降水永不为雪（全年只下雨，不降雪也不积雪）。</li>
 * </ul>
 * 其他模组可通过往该标签添加群系来获得同样待遇。
 */
public final class WarmBiomes {
    public static final TagKey<Biome> TAG = TagKey.create(
            Registries.BIOME, Identifier.fromNamespaceAndPath(PastyearMod.MODID, "warm_biomes"));

    private WarmBiomes() {
    }

    public static boolean is(Holder<Biome> holder) {
        return holder.is(TAG);
    }
}
