package dragonrealms.bond;

import dragonrealms.people.Folks;
import dragonrealms.people.Said;
import dragonrealms.saga.Arcana;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** What somebody can do once their quest of loyalty is over: one thing for each way to fight. */
final class Perk {
    private final Companion who;
    private int ready;
    /** the next blow of a shadow counts three times */
    private boolean sharp;

    Perk(Companion who) {
        this.who = who;
    }

    static boolean has(Soul soul) {
        return soul != null && soul.quest == 2;
    }

    /** Its name among all that they can do. */
    String id() {
        return "perk:" + this.who.battle.style().name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Ticks until it can be done again. */
    int left() {
        return Math.max(0, this.ready - this.who.tickCount);
    }

    float power() {
        if (!this.sharp) return 1;
        this.sharp = false;
        return 3;
    }

    private void done(int rest) {
        this.ready = this.who.tickCount + rest;
        Folks.shout(this.who);
        this.who.shows(this.id());
        if (this.who.getRandom().nextInt(2) == 0) Said.tell(this.who, Said.pick("bond.dragon_realms.perk." + this.who.battle.style().name().toLowerCase(java.util.Locale.ROOT), this.who.getRandom()));
    }

    private List<LivingEntity> foes(ServerLevel level, Vec3 at, double r) {
        return level.getEntitiesOfClass(LivingEntity.class, net.minecraft.world.phys.AABB.ofSize(at, r * 2, 5, r * 2), e -> e.position().distanceToSqr(at) < r * r && this.who.battle.allowed(e) && (e instanceof Mob m && m.getTarget() != null || e == this.who.battle.target()));
    }

    /** Tries it whenever it fits. @return whether this tick was spent on it */
    boolean tick(ServerLevel level, LivingEntity target, @Nullable ServerPlayer lead) {
        if (!has(this.who.bond()) || this.who.tickCount < this.ready || this.who.tickCount % 4 != 0 || !this.who.saga().on(this.id())) return false;
        return switch (this.who.battle.style()) {
            case BLADE -> this.whirl(level);
            case TANK -> this.wall(level, lead);
            case ARCHER -> this.rain(level, target);
            case MAGE -> this.star(level, target);
            case HEALER -> false;
            case THIEF -> this.shadow(level, target);
        };
    }

    /** The sword all around. */
    private boolean whirl(ServerLevel level) {
        List<LivingEntity> near = this.foes(level, this.who.position(), 3.6);
        if (near.size() < 2) return false;
        this.who.swingForAttack(InteractionHand.MAIN_HAND);
        for (LivingEntity e : near) {
            this.who.doHurtTarget(level, e);
            Vec3 away = e.position().subtract(this.who.position()).horizontal().normalize();
            e.push(away.x * 0.5, 0.25, away.z * 0.5);
        }
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, this.who.getX() + Math.cos(a) * 2, this.who.getY(0.55), this.who.getZ() + Math.sin(a) * 2, 1, 0, 0, 0, 0);
        }
        level.playSound(null, this.who, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 1.2F, 0.7F);
        this.done(200);
        return true;
    }

    /** A wall for whoever is about to fall. */
    private boolean wall(ServerLevel level, @Nullable ServerPlayer lead) {
        LivingEntity weak = null;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.who.getBoundingBox().inflate(12, 5, 12), e -> (e instanceof ServerPlayer || e instanceof Companion c && !c.down()) && e.isAlive() && e.getHealth() < e.getMaxHealth() * 0.35F)) if (weak == null || e == lead) weak = e;
        if (weak == null) return false;
        weak.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 3), this.who);
        weak.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 1), this.who);
        this.who.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 1));
        for (LivingEntity e : this.foes(level, weak.position(), 9)) if (e instanceof Mob mob && mob.getMaxHealth() < 300) mob.setTarget(this.who);
        level.sendParticles(ParticleTypes.END_ROD, weak.getX(), weak.getY(0.5), weak.getZ(), 30, 0.6, 0.8, 0.6, 0.05);
        level.playSound(null, weak, SoundEvents.SHIELD_BLOCK.value(), SoundSource.NEUTRAL, 1.4F, 0.6F);
        this.done(800);
        return true;
    }

    private boolean rain(ServerLevel level, LivingEntity target) {
        if (target.distanceToSqr(this.who) < 25 || !this.who.hasLineOfSight(target) || this.foes(level, target.position(), 5).size() < 2 && target.getMaxHealth() < 80) return false;
        List<LivingEntity> under = this.foes(level, target.position(), 5);
        for (int i = 0; i < 14; i++) {
            Vec3 at = under.isEmpty() ? target.position() : under.get(i % under.size()).position();
            AbstractArrow arrow = ProjectileUtil.getMobArrow(this.who, new ItemStack(Items.ARROW), 1, this.who.bond().gear.getItem(Soul.BOW));
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.setBaseDamage(4 + this.who.bond().level * 0.08);
            arrow.setPos(at.x + this.who.getRandom().nextGaussian() * 0.5, at.y + 11 + i * 0.5, at.z + this.who.getRandom().nextGaussian() * 0.5);
            arrow.shoot(0, -1, 0, 1.6F, 3);
            level.addFreshEntity(arrow);
        }
        this.who.playSound(SoundEvents.CROSSBOW_SHOOT, 1.3F, 0.7F);
        this.done(360);
        return true;
    }

    private boolean star(ServerLevel level, LivingEntity target) {
        if (!Arms.MAGIC || !this.who.hasLineOfSight(target) || target.distanceToSqr(this.who) < 36 || this.foes(level, target.position(), 5).size() < 2 && target.getMaxHealth() < 80) return false;
        Arcana.star(level, this.who, target, this.who.spellForce());
        this.done(500);
        return true;
    }

    /** Out of sight, and behind the enemy. */
    private boolean shadow(ServerLevel level, LivingEntity target) {
        if (target.distanceToSqr(this.who) > 144) return false;
        Vec3 behind = Ground.floor(level, target.position().subtract(Vec3.directionFromRotation(0, target.getYRot()).scale(1.3 + target.getBbWidth() / 2)), 1);
        if (behind == null) return false;
        level.sendParticles(ParticleTypes.SMOKE, this.who.getX(), this.who.getY(0.5), this.who.getZ(), 24, 0.3, 0.6, 0.3, 0.02);
        this.who.snapTo(behind.x, behind.y, behind.z, this.who.yawTo(target.position()), 0);
        this.who.needsSync = true;
        this.who.stride.stop();
        level.sendParticles(ParticleTypes.SMOKE, behind.x, behind.y + 1, behind.z, 24, 0.3, 0.6, 0.3, 0.02);
        this.sharp = true;
        this.who.swingForAttack(InteractionHand.MAIN_HAND);
        this.who.doHurtTarget(level, target);
        this.sharp = false;
        level.playSound(null, this.who, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.NEUTRAL, 1, 0.6F);
        this.done(340);
        return true;
    }

    /** The miracle of a healer: whoever is about to die, or has just fallen, stands again. */
    boolean miracle(ServerLevel level, @Nullable ServerPlayer lead) {
        if (!has(this.who.bond()) || this.who.tickCount < this.ready || this.who.tickCount % 5 != 0 || !this.who.saga().on(this.id())) return false;
        LivingEntity weak = lead != null && lead.isAlive() && lead.getHealth() < lead.getMaxHealth() * 0.25F && lead.distanceToSqr(this.who) < 256 ? lead : null;
        if (weak == null) for (Companion c : level.getEntitiesOfClass(Companion.class, this.who.getBoundingBox().inflate(16, 6, 16), Companion::down)) weak = c;
        if (weak == null) return false;
        if (weak instanceof Companion c && c.down()) c.help(this.who, 1000);
        weak.heal(weak.getMaxHealth() * 0.5F);
        weak.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1), this.who);
        weak.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 2), this.who);
        level.sendParticles(ParticleTypes.END_ROD, weak.getX(), weak.getY(0.5), weak.getZ(), 50, 0.5, 1.4, 0.5, 0.04);
        if (Arms.MAGIC) Arcana.light(level, weak);
        level.playSound(null, weak, SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 1, 1.6F);
        this.done(2400);
        return true;
    }
}
