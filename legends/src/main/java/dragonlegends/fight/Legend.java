package dragonlegends.fight;

import dragonlegends.Config;
import dragonlegends.DragonLegends;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * What the great ones of the game itself share in a real fight, on top of what they always did: phases, blows that are announced on the floor and can be avoided, and moments in which
 * they are weak. Nothing of it breaks blocks. It lives beside the creature and not in it, so that every other mod still finds the creature that it knows.
 */
public abstract class Legend {
    private record Later(long time, Runnable action) {
    }

    /** a ring that runs over the floor; whoever is in the air when it comes is safe */
    private static final class Ripple {
        final Vec3 at;
        final double max, speed;
        final float power;
        final Set<Integer> hit = new HashSet<>();
        double r;

        Ripple(Vec3 at, double max, double speed, float power) {
            this.at = at;
            this.max = max;
            this.speed = speed;
            this.power = power;
        }
    }

    public final Mob self;
    protected final Theme theme;
    /** damage of a blow of power 1 */
    protected final float strength;
    protected final List<Feat> feats = new ArrayList<>();
    private final List<Later> later = new ArrayList<>();
    private final List<Ripple> ripples = new ArrayList<>();
    protected final RandomSource random;
    @Nullable
    protected Feat now, last;
    protected float time;
    protected int calm = 30, phase = 1, stun;
    /** nothing can hurt it now */
    protected boolean immune;
    private boolean due, grown;
    /** also against players in creative mode: only for trying things out */
    public boolean testing;

    protected Legend(Mob self, Theme theme, float strength) {
        this.self = self;
        this.theme = theme;
        this.strength = strength;
        this.random = self.getRandom();
    }

    /** How many times its old health it has. */
    protected abstract double endurance();

    /** Shares of its health where the next phase starts. */
    protected float[] thresholds() {
        return new float[]{0.66F, 0.33F};
    }

    /** Whether it fights now, so that it may begin something. */
    protected abstract boolean ready();

    @Nullable
    protected abstract LivingEntity prey();

    protected abstract void onPhase(int phase);

    /** Holds it where it is while it does something. */
    protected void still() {
        this.self.getNavigation().stop();
        this.self.setDeltaMovement(0, Math.min(0, this.self.getDeltaMovement().y), 0);
    }

    protected float tempo() {
        return 1 + 0.13F * (this.phase - 1);
    }

    protected Feat add(String name, Pose pose, int length) {
        Feat feat = new Feat(name, pose, length);
        this.feats.add(feat);
        return feat;
    }

    public List<String> names() {
        return this.feats.stream().map(f -> f.name).toList();
    }

    /** Tries one out, whatever the distance. */
    public boolean force(String name) {
        for (Feat f : this.feats)
            if (f.name.equals(name)) {
                this.begin(f);
                return true;
            }
        return false;
    }

    public float strength() {
        return this.strength;
    }

    public int phase() {
        return this.phase;
    }

    // ---- every tick

    public final void tick() {
        if (!this.self.isAlive()) {
            this.end();
            return;
        }
        long time = this.level().getGameTime();
        for (Later l : List.copyOf(this.later))
            if (l.time <= time) {
                this.later.remove(l);
                l.action.run();
            }
        this.runRipples();
        this.grow();
        if (this.stun > 0 && --this.stun == 0) this.show(Pose.NONE, 0);
        if (this.due) {
            this.due = false;
            this.stop();
            this.phase++;
            this.onPhase(this.phase);
        }
        this.always();
        if (this.stun > 0) {
            this.still();
            return;
        }
        if (this.now != null) {
            float before = this.time;
            this.time += this.tempo();
            Feat f = this.now;
            LivingEntity prey = this.prey();
            if (before < f.lock && prey != null) this.face(prey.position(), 12);
            f.run(before, this.time);
            if (this.now == f && this.time >= f.length) this.stop();
            return;
        }
        if (this.calm > 0) {
            this.calm--;
            return;
        }
        LivingEntity prey = this.prey();
        if (prey == null || !this.ready() || !Config.FIGHTS.get()) return;
        Feat next = this.pick(prey.position().subtract(this.self.position()).horizontalDistance());
        if (next != null) this.begin(next);
    }

    protected void always() {
    }

    @Nullable
    private Feat pick(double distance) {
        long time = this.level().getGameTime();
        List<Feat> able = this.feats.stream().filter(f -> f.phase <= this.phase && f.ready <= time && distance >= f.from && distance <= f.to && f.when.getAsBoolean()).toList();
        int total = able.stream().mapToInt(this::weight).sum();
        if (total == 0) return null;
        int dice = this.random.nextInt(total);
        for (Feat f : able) if ((dice -= this.weight(f)) < 0) return f;
        return null;
    }

