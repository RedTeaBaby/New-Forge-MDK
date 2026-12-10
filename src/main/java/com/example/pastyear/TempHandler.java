package com.example.pastyear;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 玩家体温模拟：环境温度经恒温值衰减后平滑趋向人体核心温度。
 * <p>
 * 模型：effectiveEnv = 36.5 + (env - 36.5) * (1 - insulation)；
 * body 向 effectiveEnv 以每 tick 最大 0.01℃ 的速度移动（约 100 tick / 1℃），
 * 环境冷热源（火/水/雨夹紧）或食物温度效果激活时速率 × env_rate_multiplier（方案A）。
 * 冷档按体温：≤5℃ 一档、≤0℃ 二档、≤-5℃ 三档。
 * 热档同样按体温：>35.0℃ 一档、≥37.0℃ 二档、≥38.0℃ 三档（一档用开区间，正好停在阈值不触发）。
 * 全部阈值常量见 {@link PastyearTemp}（唯一来源）。
 * 食物偏移：温热目标 +9℃（钳到 ≤燥热一档）、清凉目标 −9℃（钳到 ≥寒冷一档），
 * 环境目标已在阈值之外时该方向食物无效（避免反向夹紧）。
 * 冷热不侵效果存在期间免疫全部影响（含食物温度偏移与环境冷热源）。
 */
@EventBusSubscriber(modid = PastyearMod.MODID)
public final class TempHandler {
    /** 食物温度偏移量（℃），新鲜全额（陈化半额由 amplifier 区分）。 */
    public static final float FOOD_OFFSET = 9.0F;

    private TempHandler() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!PastyearConfig.ENABLE_BODY_TEMP.get()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        BlockPos pos = player.blockPosition();
        float env = PastyearTemp.environmentTemperature(level, pos);
        boolean immune = player.hasEffect(TempEffects.IMMUNE);

        // 湿身残留倒计时（雨停后约 10 秒仍按淋雨降温）
        EnvironmentTempSources.tick(player);

        BodyTempData data = BodyTempData.get(level.getServer().overworld());
        float body = data.get(player.getUUID());

        float target;
        boolean foodActive = false;
        if (immune) {
            target = BodyTempData.DEFAULT_TEMP;
        } else {
            // 环境冷热源夹紧：火 floor / 水·雨 ceiling（方案二，免疫时跳过）
            EnvironmentTempSources.Result source = EnvironmentTempSources.apply(level, player, env);
            env = source.env();

            float insulation = ThermalInsulation.total(player);
            target = BodyTempData.DEFAULT_TEMP + (env - BodyTempData.DEFAULT_TEMP) * (1.0F - insulation);

            // 食物温度偏移：温热 +9℃（钳到 ≤燥热一档）、清凉 −9℃（钳到 ≥寒冷一档）。
            // 环境目标已在该方向阈值之外时该食物无效（避免反向夹紧：沙漠里吃热可可不该降温）。
            if (PastyearConfig.ENABLE_FOOD_TEMP.get()) {
                MobEffectInstance warming = player.getEffect(TempEffects.WARMING);
                MobEffectInstance cooling = player.getEffect(TempEffects.COOLING);
                if (warming != null && target < PastyearTemp.HEAT_1) {
                    target = Math.min(target + foodOffset(warming), PastyearTemp.HEAT_1);
                    foodActive = true;
                } else if (cooling != null && target > PastyearTemp.COLD_1) {
                    target = Math.max(target - foodOffset(cooling), PastyearTemp.COLD_1);
                    foodActive = true;
                }
            }

            // 冷热源激活时速率放大（方案A），便于快速感到变化
            if (source.active()) {
                foodActive = true;
            }
        }

        float diff = target - body;
        float maxStep = PastyearConfig.BODY_TEMP_RATE.get().floatValue();
        if (foodActive) {
            maxStep *= PastyearConfig.ENV_RATE_MULTIPLIER.get().floatValue();
        }
        float step = Math.clamp(diff, -maxStep, maxStep);
        float next = body + step;
        if (Math.abs(next - body) > 0.0001F || player.tickCount % 20 == 0) {
            data.set(player.getUUID(), next);
            body = next;
        }

        // 同步给客户端（节流：每 10 tick 或变化明显时）
        if (player.tickCount % 10 == 0) {
            TempNetwork.sendTo(player, body, immune);
        }

        if (immune) {
            return;
        }
        applyThresholdEffects(player, body);
    }

    /** 按体温档位施加/清除效果（叠加态：档位越高，要求越严，低档效果不重复授予）。 */
    private static void applyThresholdEffects(Player player, float body) {
        // 先统一清除体温效果，再按档位重新授予，保证叠加正确
        player.removeEffect(TempEffects.COLD_1);
        player.removeEffect(TempEffects.COLD_2);
        player.removeEffect(TempEffects.COLD_3);
        player.removeEffect(TempEffects.HEAT_1);
        player.removeEffect(TempEffects.HEAT_2);
        player.removeEffect(TempEffects.HEAT_3);

        if (body <= PastyearTemp.COLD_3) {
            player.addEffect(new MobEffectInstance(TempEffects.COLD_3, 40, 2));
        } else if (body <= PastyearTemp.COLD_2) {
            player.addEffect(new MobEffectInstance(TempEffects.COLD_2, 40, 1));
        } else if (body <= PastyearTemp.COLD_1) {
            player.addEffect(new MobEffectInstance(TempEffects.COLD_1, 40, 0));
        } else if (body >= PastyearTemp.HEAT_3) {
            player.addEffect(new MobEffectInstance(TempEffects.HEAT_3, 40, 2));
        } else if (body >= PastyearTemp.HEAT_2) {
            player.addEffect(new MobEffectInstance(TempEffects.HEAT_2, 40, 1));
        } else if (body >= PastyearTemp.HEAT_1) {
            player.addEffect(new MobEffectInstance(TempEffects.HEAT_1, 40, 0));
        }
    }

    /** 食物偏移量：新鲜（amplifier 0）全额 9℃、陈化（amplifier 1）半额 4.5℃。 */
    private static float foodOffset(MobEffectInstance effect) {
        return effect.getAmplifier() >= 1 ? FOOD_OFFSET * 0.5F : FOOD_OFFSET;
    }

    @SubscribeEvent
    public static void onLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        EnvironmentTempSources.clear(event.getEntity().getUUID());
    }

    /** 供其他代码查询（如营养修正）调用。 */
    public static float bodyTemperature(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return BodyTempData.DEFAULT_TEMP;
        }
        ServerLevel level = (ServerLevel) player.level();
        return BodyTempData.get(level.getServer().overworld()).get(player.getUUID());
    }
}