package com.example.pastyear.mixin;

import com.example.pastyear.PastyearConfig;
import com.example.pastyear.SeasonPrecipitation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@code ServerLevel.tickPrecipitation} 内部直连 {@code biome.getPrecipitationAt}（喂给
 * {@code handlePrecipitation}，如炼药锅接雨水/粉雪），绕过了 Level.precipitationAt 的季节 mixin。
 * 这里重定向该调用为季节判定：冬季雨→雪（炼药锅接粉雪等随之正确）。
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelPrecipitationMixin {

    @Redirect(
            method = "tickPrecipitation",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/biome/Biome$Precipitation;"
            )
    )
    private Biome.Precipitation pastyear$seasonalPrecipitation(Biome biome, BlockPos pos, int seaLevel) {
        if (!PastyearConfig.ENABLE_SEASON_WEATHER.get()) {
            return biome.getPrecipitationAt(pos, seaLevel);
        }
        ServerLevel level = (ServerLevel) (Object) this;
        return SeasonPrecipitation.at(level, pos);
    }
}