    private int weight(Feat f) {
        return f == this.last ? Math.max(1, f.weight / 4) : f.weight;
    }

    protected void begin(Feat next) {
        this.stop();
        this.now = this.last = next;
        this.time = 0;
        next.ready = this.level().getGameTime() + (long) (next.length / this.tempo()) + next.rest;
        this.show(next.pose, Math.round(next.length / this.tempo()));
    }

    protected void stop() {
        if (this.now == null) return;
        this.calm = Math.round(this.now.pause / this.tempo());
        this.now = null;
        this.show(Pose.NONE, 0);
    }

    protected void show(Pose pose, int length) {
        this.self.setData(DragonLegends.SHOW, new Show(this.phase, pose, (int) this.level().getGameTime(), length));
    }

    /** Everything that is still to come from it. */
    protected void end() {
        this.later.clear();
        this.ripples.clear();
        this.now = null;
    }

    // ---- how much it stands

    /** Once, when somebody is there: more health for a legend, and more for everybody who comes against it, as for the gods. */
    private void grow() {
        if (this.grown || this.self.tickCount < 5 || this.self.tickCount % 10 != 0) return;
        List<ServerPlayer> there = this.level().getPlayers(p -> !p.isSpectator() && p.distanceToSqr(this.self) < 160 * 160);
        if (there.isEmpty()) return;
        this.grown = true;
        AttributeInstance health = this.self.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        float share = this.self.getHealth() / this.self.getMaxHealth();
        long friends = this.level().getEntitiesOfClass(LivingEntity.class, this.self.getBoundingBox().inflate(120), e -> e.isAlive() && e instanceof OwnableEntity pet && pet.getOwner() instanceof Player).size();
        health.addOrReplacePermanentModifier(new AttributeModifier(DragonLegends.id("legend"), this.endurance() * Config.ENDURANCE.get() - 1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        health.addOrReplacePermanentModifier(new AttributeModifier(DragonLegends.id("company"), 0.4 * (Math.min(there.size(), 8) - 1) + 0.12 * Math.min(friends, 8), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        this.self.setHealth(this.self.getMaxHealth() * share);
        // what it had already lost when the world was closed
        this.phase = 1;
        for (float t : this.thresholds()) if (share < t - 0.001F) this.phase++;
        this.show(Pose.NONE, 0);
    }

    /** @return what is left of a blow: every phase has its turn, and a moment of weakness counts */
    public float hurt(float amount) {
        if (this.immune) return 0;
        if (this.stun > 0) amount *= 1.5F;
        float[] steps = this.thresholds();
        if (this.grown && this.phase <= steps.length) {
            float floor = this.self.getMaxHealth() * steps[this.phase - 1];
            if (this.self.getHealth() - amount <= floor) {
                this.due = true;
                amount = Math.max(0, this.self.getHealth() - floor);
            }
        }
        return amount;
    }

    /** Whether a common blow of the creature counts while it is busy with something greater. */
    public boolean busy() {
        return this.now != null || this.stun > 0;
    }

    protected void stun(int ticks) {
        this.stop();
        this.stun = ticks;
        this.show(Pose.STUNNED, ticks);
    }

    // ---- where

    protected final ServerLevel level() {
        return (ServerLevel) this.self.level();
    }

    public Vec3 forward() {
        return Vec3.directionFromRotation(0, this.self.yBodyRot);
    }

    protected void face(Vec3 at, float most) {
        Vec3 to = at.subtract(this.self.position());
        float want = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90, yaw = Mth.approachDegrees(this.self.yBodyRot, want, most);
        this.self.setYRot(yaw);
        this.self.yBodyRot = yaw;
        this.self.setYHeadRot(Mth.approachDegrees(this.self.getYHeadRot(), want, most * 2));
    }

    /** The floor under a point. */
    protected Vec3 floor(Vec3 at) {
        HitResult hit = this.level().clip(new ClipContext(at.add(0, 3, 0), at.add(0, -24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
    }

    /** some place around a point */
    protected Vec3 around(Vec3 at, double from, double to) {
        double a = this.random.nextDouble() * Math.PI * 2, r = from + (to - from) * Math.sqrt(this.random.nextDouble());
        return this.floor(at.add(Math.cos(a) * r, 2, Math.sin(a) * r));
    }

    // ---- whom

    public boolean canHit(Entity entity) {
        if (!(entity instanceof LivingEntity target) || target == this.self || !target.isAlive() || target instanceof ArmorStand) return false;
        return !(target instanceof Player player) || !player.isSpectator() && (this.testing || !player.isCreative());
    }

    protected List<LivingEntity> foes(Vec3 at, double radius) {
        return this.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2 + 14, radius * 2), e -> this.canHit(e) && e.position().subtract(at).horizontalDistance() - e.getBbWidth() / 2 <= radius);
    }

    /** the players that it can reach at all */
    protected List<ServerPlayer> players(double radius) {
        return this.level().getPlayers(p -> this.canHit(p) && p.distanceToSqr(this.self) < radius * radius);
    }

    // ---- blows

    protected boolean hit(LivingEntity target, float power, Vec3 from, double push, double up) {
        DamageSource source = new DamageSource(this.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(this.theme.damage), this.self);
        boolean hurt = target.hurtServer(this.level(), source, (float) (this.strength * power * Config.STRENGTH.get()));
        if (hurt && (push != 0 || up != 0)) this.blow(target, target.position().subtract(from), push, up);
        return hurt;
    }

    protected void blow(LivingEntity target, Vec3 away, double push, double up) {
        double left = 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) * 0.6;
        Vec3 flat = away.multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1.0E-4 ? this.forward() : flat.normalize();
        // nobody falls into the void by a blow of theirs: where the ground ends behind somebody, they are only lifted off their feet
        if (!this.safe(target.position(), flat, 2 + push * 7)) {
            push *= 0.12;
            up = Math.min(up, 0.25);
        }
        target.setDeltaMovement(target.getDeltaMovement().scale(0.4).add(flat.scale(push * left)).add(0, up * left, 0));
        target.syncVelocity = true;
    }

    private boolean safe(Vec3 at, Vec3 way, double far) {
        for (double d = 1.5; d <= far; d += 1.5) {
            Vec3 there = at.add(way.scale(d));
            var hit = this.level().clip(new ClipContext(there.add(0, 2, 0), there.add(0, -14, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() == HitResult.Type.MISS || this.level().getFluidState(hit.getBlockPos().above()).is(net.minecraft.tags.FluidTags.LAVA)) return false;
        }
        return true;
    }

    protected int cone(Vec3 direction, double range, double half, float power, double push, double up) {
        int n = 0;
        for (LivingEntity e : this.foes(this.self.position(), range)) {
            Vec3 to = e.position().subtract(this.self.position()).multiply(1, 0, 1);
            if (Math.abs(e.getY() - this.self.getY()) > 9 || to.length() > 1.5 && Math.acos(Math.clamp(to.normalize().dot(direction), -1, 1)) * Mth.RAD_TO_DEG > half) continue;
            if (this.hit(e, power, this.self.position(), push, up)) n++;
        }
        return n;
    }

    protected int circle(Vec3 at, double radius, float power, double push, double up) {
        int n = 0;
        for (LivingEntity e : this.foes(at, radius)) if (Math.abs(e.getY() - at.y) < 4 && this.hit(e, power, at, push, up)) n++;
        return n;
    }

    protected int lane(Vec3 from, Vec3 direction, double length, double half, float power, double push, double up) {
        int n = 0;
        for (LivingEntity e : this.foes(from.add(direction.scale(length / 2)), length / 2 + half)) {
            Vec3 to = e.position().subtract(from);
            double along = to.x * direction.x + to.z * direction.z, side = Math.abs(to.x * direction.z - to.z * direction.x);
            if (along < -0.5 || along > length || side > half + e.getBbWidth() / 2 || Math.abs(to.y) > 7) continue;
            if (this.hit(e, power, from, push, up)) n++;
        }
        return n;
    }

    /** A shockwave that can be jumped over. */
    protected void ripple(Vec3 at, double max, double speed, float power) {
        this.ripples.add(new Ripple(at, max, speed, power));
        Payloads.fx(this.level(), FxKind.SHOCKWAVE, this.theme, at, (float) max, (int) Math.ceil(max / speed));
    }

    private void runRipples() {
        for (Ripple w : List.copyOf(this.ripples)) {
            double before = w.r;
            w.r += w.speed;
            for (LivingEntity e : this.foes(w.at, w.r)) {
                double d = e.position().subtract(w.at).horizontalDistance();
                Vec3 ground = this.floor(e.position());
                if (d < before - 0.6 || !e.onGround() && e.getY() - ground.y > 0.4 || Math.abs(ground.y - w.at.y) > 4 || !w.hit.add(e.getId())) continue;
                this.hit(e, w.power, w.at, 0.6, 0.42);
                // the blow can have ended the fight, by what it was paid back with or because nobody is left: then all rings are gone
                if (!this.ripples.contains(w)) return;
            }
            if (w.r >= w.max) this.ripples.remove(w);
        }
    }

    /** Something that falls on a place that was announced before. */
    protected void fall(FxKind look, Vec3 at, double radius, int ticks, float power, @Nullable Consumer<LivingEntity> more) {
        this.fx(FxKind.TELL_CIRCLE, at, (float) radius, ticks);
        this.later(ticks, () -> {
            this.fx(look, at, (float) radius, look == FxKind.HANDS ? 34 : 18);
            this.sound(at, look == FxKind.HANDS ? SoundEvents.EVOKER_FANGS_ATTACK : SoundEvents.GENERIC_EXPLODE.value(), 1.4F, 0.8F);
            for (LivingEntity e : this.foes(at, radius)) if (Math.abs(e.getY() - at.y) < 4 && this.hit(e, power, at, 0.4, 0.3) && more != null) more.accept(e);
        });
    }

    /** A wave that runs over the floor in a straight line; there is always room beside it. */
    protected void wall(Vec3 from, Vec3 direction, double half, double speed, int life, float power) {
        Payloads.fx(this.level(), FxKind.WAVE, this.theme, from, direction, (float) half, (float) speed, life, -1);
        Set<Integer> hit = new HashSet<>();
        for (int t = 1; t <= life; t++) {
            Vec3 at = from.add(direction.scale(speed * t));
            this.later(t, () -> {
                for (LivingEntity e : this.foes(at, half + 1)) {
                    Vec3 to = e.position().subtract(at);
                    if (Math.abs(to.x * direction.x + to.z * direction.z) > 1.1 || Math.abs(to.x * direction.z - to.z * direction.x) > half || to.y > 2.4 || to.y < -3 || !hit.add(e.getId())) continue;
                    if (this.hit(e, power, at, 0, 0)) this.blow(e, direction, 1, 0.42);
                }
            });
        }
    }

    protected Missile shoot(Missile.Kind what, Vec3 from, Vec3 at, double speed, float power) {
        return Missile.shoot(this.self, what, this.theme, from, at.subtract(from).normalize().scale(speed), (float) (power * this.strength * Config.STRENGTH.get()));
    }

    protected Zone zone(Zone.Kind what, Vec3 at, float radius, int life, float power) {
        return Zone.place(this.self, what, this.theme, at, radius, life, (float) (power * this.strength * Config.STRENGTH.get()));
    }

    // ---- warnings, in the time of the feat

    protected final void later(int ticks, Runnable action) {
        this.later.add(new Later(this.level().getGameTime() + ticks, action));
    }

    private int soon(float ticks) {
        return Math.max(2, Math.round(ticks / this.tempo()));
    }

    protected void tellCone(Vec3 direction, double range, double half, float ticks) {
        Payloads.fx(this.level(), FxKind.TELL_CONE, this.theme, this.floor(this.self.position().add(direction.scale(2))).subtract(direction.scale(2)), direction, (float) range, (float) half, this.soon(ticks), -1);
    }

    protected void tellCircle(Vec3 at, double radius, float ticks) {
        this.fx(FxKind.TELL_CIRCLE, at, (float) radius, this.soon(ticks));
    }

    protected void tellLane(Vec3 from, Vec3 direction, double length, double half, float ticks) {
        Payloads.fx(this.level(), FxKind.TELL_LANE, this.theme, from, direction, (float) length, (float) half, this.soon(ticks), -1);
    }

    protected void fx(FxKind kind, Vec3 at, float scale, int life) {
        Payloads.fx(this.level(), kind, this.theme, at, scale, life);
    }

    protected void fx(FxKind kind, Vec3 at, Vec3 b, float scale, float extra, int life) {
        Payloads.fx(this.level(), kind, this.theme, at, b, scale, extra, life, -1);
    }

    protected void sound(SoundEvent sound, float volume, float pitch) {
        this.sound(this.self.position(), sound, volume, pitch);
    }

    protected void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch * (0.95F + this.random.nextFloat() * 0.1F));
    }

    protected static Vec3 flat(Vec3 v) {
        Vec3 f = v.multiply(1, 0, 1);
        return f.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    protected static Vec3 turn(Vec3 v, double degrees) {
        return v.yRot((float) Math.toRadians(-degrees));
    }
}
