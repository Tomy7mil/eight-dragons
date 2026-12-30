package olympus.boss;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Sign;
import olympus.Sounds;
import olympus.Theme;
import olympus.entity.Figure;
import olympus.entity.Missile;
import olympus.mob.Guardian;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The High One, twin of Zeus among the gods of the North. He says what he will do before he does it, but he says it in signs. His spear does not miss; one breaks its aim, or puts a stone
 * in its way. Thought flies to where you will be, and Memory to where you were. And on the side of the eye that he gave for wisdom he does not see a blow come.
 */
final class Odin extends Boss {
    private static final EntityDimensions MOUNTED = EntityDimensions.scalable(2.8F, 7.4F);
    private static final int MEMORY = 24;
    private static final String RIDER = "odin_rider";
    private final Map<Integer, Deque<Vec3>> past = new HashMap<>();
    @Nullable
    private Missile spear;
    @Nullable
    private Figure aim, seat;
    @Nullable
    private LivingEntity meant;
    private Vec3 way = Vec3.ZERO;
    private float pain;
    private boolean aiming, gone;
    private long wolves, ravens;
    private final List<Sign> saga = new ArrayList<>();

    Odin(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.ODIN);
    }

    @Override
    protected float[] thresholds() {
        return new float[]{0.66F, 0.33F};
    }

    @Override
    protected EntityDimensions room(String shape) {
        return shape.equals(RIDER) ? MOUNTED : null;
    }

    private boolean armed() {
        return !this.isHidden("weapon");
    }

    @Override
    protected void addAttacks() {
        // on his own feet, in the first and in the last part
        for (int phase : new int[]{1, 3}) {
            this.swing(this.add("sweep" + phase, "sweep"), 2, 15, 6, 85, 1, 0.9, 0.25, 0).phases(phase, phase).range(0, 5).weight(11).pause(8).when(this::armed);
            this.swing(this.add("backhand" + phase, "backhand"), 2, 15, 6, 85, 1, 0.9, 0.25, 1).phases(phase, phase).range(0, 5).weight(8).pause(8).when(this::armed);
            this.thrust(this.add("thrust" + phase, "thrust")).phases(phase, phase);
            this.gungnir(this.add("gungnir" + phase, "gungnir")).phases(phase, phase);
            this.add("wave" + phase, "plant").phases(phase, phase).range(0, 16).weight(10).rest(120).when(this::armed).at(1, () -> this.tellCircle(this.position(), 3.6, 13)).at(14, () -> {
                this.sound(Sounds.SPEAR_RING, 3, 0.8F);
                this.fx(FxKind.IMPACT, this.position(), 3.6F, 18);
                this.circle(this.position(), 3.6, 1, 1, 0.45);
                for (int i = 0; i < 1 + this.phase() / 2; i++) this.later(i * 13, () -> this.ripple(this.position(), 19, 0.8, 0.7F));
            });
            // there is only a cloak, and then somebody stands where you do not look
            this.add("cloak" + phase, "cloak").phases(phase, phase).range(5, 34).weight(10).rest(170).length(44).lock(3).at(12, () -> {
                this.gone = true;
                this.fx(FxKind.IMPACT, this.position().add(0, 2, 0), 2.4F, 18);
                this.sound(Sounds.CLOTH, 2, 0.5F);
                LivingEntity target = this.getTarget();
                this.way = target == null ? this.position() : this.floor(this.inside(target.position().subtract(target.getLookAngle().multiply(1, 0, 1).normalize().scale(2)).add(0, 0.5, 0)));
                this.tellCircle(this.way, 3.4, 18);
            }).at(26, () -> {
                this.teleportTo(this.way.x, this.way.y, this.way.z);
                if (this.getTarget() != null) this.face(this.getTarget().position(), 360);
                this.play("sweep");
            }).at(31, () -> {
                this.gone = false;
                this.slash(3.4, 0);
                this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.6F);
                this.circle(this.position(), 3.4, 1.15F, 0.8, 0.35);
            });
        }
        this.birds(this.add("ravens", "write")).phases(1, 1);
        this.birds(this.add("ravens2", RIDER, "write")).phases(2, 2);
        this.birds(this.add("ravens3", "write")).phase(3);
        this.reading(this.add("runes", "write")).phases(1, 1);
        this.reading(this.add("runes2", RIDER, "write")).phases(2, 2);
        this.reading(this.add("runes3", "write")).phase(3);
        // three signs one after the other: who remembers them knows where to stand
        this.add("saga", "write").phase(3).range(0, 36).weight(12).rest(480).length(190).pause(20).at(2, () -> {
            this.saga.clear();
            this.say("saga");
        }).every(t -> {
            if (t == 14 || t == 32 || t == 50) {
                Sign next = this.any();
                this.saga.add(next);
                this.show(next, 3, 16);
                this.play("write");
            }
            for (int i = 0; i < 3; i++) if (t == 74 + i * 38 && this.saga.size() > i) this.act(this.saga.get(i), 24);
        });
        // on Sleipnir
        this.swing(this.add("sweep2", RIDER, "sweep"), 2, 15, 6.4, 85, 1, 0.9, 0.25, 0).phases(2, 2).range(0, 5).weight(10).pause(8).when(this::armed);
        this.thrust(this.add("thrust2", RIDER, "thrust")).phases(2, 2);
        this.gungnir(this.add("gungnir2", RIDER, "gungnir")).phases(2, 2);
        this.add("ride", RIDER, "gallop").phases(2, 2).range(5, 40).weight(17).rest(120).length(104).lock(1).pause(14).every(t -> {
            int k = t % 52;
            if (k < 12 && this.getTarget() != null) this.face(this.getTarget().position(), 22);
            if (k == 12) {
                this.way = this.forward();
                this.tellLane(this.position(), this.way, 28, 2.1, 12);
                this.sound(SoundEvents.HORSE_ANGRY, 3, 0.7F);
            }
            if (k < 25) return;
            Vec3 out = this.position().add(this.way.scale(2)).subtract(this.centre()).multiply(1, 0, 1);
            if (out.length() > this.kind.arena && out.dot(this.way) > 0) return;
            this.slide(this.way, 1.15);
            this.touch(0.3, 1.2F, 1.1, 0.4);
            if (k % 3 == 0) this.sound(SoundEvents.HORSE_GALLOP, 2, 0.7F);
        });
        // eight hooves, two and two, one pair after the other
        this.add("hooves", RIDER, "rear").phases(2, 2).range(0, 13).weight(13).rest(130).lock(10).at(2, () -> this.sound(SoundEvents.HORSE_ANGRY, 3, 0.9F)).at(10, () -> {
            for (int i = 0; i < 4; i++) for (int side = -1; side <= 1; side += 2) {
                Vec3 at = this.floor(this.ahead(2.4 + i * 3.4, 1, side * 1.8));
                int late = i * 5;
                this.later(late, () -> this.tellCircle(at, 2, 15));
                this.later(late + Math.round(15 / this.tempo()), () -> {
                    this.fx(FxKind.IMPACT, at, 2, 16);
                    this.soundAt(at, SoundEvents.GENERIC_EXPLODE.value(), 1, 1.2F);
                    this.circle(at, 2, 0.95F, 0.4, 0.4);
                });
            }
        });
        this.add("over", RIDER, "leap").phases(2, 2).range(8, 34).weight(12).rest(150).lock(9).at(4, () -> {
            this.way = this.floor(this.inside(this.getTarget() == null ? this.ahead(8, 0, 0) : this.getTarget().position()));
            this.tellCircle(this.way, 4.4, 30);
        }).at(12, () -> this.leap(this.way, 22, 8, () -> {
            this.fx(FxKind.ERUPT, this.position(), 4, 24);
            this.circle(this.position(), 4.4, 1.25F, 0.8, 0.45);
            this.ripple(this.position(), 17, 0.75, 0.7F);
        }));
    }

    private Attack thrust(Attack attack) {
        return attack.range(0, 7).weight(12).lock(9).pause(8).when(this::armed).at(1, () -> this.tellLane(this.position(), this.forward(), 9.5, 1, 11)).at(12, () -> {
            this.sound(SoundEvents.TRIDENT_THROW.value(), 2, 0.7F);
            this.fx(FxKind.SLASH, this.position().add(0, 2.8, 0), this.forward(), 7, 3, 8);
            this.lane(this.position(), this.forward(), 9.5, 1.1, 1.1F, 0.7, 0.2);
        });
    }

    private Vec3 inside(Vec3 at) {
        Vec3 out = at.subtract(this.centre()).multiply(1, 0, 1);
        double most = this.kind.arena * 0.85;
        return out.length() < most ? at : this.centre().add(out.normalize().scale(most)).add(0, 1, 0);
    }

    // ---- Gungnir

    /** The one who is meant sees it, and has a second and a half to break the sign beside him or to get behind a stone. */
    private Attack gungnir(Attack attack) {
        return attack.range(5, 40).weight(13).rest(230).lock(25).pause(20).when(this::armed).at(1, () -> {
            this.meant = this.getTarget();
            if (this.meant == null) return;
            this.aiming = true;
            this.pain = 0;
            this.sound(Sounds.SPEAR_RING, 4, 1.2F);
            Payloads.fx(this.server(), FxKind.AIM, this.kind.theme, this.ahead(0, 4.6, 0), Vec3.ZERO, 1, 0, Math.round(27 / this.tempo()), this.meant.getId());
            this.aim = this.figure("rune", this.beside(), 0).size(1, 1).bright().shadowless().life(60).each(f -> f.setPos(this.beside())).strikable(_ -> this.spoil());
            Vec3 d = this.position().subtract(this.meant.position()).multiply(1, 0, 1).normalize();
            for (int side = -1; side <= 1; side += 2) {
                Vec3 at = this.floor(this.inside(this.meant.position().add(d.yRot(side * 0.9F).scale(4.2)).add(0, 1, 0)));
                Figure stone = this.figure("runestone", at, this.getYRot()).size(1.7F, 3.2F).life(240).wall();
                stone.look(d);
                stone.play("rise");
                this.soundAt(at, SoundEvents.WARDEN_EMERGE, 1, 1.5F);
            }
        }).at(26, () -> {
            this.aiming = false;
            if (this.aim != null) this.aim.discard();
            this.aim = null;
            if (this.meant == null || !this.meant.isAlive()) return;
            this.sound(Sounds.SPEAR_THROW, 4, 1);
            this.hide("weapon", true);
            Vec3 from = this.ahead(1.6, this.getBbHeight() * 0.7, -0.8);
            this.spear = this.shoot(Missile.Kind.GUNGNIR, from, this.meant.getBoundingBox().getCenter(), 1.7, 1.55F).seek(this.meant, 1).push(0.5).stick(26);
        });
    }

    private Vec3 beside() {
        return this.ahead(0.9, 2.2 + 0.1 * Math.sin(this.tickCount * 0.15), 1.9);
    }

    /** the sign is broken, and a spear without one is only a spear */
    private void spoil() {
        if (!this.aiming) return;
        this.aiming = false;
        Vec3 at = this.aim == null ? this.beside() : this.aim.position();
        if (this.aim != null) this.aim.discard();
        this.aim = null;
        this.fx(FxKind.IMPACT, at.add(0, 0.6, 0), 2, 16);
        this.soundAt(at, Sounds.GLASS, 3, 0.8F);
        this.say("spoilt");
        this.later(1, () -> this.stun(80));
    }

    // ---- Huginn and Muninn

    private Attack birds(Attack attack) {
        return attack.range(3, 36).weight(12).rest(190).pause(26).at(14, () -> {
            this.sound(Sounds.RAVEN, 4, 1);
            this.ravens = this.level().getGameTime() + 100;
            this.hide("huginn", true);
            this.hide("muninn", true);
            for (int i = 0; i < 2 + this.phase(); i++) this.later(i * 17, this::peck);
        });
    }

    /** one goes to where you will be if you go on like this, the other to where you were a moment ago */
    private void peck() {
        LivingEntity target = this.getTarget();
        if (target == null || this.state() != State.FIGHTING) return;
        Deque<Vec3> steps = this.past.get(target.getId());
        Vec3 now = target.position(), then = steps == null || steps.isEmpty() ? now : steps.peekLast(), step = steps == null || steps.size() < 6 ? Vec3.ZERO : now.subtract(steps.stream().skip(5).findFirst().orElse(now)).scale(1 / 5.0);
        this.dive(this.floor(this.inside(now.add(step.multiply(20, 0, 20)).add(0, 0.5, 0))), 0);
        this.dive(this.floor(this.inside(then.add(0, 0.5, 0))), 1);
    }

    private void dive(Vec3 at, int bird) {
        int ticks = 20;
        double a = this.random.nextDouble() * Math.PI * 2;
        Vec3 from = at.add(Math.cos(a) * 7, 8.5, Math.sin(a) * 7);
        Figure raven = this.figure("raven", from, 0).life(ticks + 14).scale(1.3F);
        raven.play("dive");
        raven.each(f -> {
            double t = f.tickCount / (double) ticks;
            f.go(t <= 1 ? from.lerp(at.add(0, 0.4, 0), t * t) : at.add(0, 0.4, 0).lerp(this.position().add(0, this.getBbHeight() + 1, 0), Math.min(1, (t - 1) * 1.4)));
            if (f.tickCount == ticks + 1) f.play("idle");
        });
        Payloads.fx(this.server(), FxKind.SIGN, this.kind.theme, at, new Vec3(0, 1, 0), 1.5F, (bird == 0 ? Sign.EYE : Sign.FEATHER).ordinal(), ticks, -1);
        Payloads.fx(this.server(), FxKind.TELL_CIRCLE, this.kind.theme, at, 2.3F, ticks);
        this.later(ticks, () -> {
            this.fx(FxKind.IMPACT, at, 2.3F, 16);
            this.soundAt(at, Sounds.RAVEN, 1.4F, bird == 0 ? 1.2F : 0.9F);
            this.circle(at, 2.3, 0.85F, 0.4, 0.3);
        });
    }

    // ---- the signs

    private Sign any() {
        return Sign.values()[this.random.nextInt(4)];
    }

    /** over his head, for everybody to read */
    private void show(Sign sign, float size, int ticks) {
        Payloads.fx(this.server(), FxKind.SIGN, this.kind.theme, this.position().add(0, this.getBbHeight() + 1.6, 0), Vec3.ZERO, size, sign.ordinal(), ticks, -1);
        this.sound(Sounds.RUNE, 3, 0.8F + sign.ordinal() * 0.12F);
    }

    private Attack reading(Attack attack) {
        return attack.range(0, 36).weight(15).rest(130).pause(34).at(12, () -> {
            Sign sign = this.any();
            this.show(sign, 2.6F, 34);
            this.later(10, () -> this.act(sign, 26));
        });
    }

    /** What a sign means: leap over the wave, go into the house, away from the fire, between the branches of the tree. */
    private void act(Sign sign, int ticks) {
        if (this.state() != State.FIGHTING) return;
        Vec3 here = this.floor(this.position().add(0, 0.5, 0));
        switch (sign) {
            case WAVE -> {
                Payloads.fx(this.server(), FxKind.TELL_CIRCLE, this.kind.theme, here, 2.5F, ticks);
                for (int i = 0; i < 3; i++) this.later(ticks + i * 14, () -> this.ripple(here, 22, 0.8, 0.75F));
            }
            case HOUSE -> {
                LivingEntity target = this.getTarget();
                Vec3 house = target == null ? here : this.floor(this.inside(target.position().add(this.random.nextGaussian() * 3.4, 1, this.random.nextGaussian() * 3.4)));
                double all = 13;
                Payloads.fx(this.server(), FxKind.SIGN, this.kind.theme, house, new Vec3(0, 1, 0), 2.4F, Sign.HOUSE.ordinal(), ticks + 6, -1);
                Payloads.fx(this.server(), FxKind.TELL_RING, this.kind.theme, house, Vec3.ZERO, (float) all, 3.6F, ticks, -1);
                this.later(ticks, () -> {
                    this.sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 3, 0.6F);
                    this.fx(FxKind.SHOCKWAVE, house, (float) all, 16);
                    for (LivingEntity e : this.foes(house, all)) if (e.position().subtract(house).horizontalDistance() > 3.6 + e.getBbWidth() / 2 && Math.abs(e.getY() - house.y) < 6) this.hit(e, this.kind.theme, 1, house, 0.3, 0.3);
                });
            }
            case FIRE -> {
                Payloads.fx(this.server(), FxKind.TELL_CIRCLE, this.kind.theme, here, 7, ticks + 4);
                this.later(ticks + 4, () -> {
                    this.fx(FxKind.ERUPT, here, 5, 26);
                    this.sound(SoundEvents.FIRECHARGE_USE, 3, 0.5F);
                    this.circle(here, 7, 1.15F, 0.8, 0.5);
                });
            }
            default -> {
                double turn = this.random.nextDouble() * Math.PI;
                for (int set = 0; set < 2; set++) {
                    int s = set;
                    this.later(set * (ticks - 6), () -> {
                        for (int i = 0; i < 5; i++) {
                            double a = turn + (i + s * 0.5) * Math.PI * 2 / 5;
                            Vec3 d = new Vec3(Math.cos(a), 0, Math.sin(a));
                            Payloads.fx(this.server(), FxKind.TELL_LANE, this.kind.theme, here, d, 24, 1.3F, ticks, -1);
                            this.later(ticks, () -> {
                                Payloads.fx(this.server(), FxKind.BEAM, this.kind.theme, here.add(0, 0.5, 0), here.add(d.scale(24)).add(0, 0.5, 0), 0.7F, 0, 9, -1);
                                this.lane(here, d, 24, 1.3, 0.95F, 0.3, 0.25);
                            });
                        }
                    });
                }
            }
        }
    }

    // ---- every tick

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        long now = level.getGameTime();
        // he waits on the high seat, wherever that is, and it goes down into the ground when he rises
        if (this.state() == State.DORMANT) {
            if (this.seat == null || this.seat.isRemoved()) this.seat = Figure.place(this, "high_seat", this.position(), this.yBodyRot).size(2.6F, 1.4F);
        } else if (this.seat != null && this.tickCount % 5 == 0) {
            if (this.playing() == null || !"wake".equals(this.playing())) {
                this.seat.leave("fall");
                this.seat = null;
            }
        }
        if (!this.armed() && !this.aiming && (this.spear == null || this.spear.isRemoved())) {
            this.hide("weapon", false);
            this.spear = null;
        }
        if (this.isHidden("huginn") && now > this.ravens) {
            this.hide("huginn", false);
            this.hide("muninn", false);
        }
        if (this.state() != State.FIGHTING) return;
        for (LivingEntity e : this.foes(this.centre(), this.kind.arena + 6)) {
            Deque<Vec3> steps = this.past.computeIfAbsent(e.getId(), _ -> new ArrayDeque<>());
            steps.addFirst(e.position());
            while (steps.size() > MEMORY) steps.removeLast();
        }
        if (this.phase() < 3) return;
        // Geri and Freki eat what he leaves, for he lives on wine alone. When both are beaten they need a while
        boolean alone = this.minions().isEmpty();
        if (!alone) this.wolves = now + 900;
        else if (now > this.wolves && !this.busy()) {
            this.wolves = now + 900;
            this.sound(Sounds.GARM_HOWL, 3, 1.5F);
            this.summon(Guardian.Kind.ODIN_WOLF, 2, 2);
            int i = 0;
            for (Guardian wolf : this.minions()) wolf.setCustomName(Component.translatable("entity.olympus_wrath.odin_wolf." + (i++ == 0 ? "geri" : "freki")));
        }
    }

    @Override
    protected float defend(DamageSource source, float amount) {
        if (this.gone) return 0;
        if (this.aiming && (this.pain += amount) > 70) this.spoil();
        Vec3 at = source.getSourcePosition();
        if (at != null && source.getEntity() != null) {
            Vec3 to = at.subtract(this.position()).multiply(1, 0, 1).normalize(), f = this.forward();
            // his left, where there is no eye any more
            if (to.dot(new Vec3(f.z, 0, -f.x)) > 0.5) {
                amount *= 1.25F;
                this.fx(FxKind.IMPACT, this.ahead(0, this.getBbHeight() * 0.6, this.getBbWidth() * 0.5), 0.6F, 8);
            }
        }
        return amount;
    }

    @Override
    public boolean isInvulnerable() {
        return this.gone || super.isInvulnerable();
    }

    @Override
    protected void stopAttack() {
        this.gone = this.aiming = false;
        if (this.aim != null) this.aim.discard();
        this.aim = null;
        super.stopAttack();
    }

    @Override
    protected void beforePhase(int phase) {
        this.fx(FxKind.IMPACT, this.position().add(0, 2, 0), 4, 20);
        this.shape(phase == 2 ? RIDER : null);
    }

    @Override
    protected void onPhase(int phase) {
        super.onPhase(phase);
        this.say("phase" + phase);
        if (phase == 2) this.sound(SoundEvents.HORSE_ANGRY, 4, 0.6F);
    }

    @Override
    protected void onReset() {
        this.past.clear();
        this.wolves = 0;
        for (String part : this.hideable()) this.hide(part, false);
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        super.readAdditionalSaveData(input);
        if (this.phase() == 2) this.shape(RIDER);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level().isClientSide() || !this.isDeadOrDying()) return;
        for (String part : this.hideable()) this.hide(part, false);
        this.say("end");
    }

    @Override
    public List<String> hideable() {
        return List.of("weapon", "huginn", "muninn");
    }

    @Override
    protected float stride() {
        return this.shape().equals(RIDER) ? 3.4F : 5.2F;
    }

    @Override
    public SoundEvent voice() {
        return Sounds.HORN;
    }

    @Override
    public float pitch() {
        return 1;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_STAND_HIT;
    }
}
