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
import olympus.mob.Guardian;
import olympus.net.FxKind;

/** War itself, with a sword in each hand. Blood makes him faster; a shield held firm against his blows tires him. */
final class Ares extends Boss {
    private int parried;
    private Vec3 prey = Vec3.ZERO;

    Ares(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.ARES);
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.66F, 0.33F};
    }

    @Override
    public float tempo() {
        return super.tempo() + (this.phase() > 2 ? 0.1F : 0);
    }

    @Override
    protected void addAttacks() {
        this.swing(this.add("cross"), 2, 14, 5, 50, 1.2F, 0.7, 0.25, 2).range(0, 4).weight(14).pause(6);
        this.swing(this.add("sweep"), 2, 15, 5, 85, 1, 0.9, 0.25, 0).range(0, 4).weight(11).pause(6);
        this.swing(this.add("backhand"), 2, 15, 5, 85, 1, 0.9, 0.25, 1).range(0, 4).weight(11).pause(6);
        this.add("whirl").range(0, 8).weight(12).rest(120).lock(1).at(1, () -> this.tellCircle(this.position(), 4.6, 9)).every(t -> {
            if (t < 9 || t > 29) return;
            if (this.getTarget() != null) this.slide(this.getTarget().position().subtract(this.position()).multiply(1, 0, 1).normalize(), 0.3);
            if (t % 6 == 4) {
                this.slash(4, 0);
                this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.7F);
                this.circle(this.position(), 4.6, 0.6F, 0.4, 0.15);
            }
        });
        this.add("cleave").range(3, 24).weight(12).rest(70).lock(13).at(3, () -> {
            for (int i = -1; i <= 1; i++) this.tellLane(this.position(), this.forward().yRot(i * 0.5F), 18, 1.5, 15);
        }).at(18, () -> {
            this.sound(SoundEvents.FIRECHARGE_USE, 2, 0.5F);
            this.fx(FxKind.IMPACT, this.ahead(3, 0, 0), 2.4F, 18);
            for (int i = -1; i <= 1; i++) this.wall(Theme.BLOOD, this.position().add(this.forward().yRot(i * 0.5F).scale(2)), this.forward().yRot(i * 0.5F), 1.5, 0.85, 20, 0.9F);
        });
        this.add("leap").range(5, 26).weight(13).rest(100).lock(10).at(4, () -> {
            this.prey = this.floor(this.getTarget() == null ? this.ahead(8, 0, 0) : this.getTarget().position());
            this.tellCircle(this.prey, 3.8, 27);
        }).at(12, () -> this.leap(this.prey, 19, 6, () -> {
            this.fx(FxKind.ERUPT, this.position(), 3.8F, 22);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 2, 0.6F);
            this.circle(this.position(), 3.8, 1.3F, 0.8, 0.45);
            this.ripple(this.position(), 14, 0.8, 0.7F);
        }));
        // the spears of a whole army
        this.add("spears", "call").range(0, 32).weight(11).rest(200).at(20, () -> {
            this.roar();
            for (int i = 0; i < 12 + this.phase() * 5; i++) {
                Vec3 at = i % 4 == 0 && this.getTarget() != null ? this.floor(this.getTarget().position()) : this.somewhere(1, this.kind.arena * 0.8);
                this.later(i * 3, () -> {
                    this.tellCircle(at, 1.5, 22 * this.tempo());
                    this.later(14, () -> this.shoot(Missile.Kind.SPEAR, at.add(0, 13, 0), at, 1.6, 0.9F).scale(1.5F).blast(1.5, 0.7F * (float) this.kind.damage).stick(50));
                });
            }
        });
        this.add("levy", "throw").range(0, 30).weight(8).rest(500).at(14, () -> {
            this.sound(SoundEvents.RAID_HORN.value(), 4, 0.8F);
            this.summon(Guardian.Kind.HOPLITE, 1 + this.phase(), 4);
        });
        this.add("burn", "stomp").phase(3).range(0, 20).weight(12).rest(170).at(1, () -> this.tellCircle(this.position(), 3, 15)).at(16, () -> {
            this.circle(this.position(), 3, 1, 0.8, 0.4);
            for (int r = 1; r <= 3; r++) {
                int ring = r;
                this.later(r * 7, () -> {
                    for (int i = 0; i < ring * 5; i++) this.zone(Zone.Kind.GEYSER, this.floor(this.position().add(Math.cos(i * 6.283 / (ring * 5)) * ring * 4, 1, Math.sin(i * 6.283 / (ring * 5)) * ring * 4)), 1.7F, 40, 0.9F);
                });
            }
        });
    }

    @Override
    public boolean hit(LivingEntity target, Theme theme, float power, Vec3 from, double push, double up) {
        boolean blocking = target.isBlocking(), hurt = super.hit(target, theme, power, from, push, up);
        if (!hurt && blocking && this.busy() && ++this.parried >= 4) {
            this.parried = 0;
            this.later(1, () -> this.stun(85));
        }
        return hurt;
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.RAVAGER_ROAR;
    }

    @Override
    public float pitch() {
        return 0.9F;
    }
}
