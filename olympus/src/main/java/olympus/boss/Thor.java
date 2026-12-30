package olympus.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Sounds;
import olympus.Theme;
import olympus.entity.Figure;
import olympus.entity.Missile;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The one who keeps the frost giants from the door, and the friend of whoever works the land. He fights because he likes it. His hammer always comes back, along the line on which it
 * went; whoever strikes it down in the air sees him fight with his fists until he has it again. And when nobody lets himself be hit, he laughs, and that is the moment.
 */
final class Thor extends Boss {
    private static final EntityDimensions CAR = EntityDimensions.scalable(3.4F, 5.6F);
    private static final double THROW = 25;
    @Nullable
    private Missile hammer;
    @Nullable
    private Figure fallen;
    private Vec3 way = Vec3.ZERO;
    private boolean laughing;
    /** when somebody was hit for the last time, and until when a hammer on the floor waits for him */
    private long struck, waits;

    Thor(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.THOR);
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.66F, 0.33F};
    }

    @Override
    protected EntityDimensions room(String shape) {
        return shape.equals("thor_chariot") ? CAR : null;
    }

    private boolean armed() {
        return !this.isHidden("weapon");
    }

    @Override
    protected void addAttacks() {
        this.swing(this.add("cleave"), 2, 18, 5, 28, 1.25F, 0.5, 0.3, 2).range(0, 4).weight(12).lock(12).when(this::armed).at(18, () -> {
            Vec3 at = this.floor(this.ahead(4, 1, 0));
            this.fx(FxKind.STRIKE, at, 2.6F, 16);
            this.sound(Sounds.HAMMER, 2, 0.8F);
            if (this.phase() > 1) this.ripple(at, 12, 0.7, 0.55F);
        });
        this.swing(this.add("sweep"), 2, 15, 5, 85, 1, 1, 0.3, 0).range(0, 4).weight(11).pause(8).when(this::armed);
        this.swing(this.add("backhand"), 2, 15, 5, 85, 1, 1, 0.3, 1).range(0, 4).weight(9).pause(8).when(this::armed);
        // there and back on one line
        this.add("hammer", "throw").range(4, 30).weight(15).rest(130).length(96).lock(4).when(this::armed).at(3, () -> {
            this.way = this.forward();
            this.tellLane(this.position(), this.way, THROW, 1.25, 11);
        }).at(14, this::cast).every(t -> {
            if (t < 16 || this.armed()) return;
            if (this.hammer != null && !this.hammer.isRemoved()) {
                // it says when it turns, and that is on the same line
                if (this.hammer.tickCount == 20) Payloads.fx(this.server(), FxKind.TELL_LANE, Theme.STORM, this.floor(this.hammer.position()), this.way.scale(-1), (float) this.hammer.position().subtract(this.position()).horizontalDistance(), 1.25F, 12, -1);
                return;
            }
            this.hammer = null;
            if (this.fallen == null) {
                this.hide("weapon", false);
                this.sound(Sounds.HAMMER, 1.6F, 1.3F);
            }
            this.stopAttack();
            if (this.armed()) this.play("catch");
        });
        this.add("fists").range(0, 3).weight(14).pause(6).lock(16).when(() -> !this.armed()).at(1, () -> this.tellCone(3.6, 40, 8)).at(9, () -> this.punch(0.7F)).at(10, () -> this.tellCone(3.8, 40, 7)).at(17, () -> this.punch(1));
        this.add("leap").range(7, 24).weight(12).rest(140).lock(8).at(3, () -> {
            this.way = this.floor(this.getTarget() == null ? this.ahead(8, 0, 0) : this.getTarget().position());
            this.tellCircle(this.way, 4, 27);
        }).at(11, () -> this.leap(this.way, 19, 6.5, () -> {
            this.fx(FxKind.STRIKE, this.position(), 4, 18);
            this.sound(Sounds.HAMMER, 3, 0.7F);
            this.circle(this.position(), 4, 1.25F, 0.8, 0.45);
            this.ripple(this.position(), 17, 0.75, 0.7F);
        }));
        // lightning in rows that march forward, with a gap in every row
        this.add("rows", "raise").range(3, 34).weight(14).rest(170).pause(24).when(this::armed).at(2, () -> this.fx(FxKind.CHARGE, this.position().add(0, 6.4, 0), 2, 14)).at(16, () -> {
            this.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 5, 0.8F);
            Vec3 d = this.forward(), side = new Vec3(d.z, 0, -d.x);
            for (int row = 0; row < 5 + this.phase(); row++) {
                int gap = this.random.nextInt(5) - 2, r = row;
                this.later(row * 6, () -> {
                    for (int i = -2; i <= 2; i++) if (i != gap) this.fall(Theme.STORM, FxKind.STRIKE, this.floor(this.position().add(d.scale(3.5 + r * 3.6)).add(side.scale(i * 4.4)).add(0, 1, 0)), 1.9, 20, 0.95F, _ -> {
                    });
                });
            }
        });
        // Tanngrisnir and Tanngnjostr: three times across the whole place
        this.add("chariot", "raise").phase(2).range(6, 40).weight(13).rest(420).length(176).lock(1).pause(24).when(this::armed).at(12, () -> {
            this.fx(FxKind.STRIKE, this.position(), 4, 18);
            this.sound(Sounds.GOATS, 3, 1);
            this.shape("thor_chariot");
            this.play("ride");
        }).every(this::ride).at(174, () -> {
            this.fx(FxKind.STRIKE, this.position(), 4, 18);
            this.shape(null);
        });
        // as he will walk after the serpent, on the last day
        this.add("nine").phase(3).range(2, 30).weight(13).rest(460).lock(1).pause(40).when(this::armed).every(t -> {
            int n = t / 12, k = t % 12;
            if (n > 8) return;
            if (k == 2 && this.getTarget() != null) this.face(this.getTarget().position(), 40);
            if (k == 2) this.tellCircle(this.floor(this.ahead(1.6, 0.5, 0)), n == 8 ? 6 : 3.2, 10);
            if (k > 4 && k < 12) this.slide(this.forward(), 0.24);
            if (k != 0 || t == 0) return;
            this.step(n);
        }).at(108, () -> this.step(9));
        // he likes it when somebody is good at this
        this.add("laugh").range(0, 40).weight(60).rest(500).pause(6).when(() -> this.level().getGameTime() - this.struck > 260).at(8, () -> {
            this.laughing = true;
            this.sound(Sounds.THOR_LAUGH, 4, 1);
            this.say("laugh");
        }).at(50, () -> this.laughing = false);
    }

    private void punch(float power) {
        this.sound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2, 0.6F);
        this.slide(this.forward(), 0.6);
        this.cone(3.8, 42, power, 0.9, 0.3);
    }

    private void step(int n) {
        Vec3 at = this.floor(this.ahead(1.2, 0.5, 0));
        double r = n == 9 ? 6 : 3.2;
        this.sound(n == 9 ? Sounds.HAMMER : SoundEvents.GENERIC_EXPLODE.value(), 1 + n * 0.25F, 1.2F - n * 0.06F);
        this.fx(n == 9 ? FxKind.STRIKE : FxKind.IMPACT, at, (float) r, 18);
        this.circle(at, r, n == 9 ? 1.4F : 0.8F, 0.5, 0.35);
        if (n % 3 == 0) this.ripple(at, n == 9 ? 22 : 11, 0.7, 0.5F);
    }

    // ---- Mjolnir

    private void cast() {
        this.sound(Sounds.HAMMER_THROW, 3, 1);
        this.hide("weapon", true);
        Vec3 from = this.ahead(1, 2, 0);
        this.hammer = this.shoot(Missile.Kind.HAMMER, from, from.add(this.way), 1.35, 1.2F).scale(1).returning(20).push(0.7).onHit(e -> this.struck = this.level().getGameTime()).strikable(at -> {
            Vec3 floor = this.floor(at);
            this.fallen = this.figure("mjolnir", floor.add(0, 0.5, 0), this.getYRot()).size(1.4F, 1);
            this.waits = this.level().getGameTime() + 170;
            this.fx(FxKind.STRIKE, floor, 2, 16);
            this.soundAt(floor, Sounds.HAMMER, 3, 1);
            this.say("fists");
        });
    }

    /** goes and gets it, or it comes by itself when he is kept from it for too long */
    @Override
    protected void whileMoving(LivingEntity target, double distance) {
        if (this.fallen == null) return;
        boolean here = this.fallen.position().subtract(this.position()).horizontalDistance() < 3;
        if (!here && this.level().getGameTime() < this.waits) {
            if (distance > 4 && this.tickCount % 5 == 0) this.getNavigation().moveTo(this.fallen.getX(), this.fallen.getY(), this.fallen.getZ(), 1.15);
            return;
        }
        if (!here) {
            Payloads.fx(this.server(), FxKind.BOLT, Theme.STORM, this.fallen.position(), this.ahead(1, 3, 0), 0.2F, 0, 10, -1);
            this.say("back");
        }
        this.fallen.discard();
        this.fallen = null;
        this.hide("weapon", false);
        this.play("catch");
        this.sound(Sounds.HAMMER, 1.6F, 1.3F);
    }

    // ---- the chariot

    private void ride(int t) {
        if (t < 14 || t > 173) return;
        int k = (t - 14) % 53;
        LivingEntity target = this.getTarget();
        if (k < 14) {
            if (target != null) this.face(target.position(), 24);
            return;
        }
        if (k == 14) {
            this.way = this.forward();
            this.tellLane(this.position(), this.way, 32, 2.3, 13);
            this.sound(Sounds.GOATS, 2, 1.1F);
            return;
        }
        if (k < 28) return;
        // not out of his hall
        Vec3 out = this.position().add(this.way.scale(2)).subtract(this.centre()).multiply(1, 0, 1);
        if (out.length() > this.kind.arena && out.dot(this.way) > 0) return;
        this.slide(this.way, 1.2);
        this.touch(0.4, 1.25F, 1.2, 0.45);
        if (k % 4 == 0) {
            Vec3 at = this.floor(this.position());
            this.later(10, () -> this.fall(Theme.STORM, FxKind.STRIKE, at, 1.8, 14, 0.7F, _ -> {
            }));
        }
        if (k % 6 == 0) this.sound(SoundEvents.RAVAGER_STEP, 2, 0.7F);
    }

    // ---- what he is like

    @Override
    public boolean hit(LivingEntity target, Theme theme, float power, Vec3 from, double push, double up) {
        boolean hurt = super.hit(target, theme, power, from, push, up);
        if (hurt) this.struck = this.level().getGameTime();
        return hurt;
    }

    /** With the belt a hole tighter he bears more than before. */
    @Override
    protected float endure(float loss) {
        return this.phase() > 1 ? loss * 0.82F : loss;
    }

    @Override
    protected float defend(DamageSource source, float amount) {
        return this.laughing ? amount * 1.4F : amount;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.state() != State.FIGHTING && this.state() != State.CHANGING && this.state() != State.STUNNED) this.struck = level.getGameTime();
        // wherever it was when something came between them, it comes back to him
        if (!this.armed() && this.fallen == null && !this.busy() && (this.hammer == null || this.hammer.isRemoved())) this.hide("weapon", false);
        if (this.fallen != null && this.fallen.isRemoved()) this.fallen = null;
    }

    @Override
    protected void stopAttack() {
        this.laughing = false;
        this.shape(null);
        super.stopAttack();
    }

    /** One hole tighter, and there is twice as much of him. */
    @Override
    protected void onPhase(int phase) {
        super.onPhase(phase);
        this.getAttribute(Attributes.SCALE).setBaseValue(1 + 0.06 * (phase - 1));
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(this.kind.damage * (1 + 0.05 * (phase - 1)));
        this.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 6, 0.7F);
        this.say("phase" + phase);
    }

    @Override
    protected void onReset() {
        this.getAttribute(Attributes.SCALE).setBaseValue(1);
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(this.kind.damage);
        this.fallen = null;
        this.hide("weapon", false);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level().isClientSide() || !this.isDeadOrDying()) return;
        this.hide("weapon", false);
        this.sound(Sounds.THOR_LAUGH, 4, 1);
        this.say("end");
    }

    @Override
    public List<String> hideable() {
        return List.of("weapon");
    }

    @Override
    protected float stride() {
        return 5.4F;
    }

    @Override
    public SoundEvent voice() {
        return Sounds.THOR_SHOUT;
    }

    @Override
    public float pitch() {
        return 1;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_DAMAGE;
    }
}
