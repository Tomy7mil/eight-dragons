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
import olympus.net.Payloads;

/** Father of all monsters, buried under Etna by Zeus. Even the gods fled from him, turned into animals. */
final class Typhon extends Boss {
    Typhon(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.TYPHON);
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.7F, 0.35F};
    }

    @Override
    protected void addAttacks() {
        this.add("hammer").range(0, 8).weight(14).rest(30).lock(12).at(4, () -> this.tellCircle(this.ahead(6.4, 0, 0), 4.6, 18)).at(22, () -> {
            Vec3 at = this.floor(this.ahead(6.4, 1, 0));
            this.fx(FxKind.ERUPT, at, 4.6F, 24);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 3, 0.5F);
            this.circle(at, 4.6, 1.3F, 1, 0.5);
            this.ripple(at, 16, 0.75, 0.7F);
            if (this.phase() > 1) for (int i = -2; i <= 2; i++) this.wall(Theme.FIRE, at, this.forward().yRot(i * 0.5F), 1.4, 0.7, 26, 0.8F);
        });
        this.swing(this.add("sweep"), 2, 15, 7.4, 90, 1, 1.5, 0.4, 0).range(0, 6).weight(12);
        this.swing(this.add("backhand"), 2, 15, 7.4, 90, 1, 1.5, 0.4, 1).range(0, 6).weight(9);
        Attack vipers = this.add("vipers").range(0, 10).weight(13).rest(70).lock(26).at(2, () -> this.tellCone(9, 55, 12));
        for (int i = 0; i < 4; i++) vipers.at(14 + i * 4, () -> {
            this.sound(SoundEvents.PHANTOM_BITE, 2, 0.4F);
            this.slash(7, this.random.nextInt(3));
            this.cone(9, 55, 0.45F, 0.2, 0.05);
            for (LivingEntity e : this.foes(this.ahead(4, 0, 0), 6)) this.weaken(e, MobEffects.POISON, 80, 1);
        });
        this.add("breath").range(2, 20).weight(14).rest(170).lock(11).at(1, () -> {
            this.tellCone(15, 26, 15);
            this.fx(FxKind.CHARGE, this.mouth(), 3, 14);
        }).every(t -> {
            if (t < 16 || t > 60) return;
            if (this.getTarget() != null) this.face(this.getTarget().position(), 1.5F);
            this.breathe(Theme.FIRE, this.mouth(), t, 15, 26, 0.4F, e -> e.igniteForSeconds(5));
            if (t % 8 == 0) this.zone(Zone.Kind.FLAMES, this.floor(this.ahead(5 + this.random.nextInt(8), 1, this.random.nextGaussian() * 2)), 2, 120, 0.3F);
        });
        this.add("gale").range(0, 34).weight(12).rest(260).at(12, () -> this.gust(1)).at(24, () -> this.gust(-1)).at(36, () -> this.gust(1)).at(48, () -> {
            this.gust(-1);
            for (int i = 0; i < this.phase(); i++) this.zone(Theme.WIND, Zone.Kind.HURRICANE, this.somewhere(6, 22), 3, 260, 0.5F).follow(this.getTarget(), 0.07 + i * 0.03);
        });
        this.add("throw").range(8, 40).weight(12).rest(110).lock(14).at(2, () -> {
            if (this.getTarget() != null) this.tellCircle(this.floor(this.getTarget().position()), 4, 30);
        }).at(14, () -> {
            LivingEntity target = this.getTarget();
            if (target == null) return;
            this.sound(SoundEvents.IRON_GOLEM_ATTACK, 4, 0.4F);
            // a piece of the mountain, and what falls from it
            Vec3 from = this.ahead(2, 7.4, 0), to = target.position();
            for (int i = 0; i < 1 + this.phase(); i++) {
                Vec3 at = i == 0 ? to : to.add(this.random.nextGaussian() * 5, 0, this.random.nextGaussian() * 5);
                this.shoot(Missile.Kind.ROCK, from, at.add(0, from.distanceTo(at) * 0.26, 0), 1.3, 1).scale(i == 0 ? 3 : 2).blast(i == 0 ? 4 : 2.6, 0.9F * (float) this.kind.damage).onLand(p -> this.zone(Zone.Kind.FLAMES, this.floor(p), 2, 120, 0.3F));
            }
        });
        this.add("etna", "call").range(0, 40).weight(13).rest(220).at(20, () -> {
            this.roar();
            for (int i = 0; i < 9 + this.phase() * 4; i++) {
                int n = i;
                this.later(i * 4, () -> this.zone(Zone.Kind.GEYSER, n % 4 == 0 && this.getTarget() != null ? this.floor(this.getTarget().position()) : this.somewhere(3, this.kind.arena * 0.8), 2.4F, 46, 0.9F));
            }
        });
        this.add("poison", "cast").phase(2).range(4, 34).weight(11).rest(120).every(t -> {
            if (t < 10 || t > 34 || t % 3 != 0 || this.getTarget() == null) return;
            this.sound(SoundEvents.LLAMA_SPIT, 1.6F, 0.5F);
            Vec3 from = this.ahead(1, 7.4, this.random.nextGaussian() * 2), to = this.getTarget().position().add(this.random.nextGaussian() * 3, 0, this.random.nextGaussian() * 3);
            this.shoot(Theme.VENOM, Missile.Kind.GLOB, from, to.add(0, from.distanceTo(to) * 0.2, 0), 1.1, 0.6F).scale(1.3F).onHit(e -> this.weaken(e, MobEffects.POISON, 80, 1)).onLand(p -> this.zone(Theme.VENOM, Zone.Kind.VENOM, this.floor(p), 1.7F, 100, 0.2F));
        });
        this.add("cataclysm", "phase").phase(3).range(0, 40).weight(12).rest(460).pause(50).at(34, () -> {
            this.roar();
            this.zone(Theme.THUNDER, Zone.Kind.STORM, this.centre(), this.kind.arena * 0.8F, 260, 0.8F);
            for (int k = 0; k < 3; k++) this.later(k * 18, () -> {
                this.ripple(this.position(), 26, 0.8, 0.8F);
                this.fx(FxKind.ERUPT, this.position(), 6, 24);
            });
        });
    }

    /** a beat of his wings that throws everybody back */
    private void gust(int side) {
        this.sound(SoundEvents.ENDER_DRAGON_FLAP, 4, 0.5F);
        for (int i = -2; i <= 2; i++) this.shoot(Theme.WIND, Missile.Kind.GUST, this.ahead(2, 1.4, side), this.ahead(2, 1.4, side).add(this.forward().yRot(i * 0.4F)), 1.1, 0.3F).scale(1.8F).push(1.3).pierce();
    }

    @Override
    protected void onPhase(int phase) {
        super.onPhase(phase);
        for (int i = 0; i < 12; i++) this.zone(Zone.Kind.GEYSER, this.floor(this.position().add(Math.cos(i * 0.5236) * 9, 1, Math.sin(i * 0.5236) * 9)), 2.4F, 46, 0.9F);
        Payloads.fx(this.server(), FxKind.SUMMON, Theme.FIRE, this.position(), Vec3.ZERO, 8, 0, 40, -1);
    }

    @Override
    public Vec3 mouth() {
        return this.ahead(1.4, 7.4, 0);
    }

    @Override
    protected float stride() {
        return 6;
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.ENDER_DRAGON_GROWL;
    }

    @Override
    public float pitch() {
        return 0.5F;
    }
}
