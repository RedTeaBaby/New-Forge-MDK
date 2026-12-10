package com.example.pastyear;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.neoforge.common.PercentageAttribute;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 恒温属性（与护甲值、击退抗性同级的原生属性）：
 * 注册名 pastyear:thermal_insulation，取值 0~0.95（比例），默认 0，
 * 与击退抗性一样用 PercentageAttribute 以百分比形式显示在 tooltip。
 * 盔甲通过 ItemAttributeModifierEvent 挂载 ADD_VALUE 修饰，tooltip 中与护甲值同区显示，
 * 其他模组可用 {@code event.addModifier(ThermalAttribute.THERMAL_INSULATION, ...)} 自行适配。
 */
public final class ThermalAttribute {
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, PastyearMod.MODID);

    public static final Holder<Attribute> THERMAL_INSULATION =
            ATTRIBUTES.register("thermal_insulation",
                    () -> new PercentageAttribute("attribute.name.pastyear.thermal_insulation", 0.0, 0.0, 0.95).setSyncable(true));

    private ThermalAttribute() {
    }

    /** 属性 ID（供修饰器与语言键）。 */
    public static Identifier modifierId() {
        return Identifier.fromNamespaceAndPath(PastyearMod.MODID, "thermal_insulation");
    }
}
