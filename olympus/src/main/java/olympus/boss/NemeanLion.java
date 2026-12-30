package olympus.boss;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.net.FxKind;

/** Its hide turns arrows and blunts swords. It can only be hurt well while it roars, through its open mouth, or when it has jumped in vain. */
final class NemeanLion extends Boss {
    private boolean open;
    private Vec3 prey = Vec3.ZERO;

    NemeanLion(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.NEMEAN_LION);
    }

    @Override
    protected void addAttacks() {
        this.swing(this.add("claw"), 2, 12, 3.8, 60, 1, 0.7, 0.25, 0).range(0, 3).weight(12).pause(5);
        this.swing(this.add("claw2"), 2, 12, 3.8, 60, 1, 0.7, 0.25, 1).range(0, 3).weight(12).pause(5);
        this.swing(this.add("bite"), 2, 10, 3.6, 30, 1.3F, 0.3, 0.1, 2).range(0, 3).weight(9);
        this.add("pounce").range(4, 20).weight(16).rest(120).lock(9).at(3, () -> {
            LivingEntity target = this.getTarget();
            this.prey = this.floor(target == null ? this.ahead(8, 0, 0) : target.position());
            this.tellCircle(this.prey, 3, 23);
        }).at(12, () -> {
            this.sound(SoundEvents.RAVAGER_ATTACK, 2, 0.8F);
            this.leap(this.prey, 14, 3.2, () -> {
                this.fx(FxKind.IMPACT, this.position(), 3, 20);
                this.sound(SoundEvents.GENERIC_EXPLODE.value(), 1, 1);
                if (this.circle(this.position(), 3, 1.4F, 0.6, 0.35) == 0) this.stun(this.phase() > 1 ? 45 : 65);
                else if (this.phase() > 1) this.ripple(this.position(), 10, 0.8, 0.6F);
            });
        });
        this.add("roar").range(0, 14).weight(9).rest(180).at(2, () -> this.tellCone(9, 40, 12)).at(14, () -> {
            this.open = true;
            this.roar();
        }).every(t -> {
            if (t == 38) this.open = false;
            if (t < 14 || t > 36 || t % 5 != 0) return;
            this.cone(9, 40, 0.25F, 0.35, 0.05);
            for (LivingEntity e : this.foes(this.position(), 10)) this.weaken(e, MobEffects.WEAKNESS, 80, 0);
        });
        this.add("stomp").range(0, 9).weight(7).rest(130).at(2, () -> this.tellCircle(this.position(), 3.4, 18)).at(20, () -> {
            this.circle(this.position(), 3.4, 1, 0.7, 0.45);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.5F, 0.8F);
            this.ripple(this.position(), 13, 0.75, 0.7F);
            if (this.phase() > 1) for (int i = 0; i < 6; i++) this.fall(this.kind.theme, FxKind.IMPACT, this.somewhere(2, this.kind.arena * 0.7), 2, 22 + i * 4, 0.8F, e -> {
            });
        });
        this.add("hunt", "gallop").phase(2).range(4, 26).weight(12).rest(200).length(64).lock(8).pause(20).every(t -> {
            if (this.getTarget() != null) this.face(this.getTarget().position(), 3.2F);
            if (t % 4 == 0) this.playStepSound(this.blockPosition(), this.getBlockStateOn());
            if (this.slide(this.forward(), 0.52) && t > 10) this.stopAttack();
            this.touch(0.3, 1, 1, 0.4);
        });
    }

    @Override
    protected float defend(DamageSource source, float amount) {
        if (this.stunned() || this.open) return amount * (this.open ? 1.3F : 1);
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            this.sound(SoundEvents.SHIELD_BLOCK.value(), 1, 1.6F);
            return 0;
        }
        return amount * 0.45F;
    }

    @Override
    protected void stopAttack() {
        this.open = false;
        super.stopAttack();
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.POLAR_BEAR_WARNING;
    }

    @Override
    public float pitch() {
        return 0.45F;
    }
}
