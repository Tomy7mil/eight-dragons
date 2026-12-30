package dragongrimoires.entity;

import dragongrimoires.ModContent;
import dragongrimoires.School;
import dragongrimoires.item.MageBonus;
import dragongrimoires.network.FxKind;
import dragongrimoires.spell.How;
import dragongrimoires.spell.Magic;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Everything a spell leaves in the world: projectiles, the meteor and the blizzard area. */
public class SpellEntity extends Projectile {
    public enum Kind {
        LANCE(School.FIRE, 60), SHARD(School.ICE, 40), ORB(School.LIGHTNING, 130), METEOR(School.FIRE, 80), BLIZZARD(School.ICE, 170),
        BLADE(School.WATER, 24), WAVE(School.WATER, 28), MAELSTROM(School.WATER, 136),
        LEAF(School.PLANT, 44), BLOOM(School.PLANT, 170), DEVOURER(School.PLANT, 160),
        BOULDER(School.EARTH, 70), COLOSSUS(School.EARTH, 170),
        FEATHER(School.WIND, 34), UPDRAFT(School.WIND, 56), ROC(School.WIND, 190),
        // the greater spells: see SpellActs
        WHEEL(School.FIRE, 64), SPEAR(School.ICE, 44), STORM(School.LIGHTNING, 240), RAIN(School.WATER, 260), TENTACLES(School.WATER, 176), SPORES(School.PLANT, 180), PETALS(School.PLANT, 180),
        CRYSTALS(School.EARTH, 150), SANDSTORM(School.EARTH, 200), CRESCENT(School.WIND, 26), TORNADO(School.WIND, 120), MISSILE(School.ARCANE, 70), SWORD(School.ARCANE, 300), HOLE(School.ARCANE, 126), SPIRIT(School.ARCANE, 54);

        public final School school;
        public final int life;

        Kind(School school, int life) {
            this.school = school;
            this.life = life;
        }

        boolean greater() {
            return this.ordinal() >= WHEEL.ordinal();
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.FLOAT);

    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> TURN = SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> AREA = SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.FLOAT);
    /** the creature the devourer wants to bite, or 0 */
    private static final EntityDataAccessor<Integer> PREY = SynchedEntityData.defineId(SpellEntity.class, EntityDataSerializers.INT);

    /** client: last positions, newest first, for the trail */
    public final Deque<Vec3> trail = new ArrayDeque<>();
    /** when the serpent of the maelstrom comes out and when it falls */
    public static final int SERPENT_START = 56, SERPENT_FALL = 112;

    /** when the devourer opens its jaws to bite; it reaches the prey BITE_TIME later. The last bite swallows everything around it. */
    public static final int[] BITES = {32, 60, 88, 118};
    public static final int BITE_TIME = 12;

    /** when the colossus lifts its fists: right, left, and both; they reach the ground SMASH_TIME later */
    public static final int[] SMASHES = {30, 60, 90, 124};
    public static final int SMASH_TIME = 14;

    /** when the column of air drops those who are up in it, and when they reach the ground */
    public static final int DROP = 32, CRASH = 38;

    /** when the great bird starts to dive; it reaches the prey half a DIVE_TIME later. With the last one a tornado starts. */
    public static final int[] DIVES = {28, 58, 88, 120};
    public static final int DIVE_TIME = 26, STORM = DIVES[3] + DIVE_TIME / 2;
    private Vec3 lastPrey;

    final Set<LivingEntity> already = new HashSet<>();
    /** how the spell that made it was cast */
    private How how = How.PLAIN;
    float damage;
    Vec3 target;
    private boolean returning;

