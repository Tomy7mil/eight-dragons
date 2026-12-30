package dragonvoid.mob;

import dragonlegends.fight.Feat;
import dragonlegends.fight.Legend;
import dragonlegends.fight.Pose;
import dragonvoid.Config;
import dragonvoid.Content;
import dragonvoid.DragonVoid;
import dragonvoid.Hall;
import dragonvoid.Net;
import dragonvoid.Place;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * How it fights. Who stands before it gets its hands, one after the other, and its teeth; who stands behind it is swept away when it turns around. Who runs is followed, and who shoots from afar is
 * worse off: it throws itself across the whole floor, an arm becomes as long as it must be and pulls them in, pieces of eaten worlds come down where they will be, and it looks at them, from which only
 * the three broken doors give shelter. Then it lets out whom it has eaten, and goes under to hunt from below. From half of its strength on it calls the dark: one lamp is left, and who does not stand
 * by it is swallowed; if it catches nobody, its head sinks to the floor. All that time its skin has been tearing, and in the fourth phase it tears it off: what stands up out of it is a shadow with
 * six arms, that comes up behind people, is several at once and has an eye in its chest. In the end the edge of the world breaks away, and it draws in what is left. From the second phase on hands
 * crawl out of the cracks. What strikes are its limbs themselves, where one sees them; a hand that passes low can be jumped over, and everything can be seen or heard coming.
 */
final class VoidFight extends Legend {
    /** how wide the light of a lamp is */
    static final double SPARED = 5.5;
    /** shares of its health where the next phase begins */
    static final float[] STEPS = {0.82F, 0.62F, 0.42F, 0.18F};
    private static final int CRAWLERS = 8;
    private final TheVoid it;
    private int tired, lamp = -1, caught, crumbles = -1;
    private Vec3 under = Vec3.ZERO;
    private float earnest;
    /** what follows at once on what it does now */
    private @Nullable String then;
    /** 1 if its right hand strikes first */
    private int first = 1;
    private Vec3 way = Vec3.ZERO;
    private double far;
    /** whom the blow of now has met already */
    private final Set<Integer> met = new HashSet<>();
    /** where its hands pointed a tick ago, right and left */
    private final double[] pointed = new double[2];
    private double turns;
    private int again;

    VoidFight(TheVoid it) {
        super(it, Theme.BLOOD, 48);
        this.it = it;
        this.fill();
    }

    @Override
    protected double endurance() {
        return 12 * Config.ENDURANCE.get();
    }

    @Override
    protected float[] thresholds() {
        return STEPS;
    }

    @Override
    protected float tempo() {
        // it does its best against who has come far, as the gods do
        return 1 + 0.055F * (this.phase - 1) + 0.12F * this.earnest;
    }

    @Override
    protected boolean ready() {
        return this.it.state() == TheVoid.State.AWAKE;
    }

    @Override
    protected @Nullable LivingEntity prey() {
        return this.it.getTarget();
    }

    /** Whether nothing can hurt it now. */
    boolean closed() {
        return this.immune;
    }

    boolean occupied() {
        return this.now != null || this.stun > 0 || this.immune;
    }

    @Override
    protected void end() {
        super.end();
        this.immune = false;
        this.then = null;
        if (this.lamp >= 0) Place.light(this.level(), this.lamp, false);
        this.lamp = -1;
    }

    @Override
    protected void show(Pose pose, int length) {
        this.it.tempo(this.tempo());
        if (pose == Pose.STUNNED) this.it.play("stun");
        else if (pose == Pose.NONE) {
            if (this.now == null) this.it.play(null);
        } else if (this.now != null) {
            this.first = this.random.nextBoolean() ? 1 : -1;
            this.it.play(switch (this.now.name) {
                case "combo" -> this.first > 0 ? "combo" : "combo2";
                case "whirl", "turn" -> this.phase > 2 ? "whirl2" : "whirl";
                default -> this.now.name;
            });
        }
    }

    /** What is left of a blow. */
    @net.neoforged.fml.common.EventBusSubscriber(modid = DragonVoid.ID)
    static final class Skin {
        @net.neoforged.bus.api.SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
        static void onHurt(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
            if (event.getEntity() instanceof TheVoid it && it.fight != null && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setNewDamage(it.fight.hurt(event.getNewDamage()));
        }
    }

    /** What only the shadow can do. */
    private Feat dark(String name) {
        return this.add(name, Pose.CAST, Math.round(olympus.rig.Rig.get(TheVoid.SHADOW).move(name).length)).phase(4).lock(0);
    }

