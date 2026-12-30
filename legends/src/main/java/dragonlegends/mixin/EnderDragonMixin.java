package dragonlegends.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dragonlegends.fight.Sky;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The game lets nobody but players hurt the dragon of the End. Those who go with a player, and the dragons that they have tamed, may help. */
@Mixin(EnderDragon.class)
abstract class EnderDragonMixin {
    @WrapOperation(method = "hurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/boss/enderdragon/EnderDragonPart;Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean friends(DamageSource source, TagKey<DamageType> tag, Operation<Boolean> original) {
        Entity by = source.getEntity();
        return original.call(source, tag) || by instanceof OwnableEntity pet && pet.getOwner() instanceof Player;
    }

    /** A crystal gives back the same share as ever, whatever there is of it now. */
    @WrapOperation(method = "checkCrystals", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;setHealth(F)V"))
    private void mend(EnderDragon dragon, float health, Operation<Void> original) {
        original.call(dragon, dragon.getHealth() + dragon.getMaxHealth() / 400);
    }

    /** Where it walks nothing that somebody has built falls to dust; in the air it is as wild as ever. */
    @Inject(method = "checkWalls", at = @At("HEAD"), cancellable = true)
    private void walk(ServerLevel level, AABB box, CallbackInfoReturnable<Boolean> back) {
        if (((EnderDragon) (Object) this).getPhaseManager().getCurrentPhase().getPhase() == Sky.GROUND) back.setReturnValue(false);
    }

    /** It does not rise into nothing: it falls. */
    @WrapOperation(method = "tickDeath", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
    private void fall(EnderDragon dragon, net.minecraft.world.entity.MoverType type, net.minecraft.world.phys.Vec3 way, Operation<Void> original) {
        dragonlegends.fight.LastFall.tick(dragon);
    }

    /** No explosions over a body that stays; the light that leaves it is enough. */
    @WrapOperation(method = {"tickDeath", "aiStep"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void quiet(net.minecraft.world.level.Level level, net.minecraft.core.particles.ParticleOptions what, double x, double y, double z, double vx, double vy, double vz, Operation<Void> original) {
        if (((EnderDragon) (Object) this).dragonDeathTime == 0) original.call(level, what, x, y, z, vx, vy, vz);
    }

    @Inject(method = "tickDeath", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;remove(Lnet/minecraft/world/entity/Entity$RemovalReason;)V"))
    private void stays(org.spongepowered.asm.mixin.injection.callback.CallbackInfo info) {
        dragonlegends.fight.LastFall.leave((EnderDragon) (Object) this);
    }
}
