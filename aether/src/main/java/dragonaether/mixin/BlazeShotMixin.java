package dragonaether.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dragonaether.Content;
import dragonaether.mob.FrostShot;
import dragonaether.mob.IceBlaze;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** An ice blaze shoots when a blaze does, as often and from the same place; only what flies is of frost. */
@Mixin(targets = "net.minecraft.world.entity.monster.Blaze$BlazeAttackGoal")
public abstract class BlazeShotMixin {
    @Shadow
    @Final
    private Blaze blaze;

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean dragonAether$frost(Level level, Entity shot, Operation<Boolean> add) {
        return add.call(level, this.blaze instanceof IceBlaze && shot instanceof SmallFireball fire ? FrostShot.insteadOf(fire) : shot);
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;levelEvent(Lnet/minecraft/world/entity/Entity;ILnet/minecraft/core/BlockPos;I)V"))
    private void dragonAether$sound(Level level, Entity not, int event, BlockPos pos, int data, Operation<Void> play) {
        if (this.blaze instanceof IceBlaze) level.playSound(null, pos, Content.BLAZE_SHOOT.get(), this.blaze.getSoundSource(), 2, 0.9F + level.getRandom().nextFloat() * 0.2F);
        else play.call(level, not, event, pos, data);
    }
}
