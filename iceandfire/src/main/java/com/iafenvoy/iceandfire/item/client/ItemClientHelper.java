package com.iafenvoy.iceandfire.item.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Client-only helpers for items. Only call from code that runs on the physical client
 * (guarded by {@code level.isClientSide()} or a {@code Dist.CLIENT} check): since 26.x @OnlyIn no longer
 * strips classes, so common item code must not reference client classes directly.
 */
public final class ItemClientHelper {
    private ItemClientHelper() {
    }

    public static boolean isShiftDown() {
        return Minecraft.getInstance().hasShiftDown();
    }

    public static @Nullable Entity getClientEntity(Level level, UUID uuid) {
        return level instanceof ClientLevel clientLevel ? clientLevel.entityStorage.getEntityGetter().get(uuid) : null;
    }
}
