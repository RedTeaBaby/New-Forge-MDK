package com.example.pastyear;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 体温相关效果注册：寒冷三档、炎热三档、冷热不侵。
 * <p>
 * 每档效果都带有实际属性修正（amount 为放大器 0 时的量，等级由 TempHandler 授予的 amplifier 决定）；
 * 全部档位已统一削弱约三成，最终级周期伤害改为每 2 秒 1 点：
 * <ul>
 *   <li>寒意：移速 −3%</li>
 *   <li>严寒：移速 −6%、攻击 −1</li>
 *   <li>冻伤：移速 −10%、攻击 −2、最大生命 −2，并每 2 秒受到 1 点伤害</li>
 *   <li>燥热：挖掘效率 −6%、饥饿消耗加快（周期性产生消耗）</li>
 *   <li>中暑：移速 −6%、挖掘效率 −12%、攻击 −1，并周期性恶心</li>
 *   <li>热衰竭：移速 −12%、挖掘效率 −18%、攻击 −2、最大生命 −2，并每 2 秒受到 1 点伤害</li>
 *   <li>冷热不侵：无负面影响（免疫判定由 TempHandler 处理，HUD 金色显示）</li>
 * </ul>
 * 视觉：每档在 {@code applyEffectTick} 中按档位生成对应粒子（冷→雪花、热→火焰/烟、免疫→金色火花），
 * 并在背景叠加对应颜色的 ENTITY_EFFECT 粒子（经 particleFactory 与原版图标着色一致）。
 */
