package com.iafenvoy.iceandfire.mixin;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 26.4 lets nothing ride on a player on the server, so a hatchling sat on the shoulder of its owner only on their own screen. */
@Mixin(Entity.class)
public class HatchlingRideMixin {
    @WrapOperation(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;canSerialize()Z"))
    private boolean onTheShoulder(EntityType<?> type, Operation<Boolean> original, Entity vehicle, boolean force, boolean tell) {
        return original.call(type) || vehicle instanceof Player && (Object) this instanceof DragonBaseEntity dragon && dragon.getDragonStage() < 2;
    }
}
