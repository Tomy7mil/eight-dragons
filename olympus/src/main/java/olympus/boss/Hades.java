package olympus.boss;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.mob.Guardian;
import olympus.net.FxKind;
import olympus.net.Payloads;

/** The unseen one. He walks inside the shadows and drinks lives; a wall between him and his victim, or enough pain, cuts the thread. */
final class Hades extends Boss {
    private Vec3 way = Vec3.ZERO;
    private float pain;
    private boolean drinking, gone;

    Hades(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.HADES);
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.66F, 0.33F};
    }

    @Override
    protected void addAttacks() {
        this.swing(this.add("sweep"), 2, 15, 6, 85, 1, 0.9, 0.25, 0).range(0, 5).weight(13).pause(8);
        this.swing(this.add("backhand"), 2, 15, 6, 85, 1, 0.9, 0.25, 1).range(0, 5).weight(11).pause(8);
        this.add("thrust").range(0, 6).weight(12).lock(9).at(1, () -> this.tellLane(this.position(), this.forward(), 7, 1.1, 11)).at(12, () -> {
            this.sound(SoundEvents.TRIDENT_THROW.value(), 2, 0.5F);
            this.fx(FxKind.SLASH, this.position().add(0, 2.6, 0), this.forward(), 6.6F, 3, 8);
            for (LivingEntity e : this.foes(this.ahead(4, 0, 0), 4)) this.weaken(e, MobEffects.WITHER, 60, 1);
            this.lane(this.position(), this.forward(), 7, 1.2, 1.1F, 0.6, 0.2);
        });
        // disappears into the floor and comes out where nobody looks
        this.add("sink").range(3, 34).weight(14).rest(130).lock(4).at(3, () -> this.sound(SoundEvents.WARDEN_DIG, 2, 0.7F)).at(12, () -> {
            this.gone = true;
            this.fx(FxKind.HANDS, this.position(), 2, 24);
        }).at(15, () -> {
            LivingEntity target = this.getTarget();
            this.way = target == null ? this.position() : this.floor(target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(1.5)));
            this.tellCircle(this.way, 3.4, 17);
        }).at(24, () -> this.teleportTo(this.way.x, this.way.y, this.way.z)).at(32, () -> {
            this.gone = false;
            this.fx(FxKind.HANDS, this.position(), 3.4F, 26);
            this.fx(FxKind.ERUPT, this.position(), 3, 20);
            this.sound(SoundEvents.WARDEN_EMERGE, 2, 1.4F);
            this.circle(this.position(), 3.4, 1.2F, 0.7, 0.55);
        });
        this.add("skulls", "cast").range(5, 32).weight(12).rest(80).every(t -> {
            if (t < 10 || t > 32 || t % (this.phase() > 2 ? 4 : 6) != 0 || this.getTarget() == null) return;
            this.sound(SoundEvents.WITHER_SHOOT, 1, 0.8F);
            Vec3 from = this.ahead(1.2, 3.8, 1);
            this.shoot(Missile.Kind.SKULL, from, from.add(this.forward().yRot((float) this.random.nextGaussian() * 0.6F)).add(0, 0.3, 0), 0.6, 0.7F).seek(this.getTarget(), 0.08).scale(1.3F).onHit(e -> this.weaken(e, MobEffects.WITHER, 60, 0));
        });
        this.add("drain").range(2, 14).weight(12).rest(260).at(2, () -> {
            this.sound(SoundEvents.SOUL_ESCAPE.value(), 4, 0.5F);
            this.fx(FxKind.CHARGE, this.ahead(1.4, 3.4, 1), 1.4F, 14);
            this.pain = 0;
        }).at(12, () -> this.drinking = true).at(60, () -> this.drinking = false).every(t -> {
            LivingEntity target = this.getTarget();
            if (!this.drinking || t % 6 != 0 || target == null || this.distanceTo(target) > 16 || !this.hasLineOfSight(target)) return;
            Payloads.fx(this.server(), FxKind.TETHER, Theme.SOUL, target.getBoundingBox().getCenter(), Vec3.ZERO, 1, 0, 9, this.getId());
            if (!this.hit(target, Theme.SOUL, 0.3F, this.position(), -0.01, 0)) return;
            this.weaken(target, MobEffects.SLOWNESS, 14, 1);
            this.heal(5);
        });
        this.add("graves", "call").range(0, 34).weight(12).rest(150).at(20, () -> {
            this.sound(SoundEvents.WITHER_AMBIENT, 3, 0.4F);
            for (int i = 0; i < 6 + this.phase() * 3; i++) {
                int n = i;
                this.later(i * 5, () -> this.fall(Theme.SOUL, FxKind.HANDS, n % 3 == 0 && this.getTarget() != null ? this.floor(this.getTarget().position()) : this.somewhere(1, this.kind.arena * 0.75), 2.6, 20, 0.9F, e -> this.weaken(e, MobEffects.SLOWNESS, 60, 3)));
            }
        });
        this.add("shades", "throw").range(0, 34).weight(8).rest(480).at(14, () -> {
            this.sound(SoundEvents.EVOKER_PREPARE_SUMMON, 3, 0.5F);
            this.summon(Guardian.Kind.SHADE, 2 + this.phase(), 6);
        });
    }

    @Override
    public boolean isInvulnerable() {
        return this.gone || super.isInvulnerable();
    }

    @Override
    protected float defend(DamageSource source, float amount) {
        if (this.gone) return 0;
        if (this.drinking && (this.pain += amount) > 45) {
            this.drinking = false;
            this.later(1, () -> this.stun(75));
        }
        return amount;
    }

    @Override
    protected void stopAttack() {
        this.drinking = this.gone = false;
        super.stopAttack();
    }

    @Override
    protected float stride() {
        return 6;
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.WITHER_SPAWN;
    }

    @Override
    public float pitch() {
        return 0.6F;
    }
}
