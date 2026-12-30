package dragonbeasts;

import dragonheroes.Allies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A trick while it is being done, and everything that one can do in it. */
public final class Doing {
    public final Trick trick;
    public final Mob mob;
    public final LivingEntity target;
    public final ServerLevel level;
    final Kit kit;
    /** level of the creature, or what it would be */
    public final int rank;
    /** ticks since it began */
    public int time;
    /** where it is aimed, flat and of length one, and at which place */
    public Vec3 dir = new Vec3(1, 0, 0), at;
    /** the same direction with its rise and fall, for what flies, swims or is thrown */
    public Vec3 way = this.dir;
    /** whoever has been hit already by what goes on for a while */
    final Set<LivingEntity> struck = new HashSet<>();
    final long born;
    boolean done, over;
    int count;
    /** blows that arrived */
    public int landed;
    /** places, when there is more than one */
    Vec3 @org.jspecify.annotations.Nullable [] spots;

    Doing(Trick trick, Kit kit, Mob mob, LivingEntity target, int rank) {
        this.trick = trick;
        this.kit = kit;
        this.mob = mob;
        this.target = target;
        this.rank = rank;
        this.level = (ServerLevel) mob.level();
        this.born = this.level.getGameTime();
        this.at = target.position();
        this.aim();
    }

    // ---- time

    /** @return false when it is over */
    boolean tick() {
        Mob m = this.mob;
        int t = this.time;
        if (this.over || t < this.trick.wind && (!this.target.isAlive() || this.target.isRemoved() || this.target.level() != m.level() || this.target instanceof Player p && (p.isCreative() || p.isSpectator()))) return false;
        if (this.stale()) return false;
        m.getSensing().tick();
        if (t < this.trick.lock) this.aim();
        this.rest();
        if (t < this.trick.wind) this.face(this.dir, 24);
        for (Trick.Cue cue : this.trick.cues) if (this.trick.when(cue) == t) cue.action().accept(this);
        if (t == this.trick.wind) Voices.act(this);
        this.trick.always.accept(this, t);
        this.time++;
        return !this.over && this.time < this.trick.length;
    }

    /** Something has held it up, such as a horse that began to eat: what was announced is no longer true. */
    boolean stale() {
        return Math.abs(this.level.getGameTime() - this.born) > this.time + 4;
    }

    /** It stands where it is, unless something throws it. */
    private void rest() {
        Mob m = this.mob;
        if (this.time == 0) {
            m.getNavigation().stop();
            m.getMoveControl().setWait();
        }
        m.setXxa(0);
        m.setYya(0);
        m.setZza(0);
        m.setJumping(false);
    }

    /** Looks for its prey once more. */
    void aim() {
        this.at = this.target.position();
        Vec3 to = this.at.subtract(this.mob.position()).horizontal();
        if (to.lengthSqr() > 1.0E-4) this.dir = to.normalize();
        Vec3 whole = this.target.getBoundingBox().getCenter().subtract(this.mob.getBoundingBox().getCenter());
        this.way = whole.lengthSqr() > 1.0E-4 ? whole.normalize() : this.dir;
    }

    void end() {
        this.over = true;
    }

    /** Ticks until what is announced happens. */
    public int left() {
        return this.trick.wind - this.time;
    }

    float roll() {
        return this.mob.getRandom().nextFloat();
    }

    // ---- the body

    void face(Vec3 way, float most) {
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, now = Mth.approachDegrees(this.mob.getYRot(), yaw, most);
        this.mob.setYRot(now);
        this.mob.yBodyRot = now;
        this.mob.setYHeadRot(now);
        double dy = this.target.getEyeY() - this.mob.getEyeY(), far = Math.max(0.5, this.target.position().subtract(this.mob.position()).horizontalDistance());
        this.mob.setXRot((float) -Math.clamp(Math.toDegrees(Math.atan2(dy, far)), -50, 50));
    }

    /** A pace of its own in this direction, whatever is in the way of its feet. */
    void go(Vec3 way, double speed) {
        double y = this.mob.getDeltaMovement().y;
        this.mob.setDeltaMovement(way.x * speed, this.trick.floats ? way.y * speed : y, way.z * speed);
        this.mob.needsSync = true;
    }

