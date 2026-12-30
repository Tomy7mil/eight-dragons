package olympus.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.FxKind;

import java.util.List;

/** Lord of the sea and shaker of the earth. Without his trident, while it flies, he is only half a god. */
final class Poseidon extends Boss {
    private Missile trident;

    Poseidon(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.POSEIDON);
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.66F, 0.33F};
    }

    @Override
    protected void addAttacks() {
        this.add("thrust").range(0, 6).weight(14).lock(9).when(this::armed).pause(6).at(1, () -> this.tellLane(this.position(), this.forward(), 7, 1.1, 11)).at(11, () -> this.fx(FxKind.SLASH, this.position().add(0, 2.4, 0), this.forward(), 6.6F, 3, 8)).at(12, () -> {
            this.sound(SoundEvents.TRIDENT_THROW.value(), 2, 0.6F);
            this.lane(this.position(), this.forward(), 7, 1.2, 1.2F, 0.8, 0.2);
        });
        this.swing(this.add("sweep"), 2, 15, 6, 85, 1, 1.1, 0.3, 0).range(0, 5).weight(12).when(this::armed).pause(6);
        this.swing(this.add("backhand"), 2, 15, 6, 85, 1, 1.1, 0.3, 1).range(0, 5).weight(10).when(this::armed).pause(6);
        this.add("throw").range(6, 30).weight(13).rest(130).when(this::armed).lock(12).at(2, () -> this.tellLane(this.position(), this.forward(), 24, 1.2, 12)).at(14, () -> {
            this.sound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 2, 0.7F);
            this.hide("weapon", true);
            Vec3 from = this.ahead(1, 2.2, 0);
            this.trident = this.shoot(Missile.Kind.TRIDENT, from, from.add(this.forward()), 1.15, 1.2F).scale(1.5F).returning(this.phase() > 1 ? 24 : 20).push(1);
        });
        this.add("nail").range(0, 16).weight(12).rest(120).when(this::armed).at(2, () -> this.tellCircle(this.position(), 3.4, 16)).at(18, () -> {
            this.fx(FxKind.IMPACT, this.position(), 3.4F, 22);
            this.sound(SoundEvents.TRIDENT_THUNDER.value(), 2, 0.6F);
            this.circle(this.position(), 3.4, 1.1F, 0.8, 0.5);
            this.ripple(this.position(), 17, 0.7, 0.8F);
            if (this.phase() > 1) this.later(14, () -> this.ripple(this.position(), 17, 0.7, 0.8F));
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                Vec3 at = this.floor(this.position().add(Math.cos(a) * 7, 1, Math.sin(a) * 7));
                this.later(6 + i, () -> this.zone(Zone.Kind.GEYSER, at, 1.9F, 46, 0.8F));
            }
        });
        // three seas cross the hall, one after another, each with its gap
        this.add("tsunami", "call").range(0, 34).weight(13).rest(230).at(20, () -> {
            this.roar();
            this.sound(SoundEvents.TRIDENT_RIPTIDE_3.value(), 3, 0.4F);
            for (int k = 0; k < 1 + this.phase(); k++) {
                Vec3 d = new Vec3(1, 0, 0).yRot((float) Math.PI / 2 * this.random.nextInt(4)), s = new Vec3(d.z, 0, -d.x);
                double gap = this.random.nextInt(4) * 6 - 9;
                this.later(k * 26, () -> {
                    for (int q = -2; q <= 2; q++) if (Math.abs(q * 6 - gap) > 3.1) {
                        Vec3 from = this.floor(this.centre().add(d.scale(-17)).add(s.scale(q * 6)).add(0, 1, 0));
                        Vec3 start = Math.abs(from.y - this.centre().y) > 3 ? new Vec3(from.x, this.centre().y, from.z) : from;
                        this.tellLane(start, d, 34, 2.8, 20 * this.tempo());
                        this.later(20, () -> this.wall(Theme.WATER, start, d, 2.9, 0.62, 54, 1));
                    }
                });
            }
        });
        this.add("orbs", "cast").range(5, 32).weight(11).rest(100).every(t -> {
            if (t < 10 || t > 32 || t % 5 != 0 || this.getTarget() == null) return;
            this.sound(SoundEvents.PLAYER_SPLASH, 1.4F, 1.2F);
            Vec3 from = this.ahead(1.2, 3.6, 1);
            this.shoot(Missile.Kind.ORB, from, from.add(this.forward().yRot((float) this.random.nextGaussian() * 0.7F)).add(0, 0.3, 0), 0.55, 0.7F).seek(this.getTarget(), 0.075).scale(1.3F).push(0.6);
        });
        this.add("maelstrom", "phase").phase(2).range(0, 34).weight(11).rest(320).at(34, () -> {
            this.sound(SoundEvents.CONDUIT_ACTIVATE, 3, 0.5F);
            for (int i = 0; i < this.phase(); i++) this.zone(Zone.Kind.WHIRLPOOL, i == 0 && this.getTarget() != null ? this.floor(this.getTarget().position()) : this.somewhere(4, 16), 4.6F, 200, 0.45F).follow(this.getTarget(), i == 0 ? 0.06 : 0.02);
            if (this.phase() > 2) this.zone(Theme.THUNDER, Zone.Kind.STORM, this.centre(), this.kind.arena * 0.7F, 260, 0.9F);
        });
    }

    private boolean armed() {
        return !this.isHidden("weapon");
    }

    @Override
    protected float defend(DamageSource source, float amount) {
        return this.armed() ? amount : amount * 1.4F;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!this.armed() && (this.trident == null || this.trident.isRemoved())) this.hide("weapon", false);
    }

    @Override
    public List<String> hideable() {
        return List.of("weapon");
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.ELDER_GUARDIAN_CURSE;
    }

    @Override
    public float pitch() {
        return 0.5F;
    }
}
