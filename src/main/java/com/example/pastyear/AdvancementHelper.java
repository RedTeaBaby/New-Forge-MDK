package com.example.pastyear;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * 进度授予工具：按 id 查找并授予指定 criteria。
 */
public final class AdvancementHelper {
    private AdvancementHelper() {
    }

    /** 授予进度的某个 criteria；进度不存在时静默跳过。 */
    public static void grant(ServerPlayer player, String path, String criterion) {
        @Nullable AdvancementHolder holder = player.level().getServer().getAdvancements()
                .get(Identifier.fromNamespaceAndPath(PastyearMod.MODID, path));
        if (holder != null) {
            player.getAdvancements().award(holder, criterion);
        }
    }
}
