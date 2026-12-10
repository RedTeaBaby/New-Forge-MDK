package com.example.pastyear.mixin;

import com.example.pastyear.PastyearConfig;
import com.example.pastyear.SeasonPrecipitation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 在 Level 层接管降水判定，使服务端积雪/结冰与客户端雨雪渲染都按季节温度走。
 * 覆盖 {@code Level.precipitationAt} 的群系委托：保留原版“没下雨/看不见天/被方块遮挡”前置判断后的结果，
 * 仅将最后的群系判定替换为季节判定。原版 NONE（无降水群系）保持不变。
 */
@Mixin(Level.class)
public abstract class LevelPrecipitationMixin {

    @Inject(method = "precipitationAt", at = @At("RETURN"), cancellable = true)
    private void pastyear$seasonPrecipitation(BlockPos pos, CallbackInfoReturnable<Biome.Precipitation> cir) {
        if (!PastyearConfig.ENABLE_SEASON_WEATHER.get()) {
            return;
        }
        Biome.Precipitation vanilla = cir.getReturnValue();
        if (vanilla == Biome.Precipitation.NONE) {
            return;
        }
        Level level = (Level) (Object) this;
        cir.setReturnValue(SeasonPrecipitation.at(level, pos));
    }
}
