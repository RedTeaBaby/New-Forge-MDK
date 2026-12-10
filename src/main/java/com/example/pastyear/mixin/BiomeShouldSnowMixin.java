package com.example.pastyear.mixin;

import com.example.pastyear.PastyearConfig;
import com.example.pastyear.SeasonPrecipitation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让原版积雪入口（Biome.shouldSnow）跟随季节：判定改为季节降水类型，
 * 其余光照/可存活校验保持原版。shouldSnow 同时被服务端 tickPrecipitation 调用。
 */
@Mixin(Biome.class)
public abstract class BiomeShouldSnowMixin {

    @Inject(method = "shouldSnow", at = @At("HEAD"), cancellable = true)
    private void pastyear$seasonShouldSnow(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!PastyearConfig.ENABLE_SEASON_WEATHER.get()) {
            return;
        }
        if (!(level instanceof Level mcLevel)) {
            return;
        }
        if (SeasonPrecipitation.at(mcLevel, pos) != Biome.Precipitation.SNOW) {
            cir.setReturnValue(Boolean.FALSE);
            return;
        }
        // 季节判定为雪时，再走原版的光照/存活校验：通过反射不可行，这里直接复刻原版后续判断。
        if (level.isInsideBuildHeight(pos.getY())
                && level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos) < 10) {
            net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
            if ((state.isAir() || state.is(net.minecraft.world.level.block.Blocks.SNOW))
                    && net.minecraft.world.level.block.Blocks.SNOW.defaultBlockState().canSurvive(level, pos)) {
                cir.setReturnValue(Boolean.TRUE);
                return;
            }
        }
        cir.setReturnValue(Boolean.FALSE);
    }
}
