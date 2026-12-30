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
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.List;

/** The Styx made his body hard, all but the heel by which his mother held him: go round him and strike low. */
final class Achilles extends Boss {
    private boolean guarding;
    private int answer;
    private Missile spear;
    private Vec3 prey = Vec3.ZERO;

    Achilles(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.ACHILLES);
    }

    @Override
    protected void addAttacks() {
        this.add("flurry").range(0, 5).weight(15).lock(25).at(2, () -> this.lunge(8)).at(9, () -> this.stab(0.7F)).at(10, () -> this.lunge(7)).at(17, () -> this.stab(0.7F)).at(19, () -> this.lunge(8)).at(27, () -> this.stab(1.1F));
        this.swing(this.add("sweep"), 2, 15, 4.6, 85, 0.9F, 0.9, 0.25, 0).range(0, 4).weight(10);
        this.add("bash").range(0, 2.5).weight(10).rest(70).at(1, () -> this.tellCone(2.6, 45, 10)).at(11, () -> {
            this.sound(SoundEvents.SHIELD_BLOCK.value(), 2, 0.6F);
            this.fx(FxKind.IMPACT, this.ahead(1.4, 2, 0), 1.4F, 12);
            this.cone(2.6, 50, 0.6F, 1.5, 0.35);
        });
        this.add("throw").range(6, 26).weight(12).rest(160).lock(13).at(2, () -> this.tellLane(this.position(), this.forward(), 22, 0.7, 13)).at(14, () -> {
            if (this.getTarget() == null) return;
            this.sound(SoundEvents.TRIDENT_THROW.value(), 2, 0.8F);
            Vec3 from = this.ahead(0.8, 3.2, 0);
            this.hide("weapon", true);
            this.spear = this.shoot(Missile.Kind.SPEAR, from, this.getTarget().getBoundingBox().getCenter(), 1.7, 1.3F).scale(1.2F).push(0.8).stick(24);
        });
        this.add("rush", "charge").range(5, 26).weight(14).rest(130).length(46).lock(10).pause(14).at(0, () -> this.tellLane(this.position(), this.forward(), 16, 1, 11)).every(t -> {
            if (t < 12) return;
            if (t % 5 == 0) this.fx(FxKind.IMPACT, this.position(), 0.8F, 10);
            boolean wall = this.slide(this.forward(), 0.85);
            if (this.touch(0.6, 1.2F, 1.2, 0.4) > 0 || wall || t > 34) this.stopAttack();
        });
        this.add("leap").range(4, 20).weight(12).rest(110).lock(10).at(4, () -> {
            this.prey = this.floor(this.getTarget() == null ? this.ahead(8, 0, 0) : this.getTarget().position());
            this.tellCircle(this.prey, 3, 27);
        }).at(12, () -> this.leap(this.prey, 19, 5, () -> {
            this.fx(FxKind.IMPACT, this.position(), 3, 20);
            this.sound(SoundEvents.ANVIL_LAND, 1.4F, 0.6F);
            this.circle(this.position(), 3, 1.3F, 0.7, 0.4);
            if (this.phase() > 1) this.ripple(this.position(), 12, 0.8, 0.6F);
        }));
        this.add("guard").range(0, 14).weight(7).rest(200).lock(60).at(8, () -> {
            this.guarding = true;
            this.answer = 0;
        }).at(60, () -> this.guarding = false);
        this.add("wrath", "call").phase(2).range(0, 26).weight(10).rest(260).at(20, () -> {
            this.roar();
            // his fury runs along the ground in all directions
            for (int i = 0; i < 6; i++) this.wall(Theme.GOLD, this.position(), this.forward().yRot(i * (float) Math.PI / 3), 1.5, 0.7, 24, 0.8F);
        });
    }

    private void lunge(int ticks) {
        this.tellLane(this.position(), this.forward(), 5.4, 0.8, ticks - 1);
    }

    private void stab(float power) {
        this.slide(this.forward(), 0.6);
        this.sound(SoundEvents.PLAYER_ATTACK_STRONG, 2, 0.7F);
        this.fx(FxKind.SLASH, this.position().add(0, 2, 0), this.forward(), 5.4F, 3, 8);
        this.lane(this.position(), this.forward(), 5.6, 0.9, power, 0.4, 0.1);
    }

    @Override
    protected float defend(DamageSource source, float amount) {
        Vec3 from = source.getSourcePosition();
        if (from == null) return amount;
        boolean behind = from.subtract(this.position()).multiply(1, 0, 1).normalize().dot(this.forward()) < 0.15;
        if (behind && this.low(source)) {
            Payloads.fx(this.server(), FxKind.IMPACT, Theme.BLOOD, this.ahead(-0.5, 0.4, 0), 1.6F, 18);
            this.sound(SoundEvents.PLAYER_ATTACK_CRIT, 3, 0.6F);
            if (!this.stunned()) this.stun(80);
            return amount * 2;
        }
        if (behind || this.stunned()) return amount;
        this.sound(SoundEvents.SHIELD_BLOCK.value(), 1, 1.2F);
        if (this.guarding) {
            if (++this.answer >= 2 && source.getEntity() instanceof LivingEntity && this.gapTo(from) < 5) {
                this.guarding = false;
                this.force("bash");
            }
            return 0;
        }
        return amount * 0.4F;
    }

    private double gapTo(Vec3 at) {
        return at.subtract(this.position()).horizontalDistance();
    }

    /** whether the blow came in close to the floor */
    private boolean low(DamageSource source) {
        double top = this.getY() + 1.1;
        if (source.getDirectEntity() != null && source.getDirectEntity() != source.getEntity()) return source.getDirectEntity().getY() < top;
        if (!(source.getEntity() instanceof LivingEntity by)) return false;
        Vec3 eye = by.getEyePosition();
        return this.getBoundingBox().inflate(0.35).clip(eye, eye.add(by.getLookAngle().scale(8))).map(p -> p.y < top).orElse(false);
    }

    @Override
    protected void stopAttack() {
        this.guarding = false;
        super.stopAttack();
    }

    @Override
    protected void customServerAiStep(net.minecraft.server.level.ServerLevel level) {
        super.customServerAiStep(level);
        if (this.isHidden("weapon") && (this.spear == null || this.spear.isRemoved())) this.hide("weapon", false);
    }

    @Override
    public List<String> hideable() {
        return List.of("weapon");
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.PILLAGER_CELEBRATE;
    }

    @Override
    public float pitch() {
        return 0.6F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_DAMAGE;
    }
}