    void stop() {
        this.mob.setDeltaMovement(this.mob.getDeltaMovement().multiply(0.2, 1, 0.2));
        this.mob.needsSync = true;
    }

    /** Through the air to a place, in so many ticks. */
    void leap(Vec3 to, int ticks) {
        leap(this.mob, to, ticks);
    }

    static void leap(Mob mob, Vec3 to, int ticks) {
        Vec3 way = to.subtract(mob.position());
        double flat = 0.09 / (1 - Math.pow(0.91, ticks)), g = mob.getGravity(), rise = 0, fall = 0, v = 0, w = 1;
        for (int i = 0; i < ticks; i++) {
            fall += v;
            rise += w;
            v = (v - g) * 0.98;
            w *= 0.98;
        }
        Vec3 h = new Vec3(way.x * flat, 0, way.z * flat);
        if (h.length() > 1.5) h = h.normalize().scale(1.5);
        mob.setOnGround(false);
        mob.setDeltaMovement(h.x, Math.clamp((way.y - fall) / rise, 0.2, 1.25), h.z);
        mob.needsSync = true;
    }

    /** Whether it is down again after a leap; true only once. */
    boolean lands() {
        this.mob.resetFallDistance();
        if (this.done || !this.mob.onGround() && !this.mob.isInWater() && this.time < this.trick.length - 1) return false;
        return this.done = true;
    }

    /** Its bow or crossbow drawn, for all to see. */
    void draw() {
        InteractionHand hand = Moves.bow(this.mob);
        if (hand != null) this.mob.startUsingItem(hand);
    }

    void swing() {
        this.mob.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
    }

    /** Whether it may go on in this direction: ground ahead, nothing that burns. */
    boolean path(Vec3 way, double far) {
        return room(this.level, this.mob, way, far) >= far;
    }

    // ---- who is hit

    /** Whether it would strike this one too. */
    public boolean foe(LivingEntity e) {
        Mob m = this.mob;
        if (e == m || !e.isAlive() || e instanceof ArmorStand || e.isInvulnerable() || e.isSpectator() || e instanceof Player p && p.isCreative() || e.isPassengerOfSameVehicle(m) || !m.canAttack(e)) return false;
        if (e == this.target) return true;
        ServerPlayer owner = Allies.owner(m);
        if (owner != null) return e instanceof Mob other && other.getTarget() != null && !Allies.spared(owner, e);
        if (m.isAlliedTo(e)) return false;
        LivingEntity prey = e instanceof Mob other ? other.getTarget() : null;
        if (m instanceof Enemy) {
            if (e instanceof Player || Allies.owner(e) != null || prey == m) return true;
            return !(e instanceof Enemy) && prey instanceof Enemy;
        }
        // golems, wolves and the like: only those who are with whom it fights
        return prey == m || this.target instanceof Enemy && e instanceof Enemy && !(e instanceof Creeper) && prey != null;
    }

    List<LivingEntity> foes(AABB box) {
        return this.level.getEntitiesOfClass(LivingEntity.class, box, this::foe);
    }

    /** All within a circle on the floor. @param up how high it reaches */
    List<LivingEntity> around(Vec3 at, double r, double up) {
        List<LivingEntity> all = this.foes(new AABB(at.x - r - 1, at.y - 1.5, at.z - r - 1, at.x + r + 1, at.y + up, at.z + r + 1));
        all.removeIf(e -> e.position().subtract(at).horizontalDistance() - e.getBbWidth() / 2 > r);
        return all;
    }

    /** All before it. @param half half of the angle */
    List<LivingEntity> before(double reach, double half) {
        Vec3 from = this.mob.position();
        double r = reach + this.mob.getBbWidth() / 2;
        List<LivingEntity> all = this.around(from, r, this.mob.getBbHeight() + 1.5);
        all.removeIf(e -> {
            Vec3 to = e.position().subtract(from).horizontal();
            double d = to.length();
            return d > 0.7 + e.getBbWidth() / 2 && Math.toDegrees(Math.acos(Math.clamp(to.scale(1 / d).dot(this.dir), -1.0, 1.0))) > half + 3 || !this.mob.hasLineOfSight(e);
        });
        return all;
    }

