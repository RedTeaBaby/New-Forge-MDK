package com.example.pastyear;

import java.util.function.Supplier;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * 配置界面注册（A1）：Mod 列表 → 年岁变迁 → 配置。
 * <p>
 * 本类引用了客户端专属类（Screen 系），因此必须放在独立类里，
 * 由 {@link PastyearMod} 在 dist==CLIENT 分支中调用——服务端永不解析/加载本类，
 * 若把 lambda 直接写在 PastyearMod 内，JVM 类验证阶段就会加载 Screen 导致服务端崩溃。
 */
final class ClientConfigScreen {
    private ClientConfigScreen() {
    }

    static void register(ModContainer container) {
        Supplier<IConfigScreenFactory> factory =
                () -> (modContainer, parent) -> new ConfigurationScreen(modContainer, parent);
        container.registerExtensionPoint(IConfigScreenFactory.class, factory);
    }
}
