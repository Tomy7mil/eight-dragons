package dragonvoid.mixin;

import dragonvoid.mob.TheVoid;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/** Spells and thrown things often look only for what lives, and a limb of The Void is none of that by itself: who strikes a limb strikes it. */
@Mixin(ProjectileUtil.class)
abstract class ProjectileUtilMixin {
    @Inject(method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;", at = @At("RETURN"), cancellable = true)
    private static void dragonVoid$look(Entity except, Vec3 from, Vec3 to, AABB box, Predicate<Entity> matching, double most, CallbackInfoReturnable<EntityHitResult> info) {
        EntityHitResult limb = TheVoid.limb(except.level(), except, from, to, matching, 0, most, info.getReturnValue());
        if (limb != null) info.setReturnValue(limb);
    }

    @Inject(method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;", at = @At("RETURN"), cancellable = true)
    private static void dragonVoid$fly(Level level, Entity source, Vec3 from, Vec3 to, AABB box, Predicate<Entity> matching, float margin, CallbackInfoReturnable<EntityHitResult> info) {
        EntityHitResult limb = TheVoid.limb(level, source, from, to, matching, margin, Double.MAX_VALUE, info.getReturnValue());
        if (limb != null) info.setReturnValue(limb);
    }
}
