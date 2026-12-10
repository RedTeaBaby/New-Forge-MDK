package com.example.pastyear.mixin;

import com.example.pastyear.PastyearConfig;
import com.example.pastyear.SeasonPrecipitation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 客户端雨雪渲染/溅落走的是 {@code ClientLevel.getPrecipitationAt}（不是 Level.precipitationAt），
 * 这里补上季节接管：原版判定为雨/雪时改按季节温度输出，使冬天下雪（含渲染与地面溅落）。
 * 原版 NONE（无降水群系，如沙漠）保持不变。仅客户端类，注册于 mixins.json 的 client 段。
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelPrecipitationMixin {

    @Inject(method = "getPrecipitationAt", at = @At("RETURN"), cancellable = true)
    private void pastyear$seasonPrecipitation(BlockPos pos, CallbackInfoReturnable<Biome.Precipitation> cir) {
        if (!PastyearConfig.ENABLE_SEASON_WEATHER.get()) {
            return;
        }
        Biome.Precipitation vanilla = cir.getReturnValue();
        if (vanilla == Biome.Precipitation.NONE) {
            return;
        }
        ClientLevel level = (ClientLevel) (Object) this;
        cir.setReturnValue(SeasonPrecipitation.at(level, pos));
    }
}
