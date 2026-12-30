package olympus.boss;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.FxKind;
import olympus.net.Payloads;

/** Father of gods. His thunder always announces where it will fall; the calm after his storm is the moment to strike. */
final class Zeus extends Boss {
    Zeus(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.ZEUS);
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.66F, 0.33F};
    }

    @Override
    protected void addAttacks() {
        this.swing(this.add("sweep"), 2, 15, 5.4, 85, 1, 1, 0.3, 0).range(0, 4).weight(12).pause(8);
        this.add("thrust").range(0, 7).weight(12).lock(9).pause(8).at(1, () -> this.tellLane(this.position(), this.forward(), 9, 1, 11)).at(12, () -> {
            this.arc(this.ahead(1.4, 3, 0), this.floor(this.ahead(10, 1, 0)).add(0, 1, 0));
            this.lane(this.position(), this.forward(), 9, 1.1, 1.1F, 0.8, 0.2);
        });
        this.add("throw").range(5, 34).weight(14).rest(50).lock(13).at(2, () -> this.fx(FxKind.CHARGE, this.ahead(-0.4, 5, -1.2), 1.4F, 12)).at(14, () -> this.spear(1)).at(20, () -> {
            if (this.phase() > 1) this.spear(0.8F);
        }).at(26, () -> {
            if (this.phase() > 2) this.spear(0.8F);
        });
        this.add("clap").range(0, 14).weight(12).rest(110).at(1, () -> this.tellCircle(this.position(), 4, 13)).at(14, () -> {
            this.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 5, 0.8F);
            this.sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 3, 0.6F);
            this.fx(FxKind.IMPACT, this.position(), 4, 20);
            this.circle(this.position(), 4, 1.1F, 1.2, 0.5);
            this.ripple(this.position(), 18, 0.85, 0.8F);
            if (this.phase() > 1) this.later(12, () -> this.ripple(this.position(), 18, 0.85, 0.8F));
        });
        this.add("judgement", "cast").range(4, 34).weight(13).rest(120).every(t -> {
            if (t < 10 || t > 34 || t % 6 != 0) return;
            for (LivingEntity e : this.foes(this.centre(), this.kind.arena + 6)) this.fall(Theme.THUNDER, FxKind.STRIKE, this.floor(e.position()), 2.2, 18, 0.9F, q -> {
            });
        });
        // becomes light for a moment
        this.add("flash", "leap").range(7, 34).weight(11).rest(120).lock(6).at(2, () -> {
            LivingEntity target = this.getTarget();
            if (target == null) return;
            Vec3 to = this.floor(target.position()), from = this.position().add(0, 3, 0);
            this.tellCircle(to, 3.2, 14);
            this.later(14, () -> {
                this.fx(FxKind.STRIKE, this.position(), 2, 14);
                this.teleportTo(to.x, to.y, to.z);
                this.arc(from, to.add(0, 3, 0));
                this.fx(FxKind.STRIKE, to, 3.2F, 16);
                this.sound(SoundEvents.TRIDENT_THUNDER.value(), 3, 0.9F);
                this.circle(to, 3.2, 1.2F, 0.9, 0.5);
            });
        });
        this.add("storm").phase(2).range(0, 36).weight(14).rest(360).pause(70).at(2, () -> this.fx(FxKind.CHARGE, this.position().add(0, 6, 0), 3, 20)).at(14, () -> {
            this.roar();
            this.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 6, 0.6F);
            this.zone(Zone.Kind.STORM, this.centre(), this.kind.arena * 0.8F, 200, 0.9F);
        }).every(t -> {
            if (t >= 18 && t <= 66 && t % 4 == 0) this.fall(Theme.THUNDER, FxKind.STRIKE, this.somewhere(1, this.kind.arena * 0.85), 2.2, 20, 1, q -> {
            });
        });
        // the last fire of Olympus turns with him
        this.add("ray", "cast").phase(3).range(4, 34).weight(13).rest(220).lock(9).at(1, () -> {
            this.fx(FxKind.CHARGE, this.ahead(1.6, 3.6, 0.8), 2, 13);
            this.tellLane(this.position(), this.forward(), 26, 1.2, 13);
        }).every(t -> {
            if (t < 14 || t > 36) return;
            if (this.getTarget() != null) this.face(this.getTarget().position(), 1.5F);
            Vec3 end = this.ahead(26, 0.8, 0);
            Payloads.fx(this.server(), FxKind.BEAM, Theme.THUNDER, this.ahead(1.8, 3.4, 0.6), end, 0.9F, 0, 3, -1);
            if (t % 4 != 0) return;
            this.sound(SoundEvents.TRIDENT_THUNDER.value(), 1, 1.8F);
            this.lane(this.position(), this.forward(), 26, 1.2, 0.6F, 0.3, 0.1);
        });
    }

    private void spear(float power) {
        LivingEntity target = this.getTarget();
        if (target == null) return;
        this.sound(SoundEvents.TRIDENT_THUNDER.value(), 2, 1.3F);
        Vec3 from = this.ahead(1, 4.4, -0.8);
        this.shoot(Missile.Kind.BOLT, from, target.position().add(target.getDeltaMovement().multiply(4, 0, 4)).add(0, 0.6, 0), 1.6, power).scale(1.6F).blast(2.6, 0.7F * (float) this.kind.damage).onHit(this::chain);
    }

    /** jumps from one to the next */
    private void chain(LivingEntity from) {
        LivingEntity last = from;
        for (LivingEntity e : this.foes(from.position(), 7)) {
            if (e == from) continue;
            this.arc(last.getBoundingBox().getCenter(), e.getBoundingBox().getCenter());
            this.hit(e, Theme.THUNDER, 0.5F, last.position(), 0.2, 0.1);
            last = e;
        }
    }

    private void arc(Vec3 a, Vec3 b) {
        Payloads.fx(this.server(), FxKind.BOLT, Theme.THUNDER, a, b, 0.35F, 0, 10, -1);
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.LIGHTNING_BOLT_THUNDER;
    }

    @Override
    public float pitch() {
        return 0.7F;
    }
}