    public SpellEntity(EntityType<? extends SpellEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static SpellEntity create(LivingEntity caster, Kind kind, Vec3 at, float damage, float size) {
        SpellEntity entity = new SpellEntity(ModContent.SPELL_ENTITY.get(), caster.level());
        entity.setOwner(caster);
        entity.setPos(at);
        entity.damage = damage;
        entity.entityData.set(KIND, kind.ordinal());
        entity.entityData.set(SIZE, size);
        entity.how = Magic.how();
        entity.entityData.set(AREA, entity.how.area());
        // the others follow a script of fixed length
        entity.entityData.set(LIFE, stays(kind) ? MageBonus.lasting(caster, kind.school, kind.life) : kind.life);
        return entity;
    }

    private static boolean stays(Kind kind) {
        return kind == Kind.ORB || kind == Kind.BLIZZARD || kind == Kind.BLOOM || kind.greater() && kind.life > 100;
    }

    public static void shoot(LivingEntity caster, Kind kind, Vec3 direction, float speed, float damage, float size) {
        SpellEntity entity = create(caster, kind, Magic.hand(caster), damage, size);
        direction = direction.yRot((float) Math.toRadians(-(Magic.yaw(caster) - caster.getYRot()) * 0.3));
        // the hand is beside the eyes: correct the path so it crosses the centre of the view 25 blocks away
        Vec3 aim = caster.getEyePosition().add(direction.scale(25)).subtract(entity.position()).normalize();
        entity.setDeltaMovement(aim.scale(speed));
        entity.updateRotation();
        caster.level().addFreshEntity(entity);
    }

    public Kind kind() {
        return Kind.values()[this.entityData.get(KIND)];
    }

    public float size() {
        return this.entityData.get(SIZE);
    }

    /** how much bigger than usual everything about it is */
    public float area() {
        return this.entityData.get(AREA);
    }

    public int life() {
        return this.entityData.get(LIFE);
    }

    public Entity prey() {
        int id = this.entityData.get(PREY);
        return id == 0 ? null : this.level().getEntity(id);
    }

    void setPrey(Entity prey) {
        this.entityData.set(PREY, prey == null ? 0 : prey.getId());
    }

    /** which of the swords it is */
    public int turn() {
        return this.entityData.get(TURN);
    }

    public void setTurn(int turn) {
        this.entityData.set(TURN, turn);
    }

    /** where a sword is while it waits, around its owner */
    public Vec3 orbit(Vec3 owner, float age) {
        double a = age * 0.09 + this.turn() * Math.PI * 2 / 7;
        return owner.add(Math.cos(a) * 1.7, 1.5 + Math.sin(age * 0.11 + this.turn() * 1.3) * 0.18, Math.sin(a) * 1.7);
    }

    public void setTarget(Vec3 target) {
        this.target = target;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(SIZE, 1F);
        builder.define(AREA, 1F);
        builder.define(TURN, 0);
        builder.define(PREY, 0);
        builder.define(LIFE, 0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return this.getOwner() instanceof LivingEntity caster && Magic.canHit(caster, entity);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) this.act();
        else Magic.as(this.how, this::act);
    }

    private void act() {
        Kind kind = this.kind();
        if (this.level().isClientSide()) {
            this.trail.addFirst(this.position());
            while (this.trail.size() > 14) this.trail.removeLast();
        }
        if (kind.greater()) {
            SpellActs.move(this);
            if (!(this.level() instanceof ServerLevel level)) return;
            if (this.tickCount > this.life() || !(this.getOwner() instanceof LivingEntity caster) || !caster.isAlive() || caster.level() != level) this.discard();
            else SpellActs.act(this, level, caster);
            return;
        }
        if (kind != Kind.BLIZZARD && kind != Kind.MAELSTROM && kind != Kind.BLOOM && kind != Kind.DEVOURER && kind != Kind.COLOSSUS && kind != Kind.UPDRAFT && kind != Kind.ROC) {
            if (kind == Kind.LEAF && this.level() instanceof ServerLevel level && !this.fly(level)) return;
            Vec3 motion = this.getDeltaMovement();
            if (this.level() instanceof ServerLevel level) {
                if (kind == Kind.FEATHER) motion = this.bend(motion);
                if (kind == Kind.BLADE) this.slice(level);
                if (kind == Kind.WAVE) this.sweep(level, motion);
                HitResult hit = kind == Kind.WAVE || kind == Kind.LEAF ? null : kind == Kind.BLADE ? level.clip(new ClipContext(this.position(), this.position().add(motion), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)) : kind == Kind.METEOR ? null : ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
                if (hit != null && hit.getType() != HitResult.Type.MISS && (kind != Kind.ORB || hit.getType() == HitResult.Type.BLOCK)) {
                    this.setPos(hit.getLocation());
                    this.impact(level, hit instanceof EntityHitResult e ? (LivingEntity) e.getEntity() : null);
                    return;
                }
                if (kind == Kind.METEOR && this.target != null && this.position().distanceTo(this.target) <= motion.length()) {
                    this.setPos(this.target);
                    this.impact(level, null);
                    return;
                }
            }
            this.setPos(this.position().add(motion));
            if (kind == Kind.BOULDER) this.setDeltaMovement(motion.x, motion.y - 0.03, motion.z);
            this.updateRotation();
        }
        if (this.level() instanceof ServerLevel level) {
            if (this.tickCount > this.life() || !(this.getOwner() instanceof LivingEntity caster) || !caster.isAlive()) {
                if (kind == Kind.ORB) this.impact(level, null);
                // those that follow a script of fixed length last longer by doing it again
                if (this.how.duration() > 1 && !stays(kind) && kind.life > 100 && this.getOwner() instanceof LivingEntity caster && caster.isAlive())
                    Magic.as(new How(this.how.area(), 1, this.how.leech(), 0, 1), () -> {
                        SpellEntity again = create(caster, kind, this.position(), this.damage, this.size());
                        again.setYRot(this.getYRot());
                        level.addFreshEntity(again);
                    });
                this.discard();
            } else if (kind == Kind.ORB && this.tickCount % 8 == 0) this.zap(level, caster);
            else if (kind == Kind.MAELSTROM) this.drag(level, caster);
            else if (kind == Kind.BLOOM) this.bloom(level, caster);
            else if (kind == Kind.DEVOURER) this.devour(level, caster);
            else if (kind == Kind.COLOSSUS) this.smash(level, caster);
            else if (kind == Kind.UPDRAFT) this.raise(level, caster);
            else if (kind == Kind.ROC) this.hunt(level, caster);
            else if (kind == Kind.BLIZZARD && this.tickCount > 10 && this.tickCount % 10 == 0) this.freezeArea(level, caster);
        }
    }

    private void slice(ServerLevel level) {
        if (!(this.getOwner() instanceof LivingEntity caster)) return;
        for (LivingEntity e : Magic.targets(caster, this.position().add(this.getDeltaMovement().scale(0.5)), 1.3)) {
            if (!this.already.add(e)) continue;
            Magic.hurt(caster, this, e, School.WATER, this.damage);
            Magic.soak(caster, e, 100);
            Magic.fx(level, FxKind.IMPACT, School.WATER, e.getBoundingBox().getCenter(), Vec3.ZERO, 0.8F, 10, 0);
        }
    }

    /** The wave follows the ground and carries along whoever it catches. */
    private void sweep(ServerLevel level, Vec3 motion) {
        if (!(this.getOwner() instanceof LivingEntity caster)) return;
        Vec3 at = this.position(), forward = motion.normalize(), side = new Vec3(-forward.z, 0, forward.x);
        double floor = Magic.ground(level, at.add(motion).add(0, 1.6, 0)).y;
        if (Math.abs(floor - at.y) < 3) this.setPos(at.x, at.y + (floor - at.y) * 0.5, at.z);
        for (LivingEntity e : Magic.targets(caster, at.add(0, 1.2, 0), 6)) {
            Vec3 to = e.position().subtract(at);
            double along = to.dot(forward);
            if (Math.abs(to.dot(side)) > 4.8 * this.area() + e.getBbWidth() / 2 || along < -1.6 || along > 1.8 + e.getBbWidth() / 2 || to.y > 3.4) continue;
            if (this.already.add(e)) {
                Magic.hurt(caster, this, e, School.WATER, this.damage);
                Magic.soak(caster, e, 160);
            }
            double weight = e.getBbWidth() > 3.5 ? 0.25 : 1;
            e.setDeltaMovement(motion.x * 1.15 * weight, 0.16 * weight, motion.z * 1.15 * weight);
            e.syncVelocity = true;
        }
        if (this.tickCount % 6 == 0) Magic.sound(level, at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.2F, 0.5F);
    }

    private void drag(ServerLevel level, LivingEntity caster) {
        Vec3 c = this.position();
        if (this.tickCount < 100) for (LivingEntity e : Magic.targets(caster, c.add(0, 1, 0), this.size() + 1)) {
            Vec3 in = c.subtract(e.position()).multiply(1, 0, 1);
            double r = Math.max(in.length(), 0.5), weight = e.getBbWidth() > 3.5 ? 0.3 : 1;
            Vec3 way = in.scale(1 / r);
            // around and towards the centre
            e.setDeltaMovement(e.getDeltaMovement().multiply(0.6, 1, 0.6).add(way.scale(0.13 * weight)).add(-way.z * 0.11 * weight, 0, way.x * 0.11 * weight));
            e.syncVelocity = true;
            if (this.tickCount % 12 == 0) {
                Magic.hurt(caster, this, e, School.WATER, this.damage);
                Magic.soak(caster, e, 140);
            }
        }
        if (this.tickCount % 14 == 0) Magic.sound(level, c, SoundEvents.PLAYER_SPLASH, 1.5F, 0.5F);
        if (this.tickCount == SERPENT_START) Magic.sound(level, c, SoundEvents.ELDER_GUARDIAN_CURSE, 1.6F, 0.7F);
        if (this.tickCount != SERPENT_FALL) return;
        for (LivingEntity e : Magic.targets(caster, c.add(0, 1, 0), 6.5)) {
            Magic.hurt(caster, this, e, School.WATER, this.damage * 7);
            Vec3 away = e.position().subtract(c).normalize();
            e.push(away.x * 0.6, 0.75, away.z * 0.6);
            e.syncVelocity = true;
        }
        Magic.fx(level, FxKind.IMPACT, School.WATER, c.add(0, 0.8, 0), Vec3.ZERO, 5, 22, 0);
        Magic.fx(level, FxKind.SHOCKWAVE, School.WATER, c, Vec3.ZERO, 8, 20, 0);
        Magic.sound(level, c, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 4F, 0.4F);
        Magic.sound(level, c, SoundEvents.GENERIC_EXPLODE.value(), 1.5F, 0.6F);
    }

    /** Out, and back to the hand of its owner. @return false once it is gone */
    private boolean fly(ServerLevel level) {
        if (!(this.getOwner() instanceof LivingEntity caster) || !caster.isAlive()) return true;
        Vec3 at = this.position(), motion = this.getDeltaMovement();
        if (!this.returning && (this.tickCount > 13 || level.clip(new ClipContext(at, at.add(motion), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS)) {
            this.returning = true;
            this.already.clear();
        }
        if (this.returning) {
            Vec3 home = caster.getEyePosition().add(0, -0.4, 0).subtract(at);
            if (home.length() < 1.6) {
                Magic.sound(level, at, SoundEvents.CAVE_VINES_PICK_BERRIES, 0.6F, 1.4F);
                this.discard();
                return false;
            }
            this.setDeltaMovement(motion.scale(0.72).add(home.normalize().scale(0.48)));
        }
        for (LivingEntity e : Magic.targets(caster, at.add(this.getDeltaMovement().scale(0.5)), 1.2)) {
            if (!this.already.add(e)) continue;
            Magic.hurt(caster, this, e, School.PLANT, this.damage);
            e.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 60, 0), caster);
            Magic.fx(level, FxKind.IMPACT, School.PLANT, e.getBoundingBox().getCenter(), Vec3.ZERO, 0.6F, 10, 0);
        }
        return true;
    }

    /** Heals the friends of the caster and tangles everybody else. */
    private void bloom(ServerLevel level, LivingEntity caster) {
        if (this.tickCount < 12 || this.tickCount % 20 != 0 || this.tickCount > this.life() - 10) return;
        Vec3 c = this.position();
        for (LivingEntity e : Magic.friends(caster, c, this.size())) {
            if (e.getHealth() < e.getMaxHealth()) Magic.fx(level, FxKind.DRAIN, School.PLANT, c.add(0, 0.6, 0), Vec3.ZERO, 0.6F, 14, e.getId());
            e.heal(this.damage);
        }
        for (LivingEntity e : Magic.targets(caster, c, this.size())) {
            Magic.hurt(caster, this, e, School.PLANT, this.damage);
            Magic.root(caster, e, 50);
        }
        Magic.sound(level, c, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.2F);
    }

    private void devour(ServerLevel level, LivingEntity caster) {
        Vec3 c = this.position();
        List<LivingEntity> near = Magic.targets(caster, c.add(0, 1, 0), this.size() + 0.5);
        for (LivingEntity e : near) {       // the tentacles hold and pull
            double weight = e.getBbWidth() > 3.5 ? 0.2 : 1;
            Vec3 in = c.subtract(e.position()).multiply(1, 0, 1);
            if (in.length() > 2 && this.tickCount > 14) {
                e.setDeltaMovement(e.getDeltaMovement().add(in.normalize().scale(0.05 * weight)));
                e.syncVelocity = true;
            }
            if (this.tickCount % 20 == 10 && this.tickCount < 125) {
                Magic.hurt(caster, this, e, School.PLANT, this.damage);
                Magic.root(caster, e, 60);
            }
        }
        if (this.tickCount == 4) Magic.sound(level, c, SoundEvents.RAVAGER_ROAR, 2F, 0.6F);
        for (int i = 0; i < BITES.length; i++) {
            boolean last = i == BITES.length - 1;
            if (this.tickCount == BITES[i]) {
                LivingEntity prey = near.stream().max(java.util.Comparator.comparingDouble(LivingEntity::getHealth)).orElse(null);
                this.entityData.set(PREY, last || prey == null ? 0 : prey.getId());
                Magic.sound(level, c, SoundEvents.RAVAGER_ATTACK, 1.6F, 0.6F);
            }
            if (this.tickCount != BITES[i] + BITE_TIME) continue;
            if (last) {
                for (LivingEntity e : Magic.targets(caster, c.add(0, 1, 0), 6)) {
                    if (Magic.hurt(caster, this, e, School.PLANT, this.damage * 9)) caster.heal(2);
                    Vec3 away = e.position().subtract(c).normalize();
                    e.push(away.x * 0.5, 0.7, away.z * 0.5);
                    e.syncVelocity = true;
                }
                Magic.fx(level, FxKind.IMPACT, School.PLANT, c.add(0, 0.8, 0), Vec3.ZERO, 5, 22, 0);
                Magic.fx(level, FxKind.SHOCKWAVE, School.PLANT, c, Vec3.ZERO, 7.5F, 20, 0);
                Magic.sound(level, c, SoundEvents.GENERIC_EXPLODE.value(), 2F, 0.6F);
            } else if (this.prey() instanceof LivingEntity prey && prey.isAlive()) {
                Vec3 at = prey.getBoundingBox().getCenter();
                for (LivingEntity e : Magic.targets(caster, at, 2)) if (Magic.hurt(caster, this, e, School.PLANT, this.damage * (e == prey ? 5.5F : 3))) caster.heal(1);
                Magic.fx(level, FxKind.IMPACT, School.PLANT, at, Vec3.ZERO, 1.5F, 12, 0);
            }
            Magic.sound(level, c, SoundEvents.EVOKER_FANGS_ATTACK, 2F, 0.6F);
        }
    }

    /** Its fists look for the strongest one around; the last time both fall in the middle. */
    private void smash(ServerLevel level, LivingEntity caster) {
        Vec3 c = this.position();
        if (this.tickCount % 10 == 0 && this.tickCount < 26)
            for (LivingEntity e : Magic.targets(caster, c.add(0, 1, 0), 4)) {
                Magic.hurt(caster, this, e, School.EARTH, this.damage * 0.3F);
                Vec3 away = e.position().subtract(c).multiply(1, 0, 1).normalize();
                e.push(away.x * 0.5, 0.3, away.z * 0.5);
                e.syncVelocity = true;
            }
        for (int i = 0; i < SMASHES.length; i++) {
            boolean last = i == SMASHES.length - 1;
            if (this.tickCount == SMASHES[i]) {
                LivingEntity prey = last ? null : Magic.targets(caster, c.add(0, 1, 0), this.size()).stream().max(java.util.Comparator.comparingDouble(LivingEntity::getHealth)).orElse(null);
                this.entityData.set(PREY, prey == null ? 0 : prey.getId());
                Magic.sound(level, c, SoundEvents.WARDEN_DIG, 2F, 0.6F);
            }
            if (this.tickCount != SMASHES[i] + SMASH_TIME) continue;
            Vec3 at = this.prey() instanceof LivingEntity prey && prey.isAlive() && prey.distanceToSqr(c) < 90 ? Magic.ground(level, prey.position().add(0, 0.5, 0))
                    : c.add(Vec3.directionFromRotation(0, this.getYRot()).scale(last ? 2.8 : 3.4));
            for (LivingEntity e : Magic.targets(caster, at.add(0, 0.8, 0), last ? 7.5 : 3.8)) {
                Magic.hurt(caster, this, e, School.EARTH, this.damage * (last ? 1.7F : 1));
                Magic.fracture(caster, e, 200);
                Magic.lift(e, last ? 0.85 : 0.5);
            }
            Magic.fx(level, FxKind.IMPACT, School.EARTH, at.add(0, 0.5, 0), Vec3.ZERO, last ? 5 : 2.4F, last ? 24 : 16, 0);
            Magic.fx(level, FxKind.SHOCKWAVE, School.EARTH, at, Vec3.ZERO, last ? 8 : 4, last ? 22 : 14, 0);
            Magic.sound(level, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 3F, last ? 0.5F : 0.7F);
            if (last) for (int k = 0; k < 10; k++) {
                double a = k * Math.PI / 5;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), foot = Magic.ground(level, at.add(out.scale(5.5)).add(0, 2, 0));
                Magic.fx(level, FxKind.FANG, School.EARTH, foot, out.scale(0.55).add(0, 1, 0), 2.4F, 30, k);
            }
        }
    }

