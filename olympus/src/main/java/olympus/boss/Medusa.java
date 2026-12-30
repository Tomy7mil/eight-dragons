package olympus.boss;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Content;
import olympus.Sounds;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.HashMap;
import java.util.Map;

/** The queen of the gorgons. Her eyes turn to stone whoever looks at them; look away, stand behind a column, or lift a shield as bright as a mirror. */
final class Medusa extends Boss {
    private final Map<Integer, Integer> looked = new HashMap<>();

    Medusa(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.MEDUSA);
    }

    @Override
    protected void addAttacks() {
        this.swing(this.add("tail"), 2, 14, 5.5, 110, 1, 1.1, 0.35, 0).range(0, 5).weight(12);
        this.swing(this.add("lunge"), 2, 12, 5, 34, 1.1F, 0.5, 0.2, 2).range(1, 6).weight(12).at(12, () -> {
            for (LivingEntity e : this.foes(this.ahead(3, 0, 0), 3)) this.weaken(e, MobEffects.POISON, 80, 1);
        }).every(t -> {
            if (t > 9 && t < 14) this.slide(this.forward(), 0.5);
        });
        this.add("bow").range(5, 24).weight(14).rest(70).lock(20).at(4, () -> this.fx(FxKind.CHARGE, this.ahead(1.4, 2.4, 0.6), 0.9F, 14)).at(18, () -> this.arrows(3)).at(24, () -> {
            if (this.phase() > 1) this.arrows(5);
        });
        this.add("gaze").range(2, 22).weight(16).rest(260).pause(20).length(74).lock(60).at(0, () -> {
            this.looked.clear();
            this.sound(Sounds.HISS, 3, 0.5F);
            this.fx(FxKind.CHARGE, this.eyes(), 1.6F, 20);
            Payloads.fx(this.server(), FxKind.TELL_CONE, this.kind.theme, this.position(), this.forward(), 20, 26, 20, this.getId());
        }).at(20, () -> {
            this.sound(SoundEvents.ELDER_GUARDIAN_CURSE, 1.5F, 0.6F);
            this.fx(FxKind.GAZE, this.eyes(), this.forward(), 20, 26, Math.round(44 / this.tempo()));
        }).every(t -> {
            if (t >= 20 && t < 64) this.look();
        });
        this.add("serpents", "call").range(0, 20).weight(10).rest(170).at(20, () -> {
            this.sound(SoundEvents.EVOKER_PREPARE_ATTACK, 2, 0.7F);
            LivingEntity target = this.getTarget();
            if (target == null) return;
            Vec3 at = this.floor(target.position());
            this.zone(Zone.Kind.SERPENTS, at, 2.4F, 70, 0.9F);
            for (int i = 0; i < 3 + this.phase() * 2; i++) {
                Vec3 more = this.somewhere(2, this.kind.arena * 0.7);
                this.later(5 + i * 5, () -> this.zone(Zone.Kind.SERPENTS, more, 2.2F, 70, 0.8F));
            }
        });
        this.add("spit", "cast").phase(2).range(3, 18).weight(10).rest(120).at(12, () -> {
            this.sound(SoundEvents.LLAMA_SPIT, 2, 0.6F);
            for (int i = -2; i <= 2; i++) {
                Vec3 d = this.forward().yRot(i * 0.3F).add(0, 0.42, 0);
                this.shoot(Missile.Kind.GLOB, this.eyes(), this.eyes().add(d), 0.72, 0.7F).onLand(at -> this.zone(Zone.Kind.VENOM, this.floor(at), 2, 120, 0.35F));
            }
        });
        this.add("slither", "dash").range(6, 26).weight(9).rest(110).lock(8).at(1, () -> this.tellLane(this.position(), this.forward(), 12, 1.2, 9)).every(t -> {
            if (t < 10 || t > 22) return;
            this.slide(this.forward(), 0.95);
            this.touch(0.4, 0.9F, 0.8, 0.3);
        });
    }

    private Vec3 eyes() {
        return this.ahead(0.7, this.getBbHeight() * 0.88, 0);
    }

    private void arrows(int n) {
        LivingEntity target = this.getTarget();
        if (target == null) return;
        this.sound(SoundEvents.ARROW_SHOOT, 2, 0.7F);
        Vec3 from = this.ahead(1.2, 2.4, 0.5), d = target.getBoundingBox().getCenter().subtract(from).normalize();
        for (int i = 0; i < n; i++)
            this.shoot(Missile.Kind.ARROW, from, from.add(d.yRot((i - (n - 1) / 2F) * 0.13F).add(0, 0.03, 0)), 1.25, 0.7F).onHit(e -> this.weaken(e, MobEffects.POISON, 90, 1));
    }

    /** Who sees her eyes turns to stone little by little; who has a shield up sends the look back. */
    private void look() {
        Vec3 eyes = this.eyes();
        for (LivingEntity e : this.foes(this.position(), 20)) {
            Vec3 to = e.getEyePosition().subtract(eyes), flat = to.multiply(1, 0, 1).normalize();
            if (flat.dot(this.forward()) < 0.88 || !this.hasLineOfSight(e)) continue;
            double facing = e.getLookAngle().dot(to.normalize().scale(-1));
            if (e.isBlocking() && facing > 0.6) {
                Payloads.fx(this.server(), FxKind.BEAM, this.kind.theme, e.getEyePosition(), eyes, 0.5F, 0, 12, -1);
                this.sound(SoundEvents.SHIELD_BLOCK.value(), 2, 1.4F);
                this.stun(110);
                return;
            }
            if (e instanceof Player && facing < 0.35) continue;
            int n = this.looked.merge(e.getId(), 1, Integer::sum);
            if (n % 6 == 0) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, Math.min(4, n / 6)), this);
            if (n == 22) {
                this.looked.put(e.getId(), -30);
                e.addEffect(new MobEffectInstance(Content.PETRIFIED, 60 + 15 * this.phase(), 0), this);
                this.fx(FxKind.PETRIFY, e.position(), 1, 20);
                this.soundAt(e.position(), Sounds.STONE_PLACE, 2, 0.5F);
                this.hit(e, this.kind.theme, 0.8F, this.position(), 0, 0);
            }
        }
    }

    @Override
    protected void onPhase(int phase) {
        super.onPhase(phase);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            this.zone(Zone.Kind.SERPENTS, this.floor(this.centre().add(Math.cos(a) * 7, 0, Math.sin(a) * 7)), 2, 70, 0.8F);
        }
    }

    @Override
    protected float stride() {
        return 7;
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.GHAST_SCREAM;
    }

    @Override
    public float pitch() {
        return 0.6F;
    }
}
