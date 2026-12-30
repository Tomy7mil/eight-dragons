package dragonrealms.faith.item;

import dragonrealms.faith.FaithContent;
import dragonrealms.faith.Grace;
import dragonrealms.realm.Faith;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** Holy water: thrown, it burns the undead and the demons, and closes the wounds of the others. */
public class Flask extends Lored {
    public Flask(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player, SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS, 0.5F, 0.6F);
        if (level instanceof ServerLevel server) Projectile.spawnProjectileFromRotation(Shot::new, server, stack, player, -20, 0.6F, 1);
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    public static class Shot extends ThrowableItemProjectile {
        public Shot(EntityType<? extends Shot> type, Level level) {
            super(type, level);
        }

        public Shot(Level level, LivingEntity by, ItemStack stack) {
            super(FaithContent.FLASK.get(), by, level, stack);
        }

        @Override
        protected Item getDefaultItem() {
            return FaithContent.HOLY_WATER.get();
        }

        @Override
        protected double getDefaultGravity() {
            return 0.05;
        }

        @Override
        protected void onHit(HitResult hit) {
            super.onHit(hit);
            if (!(this.level() instanceof ServerLevel level)) return;
            level.playSound(null, this, SoundEvents.SPLASH_POTION_BREAK, SoundSource.NEUTRAL, 1, 1.1F);
            level.sendParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.2, this.getZ(), 40, 1, 0.2, 1, 0.1);
            level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.3, this.getZ(), 14, 0.9, 0.3, 0.9, 0.03);
            LivingEntity by = this.getOwner() instanceof LivingEntity e ? e : null;
            for (LivingEntity e : Grace.around(level, this.position(), 3.2, 3)) {
                if (Grace.unholy(e)) {
                    if (e == by || Grace.canHit(by, e)) if (Grace.hit(Faith.CATHOLIC, this, by, e, 8, 0.3, 0.1)) e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120), by);
                } else {
                    e.clearFire();
                    if (by == null || !Grace.canHit(by, e) || e == by) e.heal(4);
                }
            }
            this.discard();
        }
    }
}
