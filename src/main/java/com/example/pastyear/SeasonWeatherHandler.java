package com.example.pastyear;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * 季节天气驱动：每 20 tick 执行一次季节降水/积雪结算。
 */
@EventBusSubscriber(modid = PastyearMod.MODID)
public final class SeasonWeatherHandler {
    private SeasonWeatherHandler() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (level.getGameTime() % 20 != 0) {
            return;
        }
        SeasonWeather.tick(level);
    }
}