    /** All in a straight strip. */
    List<LivingEntity> along(Vec3 from, Vec3 way, double length, double half) {
        List<LivingEntity> all = this.foes(new AABB(from, from.add(way.scale(length))).inflate(half + 1, 2, half + 1));
        all.removeIf(e -> {
            Vec3 to = e.position().subtract(from);
            double on = to.x * way.x + to.z * way.z;
            return on < -0.3 || on > length + e.getBbWidth() / 2 || Math.abs(to.x * way.z - to.z * way.x) > half + e.getBbWidth() / 2;
        });
        return all;
    }

    // ---- what is done to them

    /** What one blow of this creature is worth. */
    float blow() {
        double own = this.mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? this.mob.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0;
        return (float) Math.max(own, this.kit.blow);
    }

    /** @param times how many of its normal blows it is worth @return whether it arrived: neither blocked nor avoided */
    boolean hit(LivingEntity e, double times) {
        return this.hit(e, times, this.mob.damageSources().mobAttack(this.mob));
    }

    boolean hit(LivingEntity e, double times, DamageSource how) {
        if (times <= 0) return false;
        // what has been announced is not lost because somebody else struck a moment before
        e.damageCooldownTime = Math.min(e.damageCooldownTime, 10);
        Brawl.firm = e;
        boolean hurt = e.hurtServer(this.level, how, (float) (this.blow() * Math.max(times, Math.min(2, times * Math.clamp(1 + (this.rank - 10) * 0.006, 1, 1.24))) * Config.STRENGTH.get()));
        Brawl.firm = null;
        if (hurt) this.landed++;
        if (hurt && e.isAlive()) this.trick.hurt.accept(this, e);
        return hurt;
    }

    /** Only once each while it goes on. */
    boolean once(LivingEntity e, double times) {
        return this.struck.add(e) && this.hit(e, times);
    }

