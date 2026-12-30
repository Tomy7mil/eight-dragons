package olympus.boss;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.FxKind;

/** Nobody passes the strait: Scylla takes who comes near, and Charybdis, the whirlpool that answers to her, takes who stays away. */
final class Scylla extends Boss {
    Scylla(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.SCYLLA);
    }

    @Override
    protected void addAttacks() {
        this.add("slam").range(0, 9).weight(14).rest(30).lock(13).at(2, () -> {
            for (int i : new int[]{-1, 1}) this.tellLane(this.position(), this.forward().yRot(i * 0.12F), 9.5, 1.3, 16);
        }).at(18, () -> {
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 2, 0.7F);
            for (int i : new int[]{-1, 1}) {
                Vec3 d = this.forward().yRot(i * 0.12F);
                this.lane(this.position(), d, 9.5, 1.3, 1.1F, 0.6, 0.4);
                for (int k = 3; k < 10; k += 3) this.fx(FxKind.IMPACT, this.floor(this.position().add(d.scale(k)).add(0, 1, 0)), 1.6F, 18);
            }
            if (this.phase() > 1) this.ripple(this.floor(this.ahead(7, 1, 0)), 10, 0.7, 0.6F);
        });
        // whoever stands right beside her is safe from the tips
        this.add("spin").range(0, 7).weight(11).rest(90).lock(1).at(1, () -> this.tellRing(this.position(), 3, 8.6, 15)).at(15, () -> this.slash(7.6, 0)).at(16, () -> {
            this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.5F);
            for (LivingEntity e : this.foes(this.position(), 8.6)) if (e.position().subtract(this.position()).horizontalDistance() > 3) this.hit(e, this.kind.theme, 1, this.position(), 1.1, 0.35);
        });
        this.add("dogs").range(0, 5).weight(13).rest(50).lock(24).at(2, () -> this.tellCone(5, 50, 12)).at(14, () -> this.snap(0.75F)).at(20, () -> this.snap(0.75F)).at(26, () -> this.snap(1));
        this.add("orbs", "cast").range(5, 30).weight(12).rest(90).every(t -> {
            if (t < 10 || t > 32 || t % (this.phase() > 1 ? 4 : 6) != 0 || this.getTarget() == null) return;
            this.sound(SoundEvents.PLAYER_SPLASH, 1.4F, 1.4F);
            Vec3 from = this.ahead(1.4, 4.4, 1.2);
            this.shoot(Missile.Kind.ORB, from, from.add(this.forward().yRot((float) this.random.nextGaussian() * 0.6F)).add(0, 0.4, 0), 0.5, 0.6F).seek(this.getTarget(), 0.07).push(0.5);
        });
        this.add("charybdis", "call").range(4, 40).weight(13).rest(260).at(20, () -> {
            this.sound(SoundEvents.ELDER_GUARDIAN_CURSE, 2, 0.6F);
            if (this.getTarget() == null) return;
            this.zone(Zone.Kind.WHIRLPOOL, this.floor(this.getTarget().position()), 4.4F, 170, 0.4F).follow(this.getTarget(), this.phase() > 1 ? 0.07 : 0.045);
            if (this.phase() > 1) this.zone(Zone.Kind.WHIRLPOOL, this.somewhere(6, 16), 4, 170, 0.4F);
        });
        this.add("arms", "stomp").range(6, 30).weight(12).rest(110).at(10, () -> {
            LivingEntity target = this.getTarget();
            if (target == null) return;
            for (int i = 0; i < 3 + this.phase() * 2; i++) this.later(i * 7, () -> {
                if (target.isAlive()) this.zone(Zone.Kind.SERPENTS, this.floor(target.position().add(target.getDeltaMovement().multiply(8, 0, 8))), 2, 60, 0.8F);
            });
        });
        this.add("tide", "sweep").phase(2).range(4, 30).weight(12).rest(160).at(3, () -> {
            for (int i = -1; i <= 1; i++) this.tellLane(this.position(), this.forward().yRot(i * 0.7F), 22, 2.4, 12);
        }).at(15, () -> {
            this.sound(SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, 0.6F);
            for (int i = -1; i <= 1; i++) this.wall(Theme.WATER, this.position().add(this.forward().yRot(i * 0.7F).scale(3)), this.forward().yRot(i * 0.7F), 2.4, 0.62, 32, 0.9F);
        });
    }

    private void snap(float power) {
        this.sound(SoundEvents.PHANTOM_BITE, 2, 0.6F);
        for (LivingEntity e : this.foes(this.position(), 6)) this.weaken(e, MobEffects.SLOWNESS, 30, 0);
        this.slash(4.4, 2);
        this.cone(5, 52, power, 0.3, 0.1);
    }

    @Override
    protected float stride() {
        return 6;
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.ELDER_GUARDIAN_DEATH;
    }

    @Override
    public float pitch() {
        return 0.6F;
    }
}
