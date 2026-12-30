package dragonrealms.saga;

import dragonrealms.people.Citizen;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.xiyu.spartanweaponryunofficial.entity.projectile.JavelinEntity;
import org.xiyu.spartanweaponryunofficial.entity.projectile.ThrowingKnifeEntity;
import org.xiyu.spartanweaponryunofficial.entity.projectile.ThrowingWeaponEntity;
import org.xiyu.spartanweaponryunofficial.entity.projectile.TomahawkEntity;

/** What makes a blow of people more than a number: where it comes from, with what, and what it leaves behind. The same for guards, neighbours, travellers and companions. */
public final class Blows {
    private Blows() {
    }

    /** What the arm and the hand that holds it make of a blow. @param own a blow of the body, not an arrow or a spell */
    public static float power(Citizen who, LivingEntity target, boolean own) {
        Saga s = who.saga();
        Arm arm = Arm.of(who.getMainHandItem());
        float power = 1;
        if (own && !arm.far()) {
            boolean behind = Vec3.directionFromRotation(0, target.getYRot()).dot(who.position().subtract(target.position()).horizontal().normalize()) < -0.15;
            if (behind) power += (arm.sneaks() ? 0.45F : 0.08F) + s.boon(Boon.STEALTH) * 0.6F;
            if (arm.pierces()) power += Math.min(0.25F, target.getArmorValue() * 0.012F);
        }
        if (!who.performs() && who.getRandom().nextFloat() < 0.05F + s.boon(Boon.CRIT)) {
            power += 0.5F;
            if (who.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 10, 0.3, 0.3, 0.3, 0.3);
        }
        return power;
    }

    /** What is left of a blow: dazed, poisoned, and those who stood too close. */
    public static void after(ServerLevel level, Citizen who, LivingEntity target, Arm arm) {
        Saga s = who.saga();
        if (who.spars()) return;
        if (arm.stuns() && who.getRandom().nextInt(5) == 0) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 26, 2), who);
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getEyeY(), target.getZ(), 8, 0.3, 0.1, 0.3, 0.1);
            level.playSound(null, target, SoundEvents.MACE_SMASH_AIR, SoundSource.NEUTRAL, 0.6F, 1.3F);
        }
        float venom = s.boon(Boon.VENOM);
        if (venom > 0 && !arm.stuns() && who.getRandom().nextFloat() < venom) target.addEffect(new MobEffectInstance(MobEffects.POISON, 70, 0), who);
        if (!arm.cleaves()) return;
        Vec3 look = Vec3.directionFromRotation(0, who.getYRot());
        int n = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(1.6, 0.6, 1.6), e -> e != who && e != target && e.isAlive() && who.foe(e))) {
            Vec3 way = e.position().subtract(who.position()).horizontal();
            if (n >= 3 || way.length() > 2.8 + arm.reach + e.getBbWidth() / 2 || way.normalize().dot(look) < 0.2) continue;
            n++;
            e.hurtServer(level, level.damageSources().mobAttack(who), (float) who.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 0.45F);
        }
        if (n > 0) level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY(0.5), target.getZ(), 1, 0, 0, 0, 0);
    }

    /**
     * A blow that is about to fall on somebody of the people who sees it coming.
     *
     * @return what is left of it, 0 if it goes past
     */
    public static float met(Citizen who, LivingEntity by, DamageSource source, float damage) {
        if (source.getDirectEntity() != by || !(who.level() instanceof ServerLevel level)) return damage;
        Saga s = who.saga();
        float d = who.getRandom().nextFloat(), evade = Math.min(0.16F, s.boon(Boon.EVADE)), block = Math.min(0.24F, s.boon(Boon.BLOCK) + (who.getMainHandItem().isEmpty() ? -1 : 0.02F));
        if (d < evade) {
            Vec3 aside = by.position().subtract(who.position()).horizontal().normalize().yRot(who.getRandom().nextBoolean() ? 1.5F : -1.5F).scale(0.35);
            who.push(aside.x, 0.05, aside.z);
            level.playSound(null, who, SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.NEUTRAL, 0.9F, 1.4F);
            level.sendParticles(ParticleTypes.POOF, who.getX(), who.getY() + 0.1, who.getZ(), 4, 0.2, 0.02, 0.2, 0.01);
            return 0;
        }
        if (d < evade + block) {
            level.playSound(null, who, SoundEvents.SHIELD_BLOCK.value(), SoundSource.NEUTRAL, 0.7F, 1.5F);
            level.sendParticles(ParticleTypes.CRIT, who.getX(), who.getY(0.7), who.getZ(), 6, 0.3, 0.2, 0.3, 0.2);
            return damage * 0.45F;
        }
        return damage;
    }

    /** Magic without books: a line of sparks. @return ticks until the next one */
    public static int spark(ServerLevel level, Citizen who, LivingEntity target) {
        Vec3 from = who.getEyePosition().add(who.getLookAngle().scale(0.8)), way = target.getBoundingBox().getCenter().subtract(from);
        for (int i = 0; i < 14; i++) {
            Vec3 p = from.add(way.scale(i / 14.0));
            level.sendParticles(ParticleTypes.WITCH, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0);
        }
        target.hurtServer(level, level.damageSources().indirectMagic(who, who), 4 * who.spellForce());
        level.playSound(null, who, SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.NEUTRAL, 0.7F, 1.5F);
        return 26;
    }

    /** Weapons that are thrown. Only loaded together with Spartan Weaponry; an arrow does without it. */
    public static final class Flying {
        private Flying() {
        }

        /** One that hurts and is gone: nobody may gather what others throw. */
        public static AbstractArrow of(ServerLevel level, Citizen who, Arm arm, ItemStack stack, double damage) {
            ThrowingWeaponEntity thrown = switch (arm) {
                case TOMAHAWK -> new TomahawkEntity(level, who, stack) {
                    @Override
                    protected void tickDespawn() {
                        fade(this);
                    }

                    @Override
                    public void playerTouch(Player player) {
                    }

                    @Override
                    protected void dropAsItem() {
                    }

                    @Override
                    public boolean shouldBeSaved() {
                        return false;
                    }
                };
                case JAVELIN -> new JavelinEntity(level, who, stack) {
                    @Override
                    protected void tickDespawn() {
                        fade(this);
                    }

                    @Override
                    public void playerTouch(Player player) {
                    }

                    @Override
                    protected void dropAsItem() {
                    }

                    @Override
                    public boolean shouldBeSaved() {
                        return false;
                    }
                };
                default -> new ThrowingKnifeEntity(level, who, stack) {
                    @Override
                    protected void tickDespawn() {
                        fade(this);
                    }

                    @Override
                    public void playerTouch(Player player) {
                    }

                    @Override
                    protected void dropAsItem() {
                    }

                    @Override
                    public boolean shouldBeSaved() {
                        return false;
                    }
                };
            };
            thrown.pickup = AbstractArrow.Pickup.DISALLOWED;
            thrown.setWeapon(stack);
            thrown.setBaseDamage(damage);
            return thrown;
        }

        private static void fade(ThrowingWeaponEntity thrown) {
            if (thrown.tickCount > 80) thrown.discard();
        }
    }
}