    void effect(LivingEntity e, Holder<MobEffect> what, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(this.kit.other.wound().apply(what), ticks, amplifier), this.mob);
    }

    /** Sets on fire, or what is fire for this one. */
    void burn(LivingEntity e, float seconds) {
        this.kit.other.burn().accept(e, seconds);
    }

    /** Away from it, but never into an abyss or into lava. */
    void shove(LivingEntity e, double push, double up) {
        this.shove(e, e.position().subtract(this.mob.position()), push, up);
    }

    void shove(LivingEntity e, Vec3 way, double push, double up) {
        double left = 1 - Math.min(0.9, e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) * (e instanceof Player ? 0.7 : 1);
        Vec3 flat = way.horizontal();
        flat = flat.lengthSqr() < 1.0E-4 ? this.dir : flat.normalize();
        double far = 1.5 + push * (2.2 + up * 9), room = room(this.level, e, flat, far);
        if (room < far) {
            push *= Math.max(0, room - 1) / far;
            up *= room < 1 ? 0 : 0.6;
        }
        Vec3 now = e.getDeltaMovement();
        e.setDeltaMovement(now.x * 0.3 + flat.x * push * left, Math.max(now.y, up * left), now.z * 0.3 + flat.z * push * left);
        e.syncVelocity = true;
    }

    /** How many blocks one can go from here in this direction and still find ground that does no harm. */
    static double room(ServerLevel level, LivingEntity e, Vec3 way, double far) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double y = e.getY();
        for (double k = 0.5; k <= far; k += 0.5) {
            double x = e.getX() + way.x * k, z = e.getZ() + way.z * k;
            if (!level.isLoaded(p.set(x, y, z))) return k - 0.5;
            // a wall stops whoever flies there
            if (blocks(level, p.set(x, y + 0.3, z)) && blocks(level, p.set(x, y + 1.3, z))) return far;
            boolean ground = false;
            for (int d = 1; d >= -4; d--) {
                BlockState s = level.getBlockState(p.set(x, y + d, z));
                if (s.getFluidState().is(FluidTags.LAVA) || harms(s)) return k - 0.5;
                if (!s.getFluidState().isEmpty() || !s.getCollisionShape(level, p).isEmpty() && d <= 0) {
                    ground = true;
                    break;
                }
            }
            if (!ground) return k - 0.5;
        }
        return far;
    }

    private static boolean blocks(ServerLevel level, BlockPos p) {
        return !level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    static boolean harms(BlockState s) {
        return s.is(net.minecraft.tags.BlockTags.FIRE) || s.is(net.minecraft.tags.BlockTags.CAMPFIRES) || s.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK) || s.is(net.minecraft.world.level.block.Blocks.CACTUS)
                || s.is(net.minecraft.world.level.block.Blocks.WITHER_ROSE) || s.is(net.minecraft.world.level.block.Blocks.POWDER_SNOW) || s.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH);
    }

    // ---- what is seen and heard

    Theme theme() {
        return this.kit.theme;
    }

    /** A warning on the floor, for as long as there is until it happens. */
    void circle(Vec3 at, double r) {
        this.circle(at, r, this.left());
    }

    void circle(Vec3 at, double r, int ticks) {
        Payloads.fx(this.level, FxKind.TELL_CIRCLE, this.theme(), at, (float) r, ticks);
    }

    void cone(double reach, double half) {
        Payloads.fx(this.level, FxKind.TELL_CONE, this.theme(), this.mob.position(), this.dir, (float) (reach + this.mob.getBbWidth() / 2), (float) half, this.left(), -1);
    }

    void lane(double length, double half) {
        Payloads.fx(this.level, FxKind.TELL_LANE, this.theme(), this.mob.position(), this.dir, (float) length, (float) half, this.left(), -1);
    }

    void fx(FxKind kind, Vec3 at, double scale, int life) {
        Payloads.fx(this.level, kind, this.theme(), at, (float) scale, life);
    }

    /** The trail of a blow. @param way 0 left to right, 1 right to left, 2 from above */
    void slash(double reach, int way) {
        Payloads.fx(this.level, FxKind.SLASH, this.theme(), this.mob.position().add(0, this.mob.getBbHeight() * 0.55, 0), this.dir, (float) reach, way, 9, -1);
    }

    void puff(ParticleOptions what, Vec3 at, int n, double spread, double speed) {
        this.level.sendParticles(this.kit.other.air().apply(what), at.x, at.y, at.z, n, spread, spread, spread, speed);
    }

    /** Around its own body. */
    void aura(ParticleOptions what, int n, double speed) {
        double w = this.mob.getBbWidth() * 0.4, h = this.mob.getBbHeight();
        this.level.sendParticles(this.kit.other.air().apply(what), this.mob.getX(), this.mob.getY() + h * 0.55, this.mob.getZ(), n, w, h * 0.25, w, speed);
    }

    /** From one point to another. */
    void line(ParticleOptions what, Vec3 from, Vec3 to, double step) {
        Vec3 way = to.subtract(from);
        int n = (int) Math.ceil(way.length() / step);
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.add(way.scale(i / (double) Math.max(1, n)));
            this.level.sendParticles(this.kit.other.air().apply(what), p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    void ring(ParticleOptions what, Vec3 at, double r, int n) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            this.level.sendParticles(this.kit.other.air().apply(what), at.x + Math.cos(a) * r, at.y + 0.15, at.z + Math.sin(a) * r, 1, 0.05, 0.05, 0.05, 0);
        }
    }

    /** What the ground is made of flies up. */
    void dust(Vec3 at, int n, double spread) {
        BlockPos p = BlockPos.containing(at.x, at.y - 0.3, at.z);
        BlockState s = this.level.getBlockState(p);
        if (s.isAir() || !s.getFluidState().isEmpty()) return;
        this.level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, s), at.x, at.y + 0.15, at.z, n, spread, 0.1, spread, 0.12);
    }

    void sound(SoundEvent what, double volume, double pitch) {
        this.level.playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), this.kit.other.voice().apply(what), this.mob.getSoundSource(), (float) volume, (float) (pitch * Voices.depth(this.mob)));
    }

    /** All that is near it and on its side. */
    List<Mob> pack(double r) {
        List<Mob> all = new ArrayList<>(this.level.getEntitiesOfClass(Mob.class, this.mob.getBoundingBox().inflate(r, 5, r), m -> m != this.mob && m.isAlive() && m.getClass() == this.mob.getClass() && m.getTarget() == this.target));
        all.removeIf(m -> Allies.owner(m) != Allies.owner(this.mob));
        return all;
    }
}