public final class TempEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, PastyearMod.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> COLD_1 =
            EFFECTS.register("cold_1", TempEffects::cold1);
    public static final DeferredHolder<MobEffect, MobEffect> COLD_2 =
            EFFECTS.register("cold_2", TempEffects::cold2);
    public static final DeferredHolder<MobEffect, MobEffect> COLD_3 =
            EFFECTS.register("cold_3", TempEffects::cold3);
    public static final DeferredHolder<MobEffect, MobEffect> HEAT_1 =
            EFFECTS.register("heat_1", TempEffects::heat1);
    public static final DeferredHolder<MobEffect, MobEffect> HEAT_2 =
            EFFECTS.register("heat_2", TempEffects::heat2);
    public static final DeferredHolder<MobEffect, MobEffect> HEAT_3 =
            EFFECTS.register("heat_3", TempEffects::heat3);
    /** 冷热不侵：免疫体温带来的全部影响。 */
    public static final DeferredHolder<MobEffect, MobEffect> IMMUNE =
            EFFECTS.register("immune", () -> new TempMobEffect(MobEffectCategory.BENEFICIAL, 0xFFC94D, false, 2));
    /** 温热（食物）：目标体温 +9℃，上限不超过燥热一档阈值。无粒子、无属性。 */
    public static final DeferredHolder<MobEffect, MobEffect> WARMING =
            EFFECTS.register("warming", () -> new TempMobEffect(MobEffectCategory.BENEFICIAL, 0xFF7043, false, 3));
    /** 清凉（食物）：目标体温 −9℃，下限不低于寒冷一档阈值。无粒子、无属性。 */
    public static final DeferredHolder<MobEffect, MobEffect> COOLING =
            EFFECTS.register("cooling", () -> new TempMobEffect(MobEffectCategory.BENEFICIAL, 0x4FC3F7, false, 4));

    private TempEffects() {
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(PastyearMod.MODID, name);
    }

    private static MobEffect cold1() {
        TempMobEffect effect = new TempMobEffect(MobEffectCategory.HARMFUL, 0x42A5F5, false, 0);
        effect.addAttributeModifier(Attributes.MOVEMENT_SPEED, id("cold_1_speed"), -0.03F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        return effect;
    }

    private static MobEffect cold2() {
        TempMobEffect effect = new TempMobEffect(MobEffectCategory.HARMFUL, 0x1976D2, false, 0);
        effect.addAttributeModifier(Attributes.MOVEMENT_SPEED, id("cold_2_speed"), -0.06F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        effect.addAttributeModifier(Attributes.ATTACK_DAMAGE, id("cold_2_damage"), -1.0, AttributeModifier.Operation.ADD_VALUE);
        return effect;
    }

    private static MobEffect cold3() {
        TempMobEffect effect = new TempMobEffect(MobEffectCategory.HARMFUL, 0x0D47A1, true, 0);
        effect.addAttributeModifier(Attributes.MOVEMENT_SPEED, id("cold_3_speed"), -0.10F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        effect.addAttributeModifier(Attributes.ATTACK_DAMAGE, id("cold_3_damage"), -2.0, AttributeModifier.Operation.ADD_VALUE);
        effect.addAttributeModifier(Attributes.MAX_HEALTH, id("cold_3_health"), -2.0, AttributeModifier.Operation.ADD_VALUE);
        return effect;
    }

    private static MobEffect heat1() {
        TempMobEffect effect = new TempMobEffect(MobEffectCategory.HARMFUL, 0xFF9800, false, 1);
        effect.addAttributeModifier(Attributes.MINING_EFFICIENCY, id("heat_1_mining"), -0.06F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        return effect;
    }

    private static MobEffect heat2() {
        TempMobEffect effect = new TempMobEffect(MobEffectCategory.HARMFUL, 0xF44336, false, 1);
        effect.addAttributeModifier(Attributes.MOVEMENT_SPEED, id("heat_2_speed"), -0.06F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        effect.addAttributeModifier(Attributes.MINING_EFFICIENCY, id("heat_2_mining"), -0.12F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        effect.addAttributeModifier(Attributes.ATTACK_DAMAGE, id("heat_2_damage"), -1.0, AttributeModifier.Operation.ADD_VALUE);
        return effect;
    }

    private static MobEffect heat3() {
        TempMobEffect effect = new TempMobEffect(MobEffectCategory.HARMFUL, 0x8B0000, true, 1);
        effect.addAttributeModifier(Attributes.MOVEMENT_SPEED, id("heat_3_speed"), -0.12F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        effect.addAttributeModifier(Attributes.MINING_EFFICIENCY, id("heat_3_mining"), -0.18F, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        effect.addAttributeModifier(Attributes.ATTACK_DAMAGE, id("heat_3_damage"), -2.0, AttributeModifier.Operation.ADD_VALUE);
        effect.addAttributeModifier(Attributes.MAX_HEALTH, id("heat_3_health"), -2.0, AttributeModifier.Operation.ADD_VALUE);
        return effect;
    }

    /**
     * 体温效果：保存档位以便 tick 时施加周期性影响与粒子表现。
     * @param damaging 是否周期性造成伤害（冻伤/热衰竭为 true）
     * @param kind 档位类型（0=寒 1=热 2=免疫），用于选择粒子
     */
    public static class TempMobEffect extends MobEffect {
        private final boolean damaging;
        private final int kind;

        public TempMobEffect(MobEffectCategory category, int color) {
            this(category, color, false, 0);
        }

        public TempMobEffect(MobEffectCategory category, int color, boolean damaging) {
            this(category, color, damaging, 0);
        }

        public TempMobEffect(MobEffectCategory category, int color, boolean damaging, int kind) {
            super(category, color);
            this.damaging = damaging;
            this.kind = kind;
        }

        @Override
        public ParticleOptions createParticleOptions(net.minecraft.world.effect.MobEffectInstance instance) {
            // 背景粒子颜色与效果颜色一致（vanilla 默认工厂行为，保留为显式实现）
            int alpha = instance.isAmbient() ? 38 : 255;
            return ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, (alpha << 24) | (getColor() & 0x00FFFFFF));
        }

        @Override
        public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
            spawnTierParticles(level, entity);
            if (entity instanceof net.minecraft.world.entity.player.Player player) {
                // 燥热（heat_1）：周期性增加饥饿消耗；中暑（heat_2）额外周期性恶心
                boolean isHeat1 = entity.hasEffect(HEAT_1);
                boolean isHeat2 = entity.hasEffect(HEAT_2);
                if (isHeat1 || isHeat2) {
                    player.getFoodData().addExhaustion(0.02F);
                }
                if (isHeat2 && level.getRandom().nextFloat() < 0.02F) {
                    entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.NAUSEA, 60, 0));
                }
                // 冻伤/热衰竭（damaging）：每 2 秒 1 点魔法伤害（已放缓）
                if (damaging && entity.tickCount % 40 == 0) {
                    entity.hurtServer(level, entity.damageSources().magic(), 1.0F);
                }
            }
            return true;
        }

        /** 按档位生成粒子：冷→雪花（档位越高越密）、热→火焰/烟、免疫→金色火花；食物效果（3/4）无粒子。 */
        private void spawnTierParticles(ServerLevel level, LivingEntity entity) {
            if (kind >= 3 || entity.tickCount % 4 != 0) {
                return;
            }
            double dist = 0.6;
            if (kind == 0) {
                // 寒冷：雪花飘落 + 少量烟（哈气）
                level.sendParticles(ParticleTypes.SNOWFLAKE,
                        entity.getX(), entity.getY() + 1.2, entity.getZ(),
                        2, dist, 0.8, dist, 0.05);
                if (entity.tickCount % 12 == 0) {
                    level.sendParticles(ParticleTypes.WHITE_SMOKE,
                            entity.getX(), entity.getY() + 1.6, entity.getZ(),
                            1, 0.2, 0.2, 0.2, 0.03);
                }
            } else if (kind == 1) {
                // 炎热：小火焰上飘 + 热烟
                level.sendParticles(ParticleTypes.SMALL_FLAME,
                        entity.getX(), entity.getY() + 0.4, entity.getZ(),
                        2, dist, 0.6, dist, 0.04);
                if (entity.tickCount % 8 == 0) {
                    level.sendParticles(ParticleTypes.SMOKE,
                            entity.getX(), entity.getY() + 1.4, entity.getZ(),
                            1, 0.25, 0.3, 0.25, 0.02);
                }
            } else {
                // 冷热不侵：金色火花缓缓环绕
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        entity.getX(), entity.getY() + 1.0, entity.getZ(),
                        1, dist, 0.9, dist, 0.02);
                if (entity.tickCount % 16 == 0) {
                    level.sendParticles(ParticleTypes.END_ROD,
                            entity.getX(), entity.getY() + 1.6, entity.getZ(),
                            1, 0.3, 0.3, 0.3, 0.01);
                }
            }
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int tickCount, int amplifier) {
            return tickCount % 20 == 0;
        }
    }
}