    /** Whom a hand that has crawled out of the floor goes for. */
    @Nullable LivingEntity closest(Vec3 at) {
        return this.foes(at, 60).stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(at) * (e instanceof ServerPlayer ? 1 : 2.5))).orElse(null);
    }

    void bitten(LivingEntity e, Vec3 from) {
        this.hit(e, 0.35F, from, 0.35, 0.2);
    }

    private Feat feat(String name) {
        return this.add(name, Pose.CAST, Math.round(this.it.rig.move(name).length));
    }

    void cry() {
        this.sound(Content.SCREAM.get(), 12, 1);
        Payloads.fx(this.level(), FxKind.ROAR, this.theme, this.face(), this.forward(), 18, 0, 30, this.it.getId());
        for (LivingEntity e : this.foes(this.it.position(), 13)) this.blow(e, e.position().subtract(this.it.position()), 1.3, 0.35);
    }

    private Vec3 face() {
        return this.it.position().add(new Vec3(this.it.bare() ? this.it.where(this.it.rig.bone("head"), 0, -8, -6) : this.it.where(this.it.rig.bone("head"), 0, -1, -12)));
    }

    private Vec3 ahead(double d) {
        return this.floor(this.it.position().add(this.forward().scale(d)).add(0, 0.5, 0));
    }

    private void words(int ticks, String... keys) {
        for (ServerPlayer p : this.level().players()) PacketDistributor.sendToPlayer(p, Net.Words.of(ticks, keys));
    }

    // ---- its limbs

    /** Companions have nobody who tells them when to jump. */
    @Override
    protected boolean hit(LivingEntity target, float power, Vec3 from, double push, double up) {
        return super.hit(target, target instanceof ServerPlayer ? power : power * 0.48F, from, push, up);
    }

    /** The same, once for every blow. */
    private boolean once(LivingEntity target, float power, Vec3 from, double push, double up) {
        return this.met.add(target.getId()) && this.hit(target, power, from, push, up);
    }

    private double toward(Vec3 to) {
        return Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG;
    }

    private Vec3 hand(int which) {
        return new Vec3(this.it.where(this.it.rig.bone(which == 0 ? "r_hand" : "l_hand"), 0, 7, 0));
    }

    /** A hand goes over the floor: whoever it passes is struck, unless they are in the air at that moment. @param which 0 right, 1 left */
    private void rake(int which, boolean begins, float power) {
        Vec3 hand = this.hand(which);
        double now = this.toward(hand), before = begins ? now : this.pointed[which], way = Mth.wrapDegrees(now - before), reach = Math.max(9, hand.horizontalDistance() + 3);
        this.pointed[which] = now;
        for (LivingEntity e : this.foes(this.it.position(), reach)) {
            Vec3 to = e.position().subtract(this.it.position());
            double off = Mth.wrapDegrees(this.toward(to) - before), wide = 9 + 40 / Math.max(2, to.horizontalDistance());
            if (way >= 0 ? off < -wide || off > way + wide : off > wide || off < way - wide) continue;
            if (to.y > 7 || !e.onGround() && e.getY() - this.floor(e.position()).y > 0.5) continue;
            this.once(e, power, this.it.position(), 1.15, 0.32);
        }
    }

    private void slash(int which, double reach) {
        this.sound(Content.STRIKE.get(), 6, 1.15F);
        Payloads.fx(this.level(), FxKind.SLASH, this.theme, this.it.position().add(0, 1.6, 0), this.forward(), (float) reach, which, 9, this.it.getId());
    }

    /** Turns to its prey, as fast as it is told. */
    private void look(float most) {
        LivingEntity prey = this.prey();
        if (prey != null) this.face(prey.position(), most * this.tempo());
    }

    /** Pushes itself forward while somebody is further away than its arms like. */
    private void step(double much, double keep) {
        LivingEntity prey = this.prey();
        if (prey != null && prey.position().subtract(this.it.position()).horizontalDistance() > keep) this.it.advance(much);
    }

    /** Where somebody will be, if they go on like that. */
    private Vec3 soonAt(LivingEntity e, double ticks) {
        return this.floor(e.position().add(e instanceof ServerPlayer p ? p.getKnownMovement().multiply(ticks, 0, ticks) : e.getDeltaMovement().multiply(ticks * 0.5, 0, ticks * 0.5)).add(0, 0.5, 0));
    }

    /** What falls on the floor with all its weight. */
    private void crash(Vec3 at, double radius, float power, float deep) {
        this.sound(at, Content.STRIKE.get(), 9, deep);
        this.fx(FxKind.IMPACT, at, (float) radius, 22);
        this.fx(FxKind.RUBBLE, at, (float) radius * 0.9F, 24);
        this.circle(at, radius, power, 0.9, 0.55);
    }

    private void snap() {
        this.met.clear();
        this.sound(Content.STRIKE.get(), 7, 1.7F);
        Vec3 at = this.ahead(7.5);
        this.fx(FxKind.IMPACT, at, 3, 14);
        this.lane(this.it.position(), this.forward(), 11.5, 2.4, 1.05F, 0.9, 0.3);
    }

    /** Both hands go all the way around, low over the floor; from the third phase on they come back. */
    private void whirl(int t) {
        if (t == 1) this.tellCircle(this.it.position(), 13, 17);
        if (t == 17 || t == 42 && this.phase > 2) {
            this.met.clear();
            this.slash(t == 17 ? 0 : 1, 13);
            this.fx(FxKind.SHOCKWAVE, this.it.position(), 13, 15);
        }
        if (t >= 17 && t <= 33 || this.phase > 2 && t >= 42 && t <= 57) for (int i = 0; i < 2; i++) this.rake(i, t == 17 || t == 42, 1.05F);
        if (t == 30 && this.phase > 2) this.tellCircle(this.it.position(), 13, 12);
        if (t > 57 || t > 33 && this.phase < 3) this.look(6);
    }

    /** Pulls somebody nearer. @param left ticks until they shall be there */
    private void drag(LivingEntity e, int left) {
        if (!this.canHit(e) || this.stun > 0) return;
        Vec3 to = this.it.position().add(this.way.scale(7)).subtract(e.position()).multiply(1, 0, 1);
        if (to.length() < 1.5) return;
        Vec3 pull = to.scale(Math.min(1.0 / left, 2.2 / to.length()));
        e.setDeltaMovement(pull.x, Math.max(0.06, e.getDeltaMovement().y), pull.z);
        e.fallDistance = 0;
        e.syncVelocity = true;
    }

    /** Throws a piece of a world, which comes down at a place after some ticks. */
    private void hurl(Vec3 from, Vec3 at, int flight) {
        double g = this.it.bare() ? 0.02 : 0.045;
        Vec3 way = at.subtract(from).scale(1.0 / flight).add(0, g * (flight - 1) / 2, 0);
        boolean bare = this.it.bare();
        Missile.shoot(this.it, bare ? Missile.Kind.SPEAR : Missile.Kind.ROCK, this.theme, from, way, 0).skin(DragonVoid.ID + (bare ? ":needle" : ":shard" + this.random.nextInt(3))).scale(1.7F).onLand(there -> {
            this.fx(FxKind.RUBBLE, at, 3, 20);
            this.circle(at, 3, 0.9F, 0.6, 0.35);
        });
        this.tellCircle(at, 3, flight * this.tempo());
    }

    private int crawlers() {
        return this.level().getEntitiesOfClass(Crawler.class, this.it.getBoundingBox().inflate(90), LivingEntity::isAlive).size();
    }

    /** Both hands at once, and from them waves that run on; there is room between them. */
    private void cut(float power, double... angles) {
        this.sound(Content.STRIKE.get(), 7, 1.3F);
        for (int i = 0; i < 2; i++) Payloads.fx(this.level(), FxKind.SLASH, this.theme, this.it.position().add(0, 2.2, 0), this.forward(), 14, i, 9, this.it.getId());
        this.cone(this.forward(), 14, 58, power, 1, 0.35);
        for (double a : angles) {
            Vec3 way = turn(this.forward(), a);
            this.wall(this.floor(this.it.position().add(way.scale(5)).add(0, 0.5, 0)), way, 1.5, 1.05, 26, 0.6F);
        }
    }

    private void lines(float ticks) {
        for (int i = 0; i < 6; i++) this.tellLane(this.it.position(), this.line(i), 24, 1.3, ticks);
    }

    private Vec3 line(int i) {
        double a = Math.toRadians(this.turns + 60 * i);
        return new Vec3(Math.cos(a), 0, Math.sin(a));
    }

    private void pierce() {
        this.sound(Content.STRIKE.get(), 7, 1.1F);
        this.met.clear();
        for (int i = 0; i < 6; i++) {
            Vec3 way = this.line(i);
            for (int d = 4; d <= 24; d += 4) this.fx(FxKind.HANDS, this.floor(this.it.position().add(way.scale(d)).add(0, 0.5, 0)), 1.7F, 20);
            for (LivingEntity e : this.foes(this.it.position(), 24)) {
                Vec3 off = e.position().subtract(this.it.position());
                double along = off.x * way.x + off.z * way.z, side = Math.abs(off.x * way.z - off.z * way.x);
                if (along > 0 && side < 1.3 + e.getBbWidth() / 2 && off.y < 4) this.once(e, 0.95F, this.it.position(), 0.2, 0.85);
            }
        }
    }

    private List<Vec3> rays() {
        List<Vec3> all = new ArrayList<>();
        int n = this.phase > 4 ? 3 : 2;
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(this.turns + 360.0 / n * i);
            all.add(new Vec3(Math.cos(a), 0, Math.sin(a)));
        }
        return all;
    }

    /** One that looks like it comes from the border and goes straight through where somebody will be. */
    private void rush(LivingEntity who) {
        double a = this.random.nextDouble() * Math.PI * 2, r = this.phase > 4 ? 19 : 23;
        Vec3 from = this.floor(Place.MIDDLE.add(Math.cos(a) * r, 0.5, Math.sin(a) * r)), way = this.soonAt(who, 12).subtract(from).multiply(1, 0, 1);
        if (way.length() < 4) way = Place.MIDDLE.subtract(from).multiply(1, 0, 1);
        way = way.normalize();
        double step = 2.6;
        Vec3 go = way;
        if (Shade.copy(this.level(), from, go.scale(step)) == null) return;
        this.fx(FxKind.SUMMON, from, 2.2F, 20);
        Payloads.fx(this.level(), FxKind.TELL_LANE, this.theme, from, go, (float) (step * Shade.RUSHES + 3), 1.5F, Shade.CROUCHES, -1);
        Set<Integer> passed = new HashSet<>();
        this.later(Shade.CROUCHES, () -> this.sound(from, Content.HOWL.get(), 4, 1.5F));
        for (int i = 1; i <= Shade.RUSHES; i++) {
            Vec3 at = from.add(go.scale(step * i));
            this.later(Shade.CROUCHES + i, () -> {
                for (LivingEntity e : this.foes(at, 2.1)) if (Math.abs(e.getY() - at.y) < 3 && passed.add(e.getId())) this.hit(e, 0.85F, at.subtract(go), 0.9, 0.35);
            });
        }
    }

    private boolean behind() {
        LivingEntity prey = this.prey();
        return prey != null && Math.abs(Mth.wrapDegrees(this.toward(prey.position().subtract(this.it.position())) - this.toward(this.forward()))) > 80;
    }

    private void fill() {
        // one hand, the other one, and both from above, with a step each time: 17 to 25, 33 to 41, 59
        this.feat("combo").range(0, 13).weight(18).rest(30).pause(5).lock(0).at(1, () -> this.tellCone(this.forward(), 13.5, 105, 18)).every(t -> {
            int one = this.first > 0 ? 0 : 1;
            if (t < 15 || t > 25 && t < 32 || t > 41 && t < 45) this.look(9);
            if (t > 44 && t < 58) this.face(this.under, 8);
            if (t > 12 && t < 22 || t > 28 && t < 38) this.step(0.32, 5);
            if (t == 17 || t == 33) {
                this.met.clear();
                this.slash(t == 17 ? one : 1 - one, 13);
            }
            if (t >= 17 && t <= 25) this.rake(one, t == 17, 0.85F);
            if (t == 26) this.tellCone(this.forward(), 13.5, 105, 11);
            if (t >= 33 && t <= 41) this.rake(1 - one, t == 33, 0.85F);
        }).at(44, () -> {
            this.under = this.reach(7, 13);
            this.tellCircle(this.under, 6, 15);
        }).at(59, () -> {
            this.crash(this.under, 6, 1.35F, 0.7F);
            Vec3 at = this.under;
            for (int i = 0; i < (this.phase > 2 ? 2 : 1); i++) this.later(1 + i * 13, () -> this.ripple(at, 34, 0.75, 0.65F));
        });
        // its teeth, twice: 17, 31
        this.feat("bite").range(0, 10).weight(12).rest(70).pause(3).lock(0).when(() -> !this.behind()).at(2, () -> this.tellLane(this.it.position(), this.forward(), 11.5, 2.4, 15)).every(t -> {
            if (t < 9 || t > 18 && t < 23) this.look(10);
        }).at(17, this::snap).at(21, () -> this.tellLane(this.it.position(), this.forward(), 11.5, 2.4, 10)).at(31, this::snap);
        // all the way around: 18 to 32, and later back again: 42 to 56
        this.add("whirl", Pose.CAST, 66).range(0, 13).weight(9).rest(110).pause(5).lock(0).when(() -> !this.behind()).every(this::whirl);
        // the same, but at once when somebody is behind its back
        this.add("turn", Pose.CAST, 66).range(0, 13).weight(60).rest(50).pause(5).lock(0).when(this::behind).every(this::whirl);
        // three fists, and it comes nearer with each: 20, 34, 48
        this.feat("pound").range(3, 18).weight(13).rest(90).pause(5).lock(0).every(t -> {
            for (int i = 0; i < 3; i++) {
                int hits = 20 + 14 * i;
                if (t < hits - 11 && t > hits - 15) this.look(12);
                if (t == hits - 11) {
                    this.under = this.reach(6, 12);
                    this.tellCircle(this.under, 4, 11);
                }
                if (t > hits - 11 && t < hits) {
                    this.face(this.under, 8);
                    if (this.under.subtract(this.it.position()).horizontalDistance() > 8) this.it.advance(0.3);
                }
                if (t != hits) continue;
                this.crash(this.under, 4, 1.05F, 0.9F);
                this.ripple(this.under, 15, 0.72, 0.5F);
            }
        });
        // throws itself across the floor, from as far as one likes: 22 to 36
        this.feat("lunge").range(12, 70).weight(20).rest(100).pause(3).lock(0).at(2, () -> this.sound(Content.GROAN.get(), 9, 1.2F)).every(t -> {
            if (t < 13) this.look(12);
            if (t == 13) {
                LivingEntity prey = this.prey();
                this.way = this.forward();
                this.far = Math.clamp(prey == null ? 12 : prey.position().subtract(this.it.position()).horizontalDistance() - 7, 5, 30);
                this.tellLane(this.it.position(), this.way, this.far + 13, 3.4, 11);
                this.met.clear();
            }
            if (t < 22 || t >= 36) return;
            this.it.advance(this.far / 14);
            for (LivingEntity e : this.foes(this.it.position().add(this.way.scale(3)), 4.6)) if (e.getY() - this.it.getY() < 5) this.once(e, 1.1F, this.it.position(), 1.3, 0.4);
        }).at(22, () -> this.sound(Content.SCREAM.get(), 7, 1.5F)).at(36, () -> {
            Vec3 at = this.ahead(9);
            this.crash(at, 6, 1.25F, 0.6F);
            this.ripple(at, 26, 0.75, 0.6F);
            if (this.random.nextInt(4) < this.phase) this.then = this.phase > 2 && this.random.nextBoolean() ? "whirl" : "combo";
        });
        // an arm that becomes as long as it must be, and brings home whom it finds: 19
        this.feat("grasp").range(10, 32).weight(14).rest(120).pause(4).lock(0).every(t -> {
            if (t < 8) this.look(12);
            if (t == 8) {
                this.way = this.forward();
                this.met.clear();
                this.tellLane(this.it.position(), this.way, 30, 1.9, 11);
            }
            if (t == 19) {
                this.sound(Content.STRIKE.get(), 7, 1.5F);
                for (LivingEntity e : this.foes(this.it.position(), 31)) {
                    Vec3 off = e.position().subtract(this.it.position());
                    double along = off.x * this.way.x + off.z * this.way.z, side = Math.abs(off.x * this.way.z - off.z * this.way.x);
                    if (along < 2 || along > 30 || side > 1.9 + e.getBbWidth() / 2 || off.y > 4 || !this.once(e, 0.6F, this.it.position(), 0, 0)) continue;
                    this.fx(FxKind.TETHER, e.position().add(0, 1, 0), this.it.position().add(0, 3, 0), 1, 0, 16);
                    this.then = "combo";
                    for (int i = 4; i < 17; i++) {
                        int left = 17 - i;
                        this.later(i, () -> this.drag(e, left));
                    }
                }
            }
        });
        // pieces of eaten worlds, where one will be: 20, 32, 44, 56
        this.feat("volley").range(11, 70).weight(15).rest(150).pause(4).lock(0).every(t -> {
            this.look(6);
            if (t < 20 || t > 56 || (t - 20) % 12 != 0) return;
            this.sound(Content.STRIKE.get(), 5, 1.4F);
            Vec3 from = this.it.position().add(this.hand((t - 20) / 12 % 2));
            List<LivingEntity> foes = this.foes(this.it.position(), 70);
            LivingEntity prey = this.prey();
            for (int i = 0; i < 2 + this.phase / 2; i++) {
                LivingEntity who = i == 0 || foes.isEmpty() ? prey : foes.get(this.random.nextInt(foes.size()));
                if (who == null) continue;
                int flight = (int) Math.clamp(who.position().distanceTo(from) / 1.25, 13, 26);
                Vec3 at = i == 0 ? this.soonAt(who, flight * 0.9) : this.floor(this.soonAt(who, flight * 0.4).add(this.random.nextGaussian() * 3.4, 0.5, this.random.nextGaussian() * 3.4));
                this.hurl(from, at, flight);
            }
        });
        // the thin ones drum on the floor, and it comes up under everybody: from 18 on
        this.feat("claws").range(0, 70).weight(11).rest(180).pause(5).lock(10).at(8, () -> this.sound(Content.WHISPER.get(), 8, 0.8F)).every(t -> {
            if (t < 18 || t > 64 || (t - 18) % (this.phase > 2 ? 7 : 9) != 0) return;
            this.sound(Content.STRIKE.get(), 4, 1.5F);
            for (LivingEntity e : this.foes(this.it.position(), 70)) this.fall(FxKind.HANDS, this.soonAt(e, 9), 2.4, 17, 0.85F, null);
        });
        // it looks: from 27 to 92, and its look follows. Near it one is faster than it can turn; far away only what stands between somebody and its face is shelter
        this.feat("stare").range(9, 70).weight(13).rest(280).pause(8).lock(0).at(3, () -> {
            this.sound(Content.STARE.get(), 12, 1);
            this.fx(FxKind.GATHER, this.face(), 5, 22);
        }).every(t -> {
            if (t < 22) this.look(6);
            if (t == 6 || t == 14) this.tellLane(this.it.position(), this.forward(), 46, 1.5, t == 6 ? 9 : 13);
            if (t < 27 || t > 92) return;
            this.look(0.9F + 0.06F * this.phase);
            Vec3 way = this.forward(), from = this.face(), to = this.it.position().add(way.scale(48));
            if (t % 2 == 0) Payloads.fx(this.level(), FxKind.BEAM, this.theme, from, to, 2.2F, 0, 4, -1);
            if (t % 3 != 0) return;
            for (LivingEntity e : this.foes(this.it.position(), 48)) {
                Vec3 off = e.position().subtract(this.it.position());
                double along = off.x * way.x + off.z * way.z, side = Math.abs(off.x * way.z - off.z * way.x);
                if (along < 3 || side > 1.7 || !this.sees(from, e)) continue;
                this.hit(e, 0.5F, this.it.position(), 0.3, 0.08);
            }
        });
        // both arms into the floor, and hands come out of all cracks: 24
        this.feat("swarm").phase(2).range(0, 70).weight(12).rest(330).pause(5).lock(0).when(() -> this.crawlers() < CRAWLERS / 2).at(22, () -> this.sound(Content.STRIKE.get(), 6, 0.6F)).every(t -> {
            int all = 2 + this.phase / 2 + 2 * (Math.max(1, this.players(80).size()) - 1);
            if (t < 24 || (t - 24) % 4 != 0 || (t - 24) / 4 >= all || this.crawlers() >= CRAWLERS) return;
            Vec3 at = this.around(this.it.position(), 6, 13);
            if (at.subtract(Place.MIDDLE).horizontalDistance() > 22) at = this.around(Place.MIDDLE, 4, 14);
            this.fx(FxKind.HANDS, at, 1.6F, 20);
            this.sound(at, Content.SKITTER.get(), 2, 0.7F);
            Crawler.come(this.it, at);
        });
        // both hands crossed over its head: 19, and back up: 35. What they cut runs on over the floor
        this.dark("rend").range(0, 26).weight(18).rest(60).pause(4).at(2, () -> this.tellCone(this.forward(), 14, 58, 17)).every(t -> {
            if (t < 13 || t > 21 && t < 30) this.look(10);
            if (t > 21 && t < 33) this.step(0.3, 6);
        }).at(19, () -> this.cut(0.95F, -26, 0, 26)).at(24, () -> this.tellCone(this.forward(), 14, 58, 11)).at(35, () -> this.cut(0.95F, -13, 13));
        // is gone, 12, and stands behind somebody: 22. Strikes: 37
        this.dark("blink").range(7, 70).weight(20).rest(130).pause(3).at(1, () -> this.sound(Content.WHISPER.get(), 7, 0.6F)).at(11, () -> {
            this.immune = true;
            this.fx(FxKind.SUMMON, this.it.position(), 4, 22);
        }).at(15, () -> {
            LivingEntity prey = this.prey();
            if (prey == null) return;
            Vec3 look = Vec3.directionFromRotation(0, prey.getYRot()), spot = prey.position().subtract(look.scale(7)), out = spot.subtract(Place.MIDDLE).multiply(1, 0, 1);
            double most = this.phase > 4 ? 18 : 22;
            if (out.length() > most) spot = Place.MIDDLE.add(out.normalize().scale(most));
            this.it.teleportTo(spot.x, this.it.getY(), spot.z);
            this.face(prey.position(), 360);
            this.fx(FxKind.SUMMON, this.it.position(), 4, 26);
            this.sound(Content.LAUGH.get(), 5, 0.9F);
        }).at(20, () -> this.immune = false).every(t -> {
            if (t > 15 && t < 24) this.look(14);
            if (t >= 24 && t < 37) this.face(this.under, 8);
        }).at(24, () -> {
            this.under = this.reach(6, 12);
            this.tellCircle(this.under, 5.5, 13);
        }).at(37, () -> {
            this.crash(this.under, 5.5, 1.2F, 0.8F);
            this.ripple(this.under, 18, 0.75, 0.5F);
            if (++this.again < this.phase - 2 && this.random.nextInt(3) > 0) this.then = "blink";
            else this.again = 0;
        });
        // the arms on its back go through the floor, in six lines around it: 20, and between those: 40
        this.dark("spikes").range(0, 30).weight(14).rest(170).pause(5).at(3, () -> {
            LivingEntity prey = this.prey();
            this.turns = prey == null ? this.random.nextInt(60) : this.toward(prey.position().subtract(this.it.position()));
            this.lines(17);
        }).at(20, this::pierce).at(24, () -> {
            this.turns += 30;
            this.lines(16);
        }).at(40, this::pierce);
        // laughs, and there are several: they come from the border, one after the other
        this.dark("legion").range(0, 70).weight(14).rest(320).pause(4).at(18, () -> this.sound(Content.LAUGH.get(), 12, 0.8F)).every(t -> {
            int all = 3 + (this.phase > 4 ? 2 : 0) + this.players(80).size();
            if (t < 20 || (t - 20) % 8 != 0 || (t - 20) / 8 >= all) return;
            List<LivingEntity> foes = this.foes(this.it.position(), 70);
            LivingEntity who = foes.isEmpty() ? this.prey() : foes.get(this.random.nextInt(foes.size()));
            if (who != null) this.rush(who);
        });
        // the eye in its chest: light in two directions, later in three, that goes around like a clock: 32 to 112
        this.dark("cross").range(0, 70).weight(13).rest(420).pause(5).at(2, () -> {
            this.sound(Content.STARE.get(), 12, 0.8F);
            this.turns = this.toward(this.forward()) + 90;
            this.first = this.random.nextBoolean() ? 1 : -1;
            for (Vec3 way : this.rays()) this.tellLane(this.it.position().add(way.scale(3)), way, 34, 1.5, 29);
        }).every(t -> {
            if (t < 32 || t > 112) return;
            this.turns += this.first * (t < 44 ? 0.7 : 1.6);
            Vec3 middle = this.it.position().add(0, 1.4, 0);
            for (Vec3 way : this.rays()) {
                // it begins where its body ends
                if (t % 2 == 0) Payloads.fx(this.level(), FxKind.BEAM, this.theme, middle.add(way.scale(3.2)), middle.add(way.scale(38)), 1.8F, 0, 4, -1);
                if (t % 3 != 0) continue;
                for (LivingEntity e : this.foes(this.it.position(), 38)) {
                    Vec3 off = e.position().subtract(this.it.position());
                    double along = off.x * way.x + off.z * way.z, side = Math.abs(off.x * way.z - off.z * way.x);
                    if (along < 2.5 || side > 1.3 || off.y > 3.5 || !this.sees(middle.add(way.scale(3.2)), e)) continue;
                    this.hit(e, 0.6F, this.it.position(), 0.3, 0.1);
                }
            }
        });
        // whom it has eaten: 34
        this.feat("shades").phase(2).range(0, 60).weight(12).rest(340).pause(6).lock(16).at(10, () -> this.sound(Content.GROAN.get(), 9, 0.6F)).at(34, () -> {
            this.sound(Content.SCREAM.get(), 7, 1.4F);
            List<Shade.Whose> all = new ArrayList<>(List.of(Shade.Whose.values()));
            Collections.shuffle(all, new java.util.Random(this.random.nextLong()));
            for (int i = 0; i < Math.min(all.size(), this.phase - 1); i++) {
                Shade.Whose whose = all.get(i);
                this.later(1 + i * 34, () -> this.shade(whose));
            }
        });
        // goes under, and what is seen of it follows somebody: until 50. Then it comes up, 64, and falls on them with both hands, 82
        this.add("sink", Pose.CAST, 112).phase(2).range(0, 70).weight(13).rest(300).pause(4).lock(0).at(1, () -> {
            this.sound(Content.GROAN.get(), 9, 0.7F);
            this.under = this.it.position();
        }).at(13, () -> this.immune = true).every(t -> {
            if (t > 64 && t < 71) this.look(14);
            if (t < 18 || t >= 50) return;
            LivingEntity prey = this.prey();
            if (prey != null) {
                Vec3 to = prey.position().subtract(this.under).multiply(1, 0, 1), next = this.under.add(to.length() < 0.7 ? Vec3.ZERO : to.normalize().scale(0.66)), out = next.subtract(Place.MIDDLE).multiply(1, 0, 1);
                double most = this.phase > 4 ? 19 : 24;
                this.under = Place.MIDDLE.add(out.length() > most ? out.normalize().scale(most) : out);
            }
            // what hunts below is seen as a glow that runs over the floor, with hands in it
            if (t % 3 == 0) this.fx(FxKind.TELL_CIRCLE, this.under, 3.4F, 5);
            if (t % 4 == 2) {
                this.fx(FxKind.HANDS, this.under, 3, 12);
                this.sound(this.under, Content.WHISPER.get(), 5, 0.6F + t * 0.01F);
            }
        }).at(50, () -> {
            this.it.teleportTo(this.under.x, this.under.y, this.under.z);
            this.tellCircle(this.under, 6.2, 14);
            this.sound(this.under, Content.STRIKE.get(), 6, 0.5F);
        }).at(52, () -> {
            this.it.play("rise");
            this.sound(Content.RISE.get(), 8, 1.4F);
        }).at(64, () -> {
            this.immune = false;
            this.sound(Content.STRIKE.get(), 9, 0.6F);
            this.fx(FxKind.ERUPT, this.under, 6, 24);
            this.circle(this.under, 6.2, 1.3F, 1.1, 0.9);
        }).at(71, () -> {
            this.under = this.reach(7, 13);
            this.tellCircle(this.under, 6, 11);
        }).at(82, () -> {
            this.crash(this.under, 6, 1.25F, 0.7F);
            this.ripple(this.under, 30, 0.75, 0.65F);
        });
        // screams until the sky of others falls down
        this.feat("scream").phase(2).range(0, 60).weight(10).rest(300).pause(5).lock(0).at(18, () -> {
            this.cry();
            for (ServerPlayer p : this.players(60)) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70, 0, false, false));
        }).every(t -> {
            if (t < 22 || t > 60 || t % (this.phase > 3 ? 3 : 4) != 0) return;
            List<LivingEntity> foes = this.foes(this.it.position(), 50);
            Vec3 at = foes.isEmpty() || this.random.nextInt(3) == 0 ? this.around(Place.MIDDLE, 4, 24) : this.floor(foes.get(this.random.nextInt(foes.size())).position().add(this.random.nextGaussian() * 1.5, 0, this.random.nextGaussian() * 1.5));
            this.fall(FxKind.RUBBLE, at, 2.8, 22, 0.95F, null);
        });
        // the dark comes in: 96. One lamp burns
        this.feat("tide").phase(3).range(0, 60).weight(13).rest(620).pause(10).lock(0).at(1, () -> {
            this.lamp = this.random.nextInt(3);
            this.caught = 0;
            Place.light(this.level(), this.lamp, true);
            this.sound(Content.TIDE.get(), 14, 1);
            this.sound(Vec3.atCenterOf(Place.lamp(this.lamp)), SoundEvents.BELL_BLOCK, 10, 0.6F);
            Payloads.fx(this.level(), FxKind.PILLAR, Theme.FROST, Vec3.atBottomCenterOf(Place.lamp(this.lamp)), 2.4F, 96);
            this.words(50, "tide");
            for (ServerPlayer p : this.level().players()) PacketDistributor.sendToPlayer(p, new Net.Gloom(3));
        }).every(t -> {
            if (this.lamp < 0 || t > 92 || t % 20 != 5) return;
            Vec3 at = Vec3.atBottomCenterOf(Place.lamp(this.lamp));
            Payloads.fx(this.level(), FxKind.TELL_RING, Theme.FROST, at, (float) SPARED, 22);
            this.sound(at, SoundEvents.BELL_BLOCK, 8, 0.6F);
        }).at(96, () -> {
            if (this.lamp < 0) return;
            Vec3 at = Vec3.atBottomCenterOf(Place.lamp(this.lamp));
            this.sound(Content.STRIKE.get(), 14, 0.5F);
            this.fx(FxKind.SHOCKWAVE, this.it.position(), 46, 20);
            for (LivingEntity e : this.foes(Place.MIDDLE, 60)) {
                if (e.position().subtract(at).horizontalDistance() <= SPARED) continue;
                boolean player = e instanceof ServerPlayer;
                if (player) this.caught++;
                // nobody tells the companions where to stand
                if (this.hit(e, player ? 2.1F : 0.6F, this.it.position(), 0.8, 0.4) && player) e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
            }
        }).at(104, () -> {
            if (this.lamp >= 0) Place.light(this.level(), this.lamp, false);
            this.lamp = -1;
            this.gloom();
            // it has put everything into it
            if (this.caught == 0 && !this.players(80).isEmpty()) this.stun(100);
        });
        // draws in what is left: 30 to 130
        this.feat("pull").phase(5).range(0, 60).weight(13).rest(560).pause(10).lock(0).at(4, () -> {
            this.sound(Content.PULL.get(), 14, 1);
            this.words(40, "pull");
            this.fx(FxKind.GATHER, this.it.position().add(this.forward().scale(4)).add(0, 4, 0), 7, 30);
        }).every(t -> {
            if (t < 30 || t > 130) return;
            Vec3 mouth = this.it.position().add(this.forward().scale(5));
            for (LivingEntity e : this.foes(this.it.position(), 60)) {
                Vec3 to = mouth.subtract(e.position()).multiply(1, 0, 1);
                double d = to.length(), power = (0.035 + 0.04 * (t - 30) / 100.0) * (e instanceof ServerPlayer ? 1 : 0.6);
                if (d > 3.2) {
                    e.push(to.x / d * power, 0, to.z / d * power);
                    e.syncVelocity = true;
                } else if (t % 10 == 0 && this.hit(e, 1.3F, mouth, 0, 0)) this.blow(e, e.position().subtract(this.it.position()), 2.2, 0.7);
            }
            if (t % 14 == 0) this.fx(FxKind.SHOCKWAVE, mouth, 6, 14);
        }).at(138, () -> this.stun(90));
    }

    /** Where the prey stands, as far as its arms go. */
    private Vec3 reach(double least, double most) {
        LivingEntity prey = this.prey();
        double d = prey == null ? least : prey.position().subtract(this.it.position()).horizontalDistance();
        return this.ahead(Math.clamp(d, least, most));
    }

    private boolean sees(Vec3 from, LivingEntity e) {
        Vec3 to = e.getBoundingBox().getCenter();
        // only what is high enough to hide behind counts: from its face down to somebody the line goes over the rubble
        return this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() == HitResult.Type.MISS;
    }

    /** One of them, near somebody, does what they always did. */
    private void shade(Shade.Whose whose) {
        List<ServerPlayer> all = this.players(80);
        if (all.isEmpty() || !this.it.isAlive()) return;
        ServerPlayer who = all.get(this.random.nextInt(all.size()));
        double a = this.random.nextDouble() * Math.PI * 2, r = whose == Shade.Whose.HONDURA ? 9 : 8;
        Vec3 at = who.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), out = at.subtract(Place.MIDDLE).multiply(1, 0, 1);
        if (out.length() > 21) at = Place.MIDDLE.add(out.normalize().scale(21));
        Vec3 there = new Vec3(at.x, Place.Y + 1, at.z);
        Shade one = Shade.come(this.level(), whose, there, who.position());
        if (one == null) return;
        this.fx(FxKind.SUMMON, there, 2.4F, 26);
        this.sound(there, Content.WHISPER.get(), 6, 0.7F);
        switch (whose) {
            // lightning, where everybody stands
            case ZEUS -> {
                for (int i = 0; i < 4; i++) this.later(Shade.WAIT + 4 + i * 9, () -> {
                    this.sound(there, SoundEvents.TRIDENT_THUNDER.value(), 3, 0.7F);
                    for (LivingEntity e : this.foes(Place.MIDDLE, 60)) this.fall(FxKind.STRIKE, this.floor(e.position()), 2.2, 18, 0.9F, null);
                });
            }
            // the spear, three times
            case ODIN -> {
                for (int i = 0; i < 3; i++) this.later(Shade.WAIT + 12 + i * 11, () -> {
                    List<ServerPlayer> now = this.players(80);
                    if (now.isEmpty()) return;
                    ServerPlayer to = now.get(this.random.nextInt(now.size()));
                    this.sound(there, SoundEvents.TRIDENT_THROW.value(), 3, 0.6F);
                    this.shoot(Missile.Kind.GUNGNIR, there.add(0, 4.6, 0), to.position().add(to.getDeltaMovement().multiply(5, 0, 5)).add(0, 0.8, 0), 1.5, 1);
                });
            }
            // her weight
            default -> {
                Vec3 to = there.add(who.position().subtract(there).multiply(1, 0, 1).normalize().scale(6.5));
                this.later(Shade.WAIT + 2, () -> this.tellCircle(to, 6, 24));
                this.later(Shade.WAIT + 26, () -> {
                    this.sound(to, SoundEvents.GENERIC_EXPLODE.value(), 6, 0.5F);
                    this.fx(FxKind.IMPACT, to, 6, 22);
                    this.circle(to, 6, 1.35F, 1, 0.55);
                    this.ripple(to, 24, 0.7, 0.7F);
                });
            }
        }
    }

    /** After some great things its head sinks for a moment. */
    @Override
    protected void stop() {
        Feat did = this.now;
        super.stop();
        // whatever hid it is over, also when something else came in between
        if (did != null) this.immune = false;
        // what begins as an answer to something is no work for it
        if (did == null || this.stun > 0 || this.then != null || did.name.equals("turn") || did.name.equals("bite") || ++this.tired < 7) return;
        this.tired = 0;
        this.stun(70);
        this.sound(Content.GROAN.get(), 9, 0.8F);
    }

    /** How dark it is, by how far it has come. */
    void gloom() {
        for (ServerPlayer p : this.level().players()) PacketDistributor.sendToPlayer(p, new Net.Gloom(this.phase == 5 ? 5 : this.phase == 4 ? 4 : this.phase == 3 ? 2 : 1));
    }

    @Override
    protected void always() {
        if (this.it.tickCount % 10 == 0) this.wear();
        if (this.then != null && this.now == null && this.stun == 0 && !this.immune && this.prey() != null) {
            String next = this.then;
            this.then = null;
            if (next.equals("combo") && this.behind()) next = "turn";
            this.force(next);
        }
        if (this.it.tickCount % 40 == 0) this.earnest = (float) this.players(80).stream().mapToDouble(p -> olympus.boss.Boss.might.applyAsDouble(p)).max().orElse(0);
        // the edge of the world: a ring every six ticks
        if (this.crumbles < 0 || this.it.tickCount % 6 != 0) return;
        if (this.crumbles % 2 == 0) this.sound(this.around(Place.MIDDLE, 24, 34), SoundEvents.GENERIC_EXPLODE.value(), 5, 0.5F);
        if (Place.crumble(this.level(), this.crumbles++)) this.crumbles = -1;
    }

    @Override
    protected void onPhase(int phase) {
        this.tired = this.stun = this.again = 0;
        this.then = null;
        if (this.lamp >= 0) Place.light(this.level(), this.lamp, false);
        this.lamp = -1;
        this.immune = true;
        this.it.tempo(1);
        if (phase == 4) {
            this.shed();
            return;
        }
        this.calm = 60;
        this.it.play("phase");
        this.sound(Content.GROAN.get(), 10, 0.5F);
        this.later(28, () -> this.words(70, "phase" + phase));
        this.later(34, () -> {
            this.immune = false;
            // its skin tears where one can see it
            this.it.phase(phase);
            this.sound(Content.TEAR.get(), 8, 0.7F);
            this.cry();
            this.fx(FxKind.ERUPT, this.it.position(), 8, 26);
            this.ripple(this.it.position(), 40, 0.8, 0.8F);
            this.gloom();
            if (phase == 5) this.crumbles = 0;
        });
        this.later(62, () -> {
            this.it.tempo(this.tempo());
            if (this.now == null) this.it.play(null);
        });
    }

    /** From the first tremor to the scream of what comes out. */
    private static final int TORN = 100, STANDS = 84, OVER = 128;

    /** It had a skin. */
    private void shed() {
        this.calm = TORN + OVER;
        this.it.play("shed");
        this.sound(Content.GROAN.get(), 10, 0.4F);
        for (ServerPlayer p : this.level().players()) PacketDistributor.sendToPlayer(p, new Net.Gloom(3));
        // it drags itself to the middle, and throws off whoever holds on to it
        for (int i = 0; i < 40; i++) this.later(i, () -> {
            Vec3 home = Place.MIDDLE.subtract(this.it.position()).multiply(1, 0, 1);
            if (home.length() > 0.5) this.it.setPos(this.it.position().add(home.scale(Math.min(1, 0.45 / home.length()))));
        });
        for (int i = 0; i < 6; i++) this.later(10 + i * 6, () -> this.sound(Content.HEART.get(), 8, 0.8F));
        this.later(46, () -> {
            this.sound(Content.TEAR.get(), 12, 0.6F);
            this.sound(Content.SCREAM.get(), 9, 0.7F);
            for (LivingEntity e : this.foes(this.it.position(), 11)) this.blow(e, e.position().subtract(this.it.position()), 1.5, 0.4);
            this.fx(FxKind.GATHER, this.it.position().add(0, 7, 0), 7, 30);
            this.words(44, "skin0");
        });
        this.later(60, () -> this.sound(Content.TEAR.get(), 12, 0.5F));
        this.later(80, () -> {
            this.sound(Content.TEAR.get(), 12, 0.4F);
            this.sound(Content.STRIKE.get(), 9, 0.5F);
            this.fx(FxKind.RUBBLE, this.ahead(7), 6, 24);
        });
        this.later(TORN, () -> {
            Husk.leave(this.it);
            this.it.phase(4);
            this.it.shape(TheVoid.SHADOW);
            this.it.play("emerge");
            this.sound(Content.TEAR.get(), 12, 0.35F);
            this.fx(FxKind.SUMMON, this.it.position().add(0, 5, 0), 6, 40);
            this.words(52, "skin1", "skin2");
        });
        for (int i = 0; i < 4; i++) this.later(TORN + 14 + i * 14, () -> this.sound(Content.TEAR.get(), 7, 0.5F + 0.1F * this.random.nextFloat()));
        this.later(TORN + STANDS, () -> {
            this.sound(Content.HOWL.get(), 16, 0.8F);
            this.cry();
            this.fx(FxKind.ERUPT, this.it.position(), 10, 30);
            this.fx(FxKind.SHOCKWAVE, this.it.position(), 46, 26);
            this.ripple(this.it.position(), 40, 0.8, 0.8F);
            this.gloom();
            this.immune = false;
        });
        this.later(TORN + OVER, () -> {
            this.it.tempo(this.tempo());
            if (this.now == null) this.it.play(null);
        });
    }

    /** What a phase leaves on it, also when it was not there to see it: after the world was closed. */
    private void wear() {
        if (this.immune || this.it.phase() == this.phase) return;
        this.it.phase(this.phase);
        if (this.phase > 3 && !this.it.bare()) this.it.shape(TheVoid.SHADOW);
        this.gloom();
    }
}
