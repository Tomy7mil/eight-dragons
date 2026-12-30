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

/** Three beasts in one body: the lion burns what is in front, the goat shakes the earth, the serpent watches its back. */
final class Chimera extends Boss {
    private Vec3 prey = Vec3.ZERO;

    Chimera(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.CHIMERA);
    }

    @Override
    protected void addAttacks() {
        this.swing(this.add("claw"), 2, 12, 4, 60, 1, 0.7, 0.25, 0).range(0, 3).weight(11);
        this.swing(this.add("bite"), 2, 10, 3.8, 30, 1.2F, 0.3, 0.1, 2).range(0, 3).weight(9).at(10, () -> {
            for (LivingEntity e : this.foes(this.ahead(3, 0, 0), 2)) e.igniteForSeconds(3);
        });
        this.add("breath").range(1, 11).weight(14).rest(130).lock(9).at(1, () -> {
            this.tellCone(9, 30, 13);
            this.fx(FxKind.CHARGE, this.mouth(), 1.6F, 12);
        }).every(t -> {
            if (t < 14 || t > 50) return;
            if (this.getTarget() != null) this.face(this.getTarget().position(), 2.2F);
            this.breathe(Theme.FIRE, this.mouth(), t, 9, 30, 0.4F, e -> e.igniteForSeconds(4));
            if (this.phase() > 1 && t % 12 == 0) this.zone(Zone.Kind.FLAMES, this.floor(this.ahead(5, 1, 0)), 1.8F, 90, 0.35F);
        });
        this.add("goat").range(0, 14).weight(10).rest(120).at(2, () -> {
            this.sound(SoundEvents.GOAT_SCREAMING_PREPARE_RAM, 3, 0.6F);
            this.tellCircle(this.position(), 3.4, 16);
        }).at(18, () -> {
            this.sound(SoundEvents.GOAT_SCREAMING_RAM_IMPACT, 3, 0.5F);
            this.fx(FxKind.IMPACT, this.position(), 3.4F, 20);
            this.circle(Theme.EARTH, this.position(), 3.4, 0.9F, 0.7, 0.5);
            this.ripple(this.position(), 14, 0.7, 0.7F);
            this.later(12, () -> this.ripple(this.position(), 14, 0.7, 0.7F));
            if (this.phase() > 1) this.later(24, () -> this.ripple(this.position(), 14, 0.7, 0.7F));
        });
        this.add("spit").range(3, 20).weight(12).rest(90).lock(22).at(14, this::venom).at(22, this::venom);
        this.add("pounce").range(5, 20).weight(11).rest(150).lock(9).at(3, () -> {
            this.prey = this.floor(this.getTarget() == null ? this.ahead(8, 0, 0) : this.getTarget().position());
            this.tellCircle(this.prey, 3.2, 23);
        }).at(12, () -> this.leap(this.prey, 14, 3.4, () -> {
            this.fx(FxKind.ERUPT, this.position(), 3.2F, 20);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.4F, 0.8F);
            this.circle(this.position(), 3.2, 1.2F, 0.7, 0.4);
            for (int i = 0; i < 4; i++) this.zone(Zone.Kind.FLAMES, this.floor(this.position().add(Math.cos(i * 1.57) * 3, 1, Math.sin(i * 1.57) * 3)), 1.6F, 90, 0.35F);
        }));
        this.add("tailspin").range(0, 4).weight(8).rest(90).lock(1).at(1, () -> this.tellCircle(this.position(), 5, 13)).at(13, () -> this.slash(4.4, 0)).at(14, () -> {
            this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.6F);
            this.circle(this.position(), 5, 0.9F, 1, 0.3);
        });
        this.add("volcano", "stomp").phase(2).range(0, 24).weight(12).rest(220).at(20, () -> {
            this.roar();
            for (int i = 0; i < 10; i++) {
                Vec3 at = i % 4 == 0 && this.getTarget() != null ? this.floor(this.getTarget().position()) : this.somewhere(2, this.kind.arena * 0.75);
                this.later(i * 5, () -> this.zone(Zone.Kind.GEYSER, at, 2, 46, 1));
            }
        });
    }

    private void venom() {
        LivingEntity target = this.getTarget();
        if (target == null) return;
        this.sound(SoundEvents.LLAMA_SPIT, 2, 0.6F);
        Vec3 from = this.ahead(-0.6, 4.6, 0), to = target.getBoundingBox().getCenter();
        for (int i = -1; i <= 1; i++)
            this.shoot(Theme.VENOM, Missile.Kind.GLOB, from, from.add(to.subtract(from).yRot(i * 0.2F)).add(0, from.distanceTo(to) * 0.16, 0), 0.95, 0.6F).onHit(e -> this.weaken(e, MobEffects.POISON, 100, 1))
                    .onLand(at -> this.zone(Theme.VENOM, Zone.Kind.VENOM, this.floor(at), 1.6F, 80, 0.25F));
    }

    @Override
    public Vec3 mouth() {
        return this.ahead(2.4, 2.4, 0);
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.RAVAGER_ROAR;
    }

    @Override
    public float pitch() {
        return 0.55F;
    }
}
