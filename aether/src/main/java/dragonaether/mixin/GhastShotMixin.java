package dragonaether.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dragonaether.Content;
import dragonaether.Voices;
import dragonaether.mob.HailBall;
import dragonaether.mob.Skyray;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A skyray spits when a ghast does; its ball is of hail. */
@Mixin(targets = "net.minecraft.world.entity.monster.Ghast$GhastShootFireballGoal")
public abstract class GhastShotMixin {
    @Shadow
    @Final
    private Ghast ghast;

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean dragonAether$hail(Level level, Entity shot, Operation<Boolean> add) {
        return add.call(level, this.ghast instanceof Skyray && shot instanceof LargeFireball fire ? HailBall.insteadOf(fire) : shot);
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;levelEvent(Lnet/minecraft/world/entity/Entity;ILnet/minecraft/core/BlockPos;I)V"))
    private void dragonAether$sound(Level level, Entity not, int event, BlockPos pos, int data, Operation<Void> play) {
        if (this.ghast instanceof Skyray) level.playSound(null, pos, event == 1015 ? Content.RAY_WARN.get() : Voices.named("entity.skyray.shoot"), this.ghast.getSoundSource(), 10, 1);
        else play.call(level, not, event, pos, data);
    }
}