    /** The feathers turn a little towards whoever is in front of them. */
    private Vec3 bend(Vec3 motion) {
        if (this.tickCount < 3 || !(this.getOwner() instanceof LivingEntity caster)) return motion;
        Vec3 ahead = motion.normalize(), best = null;
        double closest = 0.8;
        for (LivingEntity e : Magic.targets(caster, this.position().add(ahead.scale(5)), 5.5)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(this.position()).normalize();
            if (to.dot(ahead) > closest) {
                closest = to.dot(ahead);
                best = to;
            }
        }
        if (best == null) return motion;
        Vec3 bent = ahead.lerp(best, 0.28).normalize().scale(motion.length());
        this.setDeltaMovement(bent);
        return bent;
    }

    /** Everybody goes up turning around the middle, waits for a moment in the sky, and falls like a stone. */
    private void raise(ServerLevel level, LivingEntity caster) {
        Vec3 c = this.position();
        if (this.tickCount < DROP) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(this.size() * this.area(), 1, this.size() * this.area()).expandTowards(0, 9, 0), e -> Magic.canHit(caster, e))) {
                Vec3 out = e.position().subtract(c).multiply(1, 0, 1);
                if (out.length() > this.size() * this.area()) continue;
                if (this.already.add(e)) Magic.adrift(caster, e, 160);
                double heavy = e.getBbWidth() > 3.5F ? 0.3 : 1, high = e.getY() - c.y;
                Vec3 round = new Vec3(-out.z, 0, out.x).scale(0.13).subtract(out.scale(0.07));
                e.setDeltaMovement(round.x * heavy, (high < 6.5 ? 0.42 : 0.05) * heavy, round.z * heavy);
                e.resetFallDistance();
                e.syncVelocity = true;
            }
            if (this.tickCount % 9 == 2) Magic.sound(level, c, SoundEvents.BREEZE_WHIRL, 1.2F, 0.7F + this.tickCount * 0.02F);
            return;
        }
        for (LivingEntity e : this.already) {
            if (!e.isAlive() || this.tickCount > CRASH) continue;
            e.setDeltaMovement(0, -1.7, 0);
            e.resetFallDistance();
            e.syncVelocity = true;
            if (this.tickCount == CRASH) Magic.hurt(caster, this, e, School.WIND, this.damage);
        }
        if (this.tickCount == DROP) Magic.sound(level, c, SoundEvents.WIND_CHARGE_THROW.value(), 1.5F, 0.5F);
        if (this.tickCount == CRASH) {
            Magic.fx(level, FxKind.DOWNBURST, School.WIND, c, Vec3.ZERO, this.size() + 1, 18, 0);
            Magic.sound(level, c, SoundEvents.MACE_SMASH_GROUND_HEAVY, 2F, 0.9F);
        }
    }

    /** Where the great bird is: it goes around over the place, and dives on its prey and up again. */
    public Vec3 bird(float age, float partial) {
        double turn = age * 0.105 + this.getId(), in = Math.min(1, age / 24), out = Math.max(0, age - this.life() + 34) / 34;
        Vec3 at = this.position().add(Math.cos(turn) * this.size() * (1 + (1 - in) * 1.5 + out * 2), 10 + Math.sin(age * 0.13) * 0.8 + (1 - in) * (1 - in) * 22 + out * out * 26, Math.sin(turn) * this.size() * (1 + (1 - in) * 1.5 + out * 2));
        for (int i = 0; i < DIVES.length; i++) {
            float t = (age - DIVES[i]) / DIVE_TIME;
            if (t <= 0 || t >= 1) continue;
            Vec3 goal = this.position().add(0, 1.8, 0);
            if (i < DIVES.length - 1) {
                Entity prey = this.prey();
                if (prey != null) this.lastPrey = prey.getPosition(partial).add(0, prey.getBbHeight() * 0.5 + 0.7, 0);
                if (this.lastPrey != null) goal = this.lastPrey;
            }
            return at.lerp(goal, Math.pow(Math.sin(t * Math.PI), 1.5));
        }
        return at;
    }

    private void hunt(ServerLevel level, LivingEntity caster) {
        Vec3 c = this.position();
        for (int i = 0; i < DIVES.length; i++) {
            boolean last = i == DIVES.length - 1;
            if (this.tickCount == DIVES[i]) {
                LivingEntity prey = last ? null : Magic.targets(caster, c.add(0, 1, 0), this.size()).stream().max(java.util.Comparator.comparingDouble(LivingEntity::getHealth)).orElse(null);
                this.entityData.set(PREY, prey == null ? 0 : prey.getId());
                this.lastPrey = null;
                Magic.sound(level, c.add(0, 6, 0), SoundEvents.PHANTOM_SWOOP, 3F, 0.5F);
            }
            if (this.tickCount != DIVES[i] + DIVE_TIME / 2) continue;
            Vec3 at = this.prey() instanceof LivingEntity prey && prey.isAlive() ? prey.position() : c;
            for (LivingEntity e : Magic.targets(caster, at.add(0, 0.8, 0), last ? 6.5 : 3.6)) {
                Magic.hurt(caster, this, e, School.WIND, this.damage * (last ? 1.5F : 1));
                Magic.adrift(caster, e, 200);
                Magic.lift(e, last ? 0.9 : 0.55);
            }
            Magic.fx(level, FxKind.IMPACT, School.WIND, at.add(0, 0.8, 0), Vec3.ZERO, last ? 4.5F : 2.4F, last ? 22 : 14, 0);
            Magic.fx(level, FxKind.SHOCKWAVE, School.WIND, at, Vec3.ZERO, last ? 8 : 4.5F, last ? 20 : 13, 0);
            Magic.sound(level, at, SoundEvents.WIND_CHARGE_BURST.value(), 3F, last ? 0.5F : 0.8F);
        }
        int storm = this.tickCount - STORM;
        if (storm < 4 || storm > 44) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(7 * this.area(), 1, 7 * this.area()).expandTowards(0, 11, 0), e -> Magic.canHit(caster, e))) {
            Vec3 out = e.position().subtract(c).multiply(1, 0, 1), away = out.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : out.normalize();
            double heavy = e.getBbWidth() > 3.5F ? 0.25 : 1;
            if (storm == 44) e.setDeltaMovement(away.x * 1.2 * heavy, 0.7 * heavy, away.z * 1.2 * heavy);
            else {
                Vec3 pull = new Vec3(-away.z, 0, away.x).scale(0.5).add(away.scale(Math.clamp((2.6 - out.length()) * 0.15, -0.3, 0.3))).add(0, e.getY() - c.y < 6 ? 0.2 : -0.05, 0);
                e.setDeltaMovement(e.getDeltaMovement().lerp(pull, 0.5 * heavy));
            }
            e.resetFallDistance();
            e.syncVelocity = true;
            if (storm % 10 == 0) Magic.hurt(caster, this, e, School.WIND, this.damage * 0.28F);
        }
        if (storm % 10 == 4) Magic.sound(level, c, SoundEvents.BREEZE_WHIRL, 3F, 0.5F);
    }

    private void zap(ServerLevel level, LivingEntity caster) {
        List<LivingEntity> near = Magic.targets(caster, this.position(), 6);
        for (LivingEntity e : near.subList(0, Math.min(3, near.size()))) {
            Vec3 to = e.getBoundingBox().getCenter();
            Magic.hurt(caster, this, e, School.LIGHTNING, this.damage);
            Magic.fx(level, FxKind.BOLT, School.LIGHTNING, this.position(), to, 0.06F, 7, 0);
            Magic.fx(level, FxKind.IMPACT, School.LIGHTNING, to, Vec3.ZERO, 0.6F, 7, 0);
        }
        if (!near.isEmpty()) Magic.sound(level, this.position(), SoundEvents.TRIDENT_THUNDER.value(), 0.35F, 2F);
    }

    private void freezeArea(ServerLevel level, LivingEntity caster) {
        for (LivingEntity e : Magic.targets(caster, this.position().add(0, 1, 0), this.size())) {
            Magic.hurt(caster, this, e, School.ICE, this.damage);
            Magic.chill(caster, e, 60);
            // whoever stays inside ends up frozen solid for a moment
            if (this.tickCount % 60 == 0) e.addEffect(new MobEffectInstance(com.iafenvoy.iceandfire.registry.IafMobEffects.FROZEN, 30, 0, false, false), caster);
        }
        Magic.sound(level, this.position(), SoundEvents.PLAYER_HURT_FREEZE, 0.5F, 0.5F);
    }

    private void impact(ServerLevel level, LivingEntity direct) {
        Kind kind = this.kind();
        Vec3 at = this.position();
        if (this.getOwner() instanceof LivingEntity caster) switch (kind) {
            case LANCE -> {
                if (direct != null) this.burn(caster, direct, this.damage);
                for (LivingEntity e : Magic.targets(caster, at, 2.2)) if (e != direct) this.burn(caster, e, this.damage * 0.5F);
                Magic.fx(level, FxKind.IMPACT, School.FIRE, at, Vec3.ZERO, 1.7F, 12, 0);
                Magic.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.6F, 1.6F);
            }
            case SHARD -> {
                if (direct != null) {
                    Magic.hurt(caster, this, direct, School.ICE, this.damage);
                    Magic.chill(caster, direct, 50);
                }
                Magic.fx(level, FxKind.IMPACT, School.ICE, at, Vec3.ZERO, 0.6F, 9, 0);
                Magic.sound(level, at, SoundEvents.GLASS.breakSound().orElseThrow().value(), 0.5F, 1.5F);
            }
            case ORB -> {
                for (LivingEntity e : Magic.targets(caster, at, 4)) Magic.hurt(caster, this, e, School.LIGHTNING, this.damage * 2);
                Magic.fx(level, FxKind.IMPACT, School.LIGHTNING, at, Vec3.ZERO, 3, 14, 0);
                Magic.fx(level, FxKind.SHOCKWAVE, School.LIGHTNING, at, Vec3.ZERO, 4, 12, 0);
                Magic.sound(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 1F, 1.4F);
            }
            case METEOR -> {
                for (LivingEntity e : Magic.targets(caster, at, 5.5)) {
                    double near = 1 - Math.sqrt(e.distanceToSqr(at)) / 9;
                    this.burn(caster, e, (float) (this.damage * Math.max(0.4, near)));
                    Vec3 away = e.position().subtract(at).normalize();
                    e.push(away.x * 0.9, 0.6, away.z * 0.9);
                    e.syncVelocity = true;
                }
                Magic.fx(level, FxKind.IMPACT, School.FIRE, at.add(0, 0.8, 0), Vec3.ZERO, 6, 22, 0);
                Magic.fx(level, FxKind.SHOCKWAVE, School.FIRE, at, Vec3.ZERO, 8, 20, 0);
                Magic.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 4F, 0.6F);
            }
            case BLADE -> {
                Magic.fx(level, FxKind.IMPACT, School.WATER, at, Vec3.ZERO, 0.9F, 10, 0);
                Magic.sound(level, at, SoundEvents.PLAYER_SPLASH, 0.6F, 1.4F);
            }
            case BOULDER -> {
                for (LivingEntity e : Magic.targets(caster, at, 2.6)) {
                    Magic.hurt(caster, this, e, School.EARTH, e == direct ? this.damage : this.damage * 0.5F);
                    Magic.fracture(caster, e, 100);
                    if (e == direct) Magic.lift(e, 0.3);
                }
                Magic.fx(level, FxKind.IMPACT, School.EARTH, at, Vec3.ZERO, 1.6F, 14, 0);
                Magic.sound(level, at, SoundEvents.MACE_SMASH_GROUND, 1F, 1F);
            }
            case FEATHER -> {
                if (direct != null) {
                    Magic.hurt(caster, this, direct, School.WIND, this.damage);
                    Magic.adrift(caster, direct, 60);
                }
                Magic.fx(level, FxKind.IMPACT, School.WIND, at, Vec3.ZERO, 0.45F, 8, 0);
            }
            default -> {
            }
        }
        this.discard();
    }

    private void burn(LivingEntity caster, LivingEntity target, float amount) {
        Magic.hurt(caster, this, target, School.FIRE, amount);
        Magic.ignite(caster, target, 100);
    }
}
