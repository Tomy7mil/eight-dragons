package olympus.boss;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.FxKind;
import olympus.net.Payloads;

/** The giant of bronze that walked around Crete. Steel hardly marks him, but he gets hotter with every blow he gives, until his own fire stops him. */
final class Talos extends Boss {
    private int heat;

    Talos(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.TALOS);
    }

    @Override
    protected void addAttacks() {
        this.add("stomp").range(0, 7).weight(12).rest(40).at(1, () -> this.tellCircle(this.position(), 4, 15)).at(16, () -> {
            this.quake(this.position(), 4, 1);
            this.ripple(this.position(), 14, 0.65, 0.7F);
        });
        this.add("hammer").range(0, 7).weight(12).rest(60).lock(12).at(4, () -> this.tellCircle(this.ahead(6, 0, 0), 3.8, 18)).at(22, () -> {
            Vec3 at = this.floor(this.ahead(6, 0, 0));
            this.quake(at, 3.8, 1.4F);
            this.zone(Zone.Kind.FLAMES, at, 2.6F, 100, 0.3F);
            if (this.phase() > 1) for (int i = -1; i <= 1; i++) this.wall(Theme.FIRE, at, this.forward().yRot(i * 0.6F), 1.4, 0.7, 18, 0.7F);
        });
        this.swing(this.add("sweep"), 2, 15, 6.4, 75, 1, 1.4, 0.35, 0).range(0, 5).weight(12);
        this.add("throw").range(6, 28).weight(14).rest(70).lock(14).at(2, () -> {
            if (this.getTarget() != null) this.tellCircle(this.floor(this.getTarget().position()), 3, 26);
        }).at(14, () -> {
            LivingEntity target = this.getTarget();
            if (target == null) return;
            this.sound(SoundEvents.IRON_GOLEM_ATTACK, 3, 0.5F);
            Vec3 from = this.ahead(2, 6, 0), to = target.position();
            this.shoot(Missile.Kind.ROCK, from, to.add(0, from.distanceTo(to) * 0.28, 0), 1.25, 1).scale(2).blast(3, 1.1F * (float) this.kind.damage);
        });
        // the vents of the foundry
        this.add("steam", "call").range(0, 24).weight(9).rest(180).at(20, () -> {
            this.roar();
            for (int i = 0; i < 6 + this.phase() * 3; i++) {
                Vec3 at = i % 3 == 0 && this.getTarget() != null ? this.floor(this.getTarget().position()) : this.somewhere(2, this.kind.arena * 0.7);
                this.later(i * 5, () -> this.zone(Zone.Kind.GEYSER, at, 2, 46, 0.8F));
            }
        });
        // the heart opens and burns a line on the floor
        this.add("heart", "cast").phase(2).range(4, 26).weight(12).rest(160).lock(8).at(1, () -> {
            this.fx(FxKind.CHARGE, this.heart(), 2, 16);
            this.tellLane(this.position(), this.forward(), 22, 1.2, 14);
        }).every(t -> {
            if (t < 16 || t > 34) return;
            if (this.getTarget() != null) this.face(this.getTarget().position(), 1.4F);
            Vec3 end = this.floor(this.ahead(8 + (t - 16) * 0.7, 1, 0));
            Payloads.fx(this.server(), FxKind.BEAM, Theme.FIRE, this.heart(), end, 0.7F, 0, 3, -1);
            if (t % 3 == 0) {
                this.sound(SoundEvents.BEACON_DEACTIVATE, 1.4F, 0.6F);
                this.fx(FxKind.IMPACT, end, 1.6F, 12);
                this.zone(Zone.Kind.FLAMES, end, 1.3F, 70, 0.3F);
                this.lane(this.position(), this.forward(), 21, 1.2, 0.5F, 0.2, 0.05);
            }
        });
    }

    private Vec3 heart() {
        return this.ahead(1, 5.1, 0);
    }

    private void quake(Vec3 at, double radius, float power) {
        this.fx(FxKind.IMPACT, at, (float) radius, 24);
        this.sound(SoundEvents.GENERIC_EXPLODE.value(), 2, 0.6F);
        this.sound(SoundEvents.ANVIL_LAND, 1, 0.5F);
        this.circle(at, radius, power, 0.9, 0.5);
    }

    @Override
    protected void stopAttack() {
        boolean struck = this.busy();
        super.stopAttack();
        if (struck && this.state() == State.FIGHTING && ++this.heat >= (this.phase() > 1 ? 5 : 4)) {
            this.heat = 0;
            this.later(8, () -> {
                this.sound(SoundEvents.FIRE_EXTINGUISH, 3, 0.5F);
                this.fx(FxKind.ERUPT, this.position(), 3, 30);
                this.stun(this.phase() > 1 ? 70 : 90);
            });
        }
    }

    @Override
    protected float defend(DamageSource source, float amount) {
        return this.stunned() ? amount * 1.1F : amount * 0.6F;
    }

    @Override
    protected void onReset() {
        this.heat = 0;
    }

    @Override
    public Vec3 mouth() {
        return this.ahead(1, 6.8, 0);
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.WARDEN_ROAR;
    }

    @Override
    public float pitch() {
        return 0.5F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected float stride() {
        return 5;
    }
}
