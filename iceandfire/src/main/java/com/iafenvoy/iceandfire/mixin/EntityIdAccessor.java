package com.iafenvoy.iceandfire.mixin;

import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.atomic.AtomicInteger;

// 26.4: the entity id counter moved from Entity to ServerLevel (ServerLevel.getNextEntityId)
@Mixin(ServerLevel.class)
public interface EntityIdAccessor {
    @Accessor("ENTITY_COUNTER")
    static AtomicInteger iceandfire$getEntityCounter() {
        throw new AssertionError();
    }
}
