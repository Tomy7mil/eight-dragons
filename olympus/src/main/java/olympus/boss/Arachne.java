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
import olympus.mob.Guardian;
import olympus.net.FxKind;

/** She wove better than a goddess and paid for it. Whoever stays in one place ends up inside her cloth. */
final class Arachne extends Boss {
    private Vec3 prey = Vec3.ZERO;

    Arachne(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.ARACHNE);
    }

    @Override
    protected void addAttacks() {
        this.add("stab").range(0, 4).weight(14).at(2, () -> this.tellCone(4.6, 34, 12)).at(14, () -> this.leg(-0.7)).at(15, () -> this.tellCone(4.6, 34, 7)).at(22, () -> this.leg(0.7));
        this.swing(this.add("sweep"), 2, 15, 4.4, 75, 0.9F, 0.8, 0.25, 0).range(0, 3).weight(8);
        this.add("weave").range(4, 22).weight(13).rest(80).lock(16).at(16, () -> {
            LivingEntity target = this.getTarget();
            if (target == null) return;
            this.sound(SoundEvents.SPIDER_AMBIENT, 2, 1.4F);
            Vec3 from = this.ahead(1.6, 3, 0);
            int n = this.phase() + 1;
            for (int i = -n; i <= n; i += 2) this.shoot(Missile.Kind.WEB, from, from.add(target.getEyePosition().subtract(from).yRot(i * 0.13F)).add(0, 0.6, 0), 0.95, 0.5F).onHit(e -> {
                this.weaken(e, MobEffects.SLOWNESS, 60, 3);
                this.weaken(e, MobEffects.WEAKNESS, 80, 0);
            }).onLand(at -> this.zone(Zone.Kind.WEB, this.floor(at), 2.2F, 160, 0.15F));
        });
        this.add("venom", "cast").range(4, 18).weight(9).rest(110).at(12, () -> this.spit(3)).at(20, () -> this.spit(3)).at(28, () -> {
            if (this.phase() > 1) this.spit(5);
        });
        this.add("jump").range(4, 24).weight(14).rest(120).lock(9).at(4, () -> {
            this.prey = this.floor(this.getTarget() == null ? this.ahead(8, 0, 0) : this.getTarget().position());
            this.tellCircle(this.prey, 3.6, 26);
        }).at(11, () -> {
            this.sound(SoundEvents.SPIDER_AMBIENT, 2, 0.6F);
            this.leap(this.prey, 19, 7, () -> {
                this.fx(FxKind.IMPACT, this.position(), 3.6F, 20);
                this.circle(this.position(), 3.6, 1.2F, 0.7, 0.4);
                this.zone(Zone.Kind.WEB, this.position(), 3.4F, 140, 0.15F);
                if (this.phase() > 1) this.ripple(this.position(), 11, 0.75, 0.6F);
            });
        });
        this.add("brood", "call").range(0, 24).weight(9).rest(420).at(20, () -> {
            this.sound(SoundEvents.SPIDER_DEATH, 2, 0.5F);
            this.summon(Guardian.Kind.SPIDERLING, 2 + this.phase(), 6);
        });
        // a ring of cloth around whoever she wants, and then she comes
        this.add("cocoon", "weave").phase(2).range(4, 22).weight(11).rest(240).at(8, () -> {
            LivingEntity target = this.getTarget();
            if (target == null) return;
            Vec3 at = target.position();
            for (int i = 0; i < 7; i++) {
                double a = i * Math.PI / 4;
                Vec3 p = this.floor(at.add(Math.cos(a) * 4.4, 1, Math.sin(a) * 4.4));
                this.later(i * 2, () -> this.zone(Zone.Kind.WEB, p, 1.9F, 150, 0.15F));
            }
            this.fall(Theme.WEB, FxKind.HANDS, this.floor(at), 2.6, 34, 1.1F, e -> this.weaken(e, MobEffects.SLOWNESS, 60, 2));
        });
    }

    private void leg(double side) {
        this.sound(SoundEvents.TRIDENT_HIT_GROUND, 1.6F, 0.7F);
        this.fx(FxKind.IMPACT, this.ahead(3.6, 0, side), 1.3F, 14);
        this.cone(4.6, 36, 0.9F, 0.35, 0.15);
        for (LivingEntity e : this.foes(this.ahead(3.6, 0, 0), 2)) this.weaken(e, MobEffects.POISON, 60, 0);
    }

    private void spit(int n) {
        LivingEntity target = this.getTarget();
        if (target == null) return;
        this.sound(SoundEvents.LLAMA_SPIT, 2, 0.8F);
        Vec3 from = this.ahead(1.4, 3, 0.8), to = target.getBoundingBox().getCenter();
        for (int i = 0; i < n; i++) this.shoot(Theme.VENOM, Missile.Kind.GLOB, from, from.add(to.subtract(from).yRot((i - (n - 1) / 2F) * 0.16F)).add(0, from.distanceTo(to) * 0.17, 0), 0.95, 0.5F).onHit(e -> this.weaken(e, MobEffects.POISON, 80, 1));
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.SPIDER_DEATH;
    }

    @Override
    public float pitch() {
        return 0.4F;
    }
}
