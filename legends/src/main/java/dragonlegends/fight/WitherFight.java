package dragonlegends.fight;

import dragonlegends.DragonLegends;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.phys.Vec3;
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

/** The wither: three heads that spit in turn, a charge that one sees coming, souls that rise from the floor, and an army of the burnt. */
final class WitherFight extends Legend {
    private final WitherBoss wither;
    private final List<WitherSkeleton> army = new ArrayList<>();
    private final Set<Integer> touched = new HashSet<>();
    private Vec3 way = Vec3.ZERO;

    WitherFight(WitherBoss wither) {
        super(wither, Theme.SOUL, 12);
        this.wither = wither;
        this.fill();
    }

    @Override
    protected double endurance() {
        return 2.9;
    }

    @Override
    @Nullable
    protected LivingEntity prey() {
        LivingEntity t = this.wither.getTarget();
        return t != null && this.canHit(t) ? t : this.players(48).stream().findFirst().orElse(null);
    }

    @Override
    protected boolean ready() {
        return this.wither.getInvulnerableTicks() <= 0;
    }

    @Override
    public boolean canHit(Entity entity) {
        return super.canHit(entity) && !entity.is(EntityTypeTags.WITHER_FRIENDS);
    }

    /**
     * It hangs over the floor, so low that a sword reaches it: the creature of the game wants to rise out of everybody's reach and be a matter for archers. Its place is set here,
     * for every speed that it is given it takes for a reason to climb.
     */
    @Override
    protected void always() {
        if (this.wither.getInvulnerableTicks() > 0 || !dragonlegends.Config.FIGHTS.get() || this.now == null && this.stun <= 0 && this.prey() == null) return;
        if (this.now != null && this.now.pose == Pose.DASH) return;
        this.hang(this.stun > 0 ? 0.1 : this.now != null ? 1.3 : this.phase == 1 ? 1.5 : 0.8);
        if (this.now != null) this.wither.setDeltaMovement(this.wither.getDeltaMovement().multiply(0.2, 0, 0.2));
    }

    private void hang(double over) {
        Vec3 at = this.wither.position(), floor = this.floor(at);
        // over a hole it stays where it is
        if (at.y - floor.y > 20) return;
        double step = Math.clamp((floor.y + over + 0.12 * Math.sin(this.wither.tickCount * 0.09) - at.y) * 0.25, -0.5, 0.35);
        this.wither.setDeltaMovement(this.wither.getDeltaMovement().multiply(1, 0, 1));
        this.wither.move(MoverType.SELF, new Vec3(0, step, 0));
    }

    @Override
    protected void still() {
        this.wither.setDeltaMovement(Vec3.ZERO);
    }

    private Missile spit(Vec3 from, Vec3 at, double speed, float power) {
        return this.shoot(Missile.Kind.SKULL, from, at, speed, power).skin(DragonLegends.ID + ":wither_skull");
    }

    private Vec3 head(int i) {
        Vec3 side = turn(this.forward(), 90).scale(i == 0 ? 0 : i == 1 ? 1.3 : -1.3);
        return this.wither.position().add(side).add(0, i == 0 ? 3 : 2.3, 0).add(this.forward().scale(0.8));
    }

    private void fill() {
        // one head after the other, and then all at once
        this.add("volley", Pose.VOLLEY, 58).range(5, 48).weight(14).rest(60).pause(16).lock(40).every(t -> {
            if (t < 12 || t > 40 || t % 5 != 2) return;
            LivingEntity prey = this.prey();
            if (prey == null) return;
            Vec3 from = this.head(t / 5 % 3);
            this.sound(from, SoundEvents.WITHER_SHOOT, 3, 0.9F);
            this.spit(from, prey.position().add(prey.getKnownMovement().multiply(7, 0, 7)).add(0, 0.7, 0), 1.15, 0.5F).scale(1.5F).blast(2.6, 0.55F * this.strength).onHit(this::wilt);
        }).at(46, () -> {
            this.sound(SoundEvents.WITHER_SHOOT, 4, 0.6F);
            for (int i = -2 - this.phase; i <= 2 + this.phase; i++) {
                Vec3 d = turn(this.forward(), i * 13), from = this.head(0);
                this.spit(from, from.add(d.scale(16)).add(0, -2.6, 0), 0.95, 0.5F).scale(1.3F).blast(2.2, 0.5F * this.strength).onHit(this::wilt);
            }
        });
        this.add("charge", Pose.DASH, 50).range(4, 26).weight(14).rest(130).pause(14).lock(14).at(1, () -> this.sound(SoundEvents.WITHER_AMBIENT, 5, 0.5F)).at(4, () -> {
            LivingEntity prey = this.prey();
            this.way = prey == null ? this.forward() : flat(prey.position().subtract(this.wither.position()));
            this.tellLane(this.floor(this.wither.position()), this.way, 24, 2, 16);
        }).at(20, () -> {
            this.touched.clear();
            this.sound(SoundEvents.WITHER_BREAK_BLOCK, 4, 0.6F);
        }).every(t -> {
            if (t < 4 || t > 36) return;
            this.face(this.wither.position().add(this.way.scale(10)), 30);
            Vec3 floor = this.floor(this.wither.position());
            if (t < 20) {
                this.wither.setDeltaMovement(this.way.scale(-0.05).add(0, Math.clamp((floor.y + 0.6 - this.wither.getY()) * 0.2, -0.4, 0.3), 0));
                return;
            }
            this.wither.setDeltaMovement(Vec3.ZERO);
            this.wither.move(MoverType.SELF, this.way.scale(1.5).add(0, Math.clamp((floor.y + 0.4 - this.wither.getY()) * 0.3, -0.5, 0.5), 0));
            for (LivingEntity e : this.foes(this.wither.position(), 2.2)) if (Math.abs(e.getY() - this.wither.getY()) < 4 && this.touched.add(e.getId()) && this.hit(e, 1.3F, this.wither.position(), 1.3, 0.6)) this.wilt(e);
            if (this.wither.horizontalCollision && t > 24) this.crash();
        });
        this.add("graves", Pose.CAST, 70).range(0, 44).weight(13).rest(140).pause(16).lock(0).at(2, () -> this.fx(FxKind.CHARGE, this.wither.position().add(0, 2, 0), 2.4F, 20)).every(t -> {
            if (t < 10 || t > 58 || t % (this.phase > 1 ? 9 : 12) != 0) return;
            for (LivingEntity e : this.foes(this.wither.position(), 40)) if (e instanceof ServerPlayer || this.random.nextInt(3) == 0) this.fall(FxKind.HANDS, this.floor(e.position()), 2.3, 20, 0.8F, this::wilt);
        });
        this.add("nova", Pose.STOMP, 52).range(0, 14).weight(13).rest(170).pause(14).lock(0).at(1, () -> {
            this.tellCircle(this.floor(this.wither.position()), 6, 22);
            this.sound(SoundEvents.WITHER_AMBIENT, 4, 0.4F);
        }).at(22, () -> {
            Vec3 at = this.floor(this.wither.position());
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 4, 0.6F);
            this.fx(FxKind.ERUPT, at, 6, 22);
            this.circle(at, 6, 1.2F, 1.2, 0.5);
            this.ripple(at, 22, 0.8, 0.7F);
            if (this.phase > 1) this.later(14, () -> this.ripple(at, 22, 0.8, 0.7F));
        });
        this.add("army", Pose.SUMMON, 50).phase(2).range(0, 48).weight(10).rest(500).pause(16).lock(0).when(() -> this.army.stream().noneMatch(Entity::isAlive)).at(2, () -> this.sound(SoundEvents.WITHER_SPAWN, 3, 1.4F)).at(24, () -> {
            this.army.clear();
            for (int i = 0; i < 2 + this.phase; i++) {
                Vec3 at = this.around(this.wither.position(), 4, 9);
                WitherSkeleton s = EntityTypes.WITHER_SKELETON.create(this.level(), EntitySpawnReason.MOB_SUMMONED);
                if (s == null) continue;
                s.snapTo(at.x, at.y + 0.1, at.z, this.random.nextFloat() * 360, 0);
                s.finalizeSpawn(this.level(), this.level().getCurrentDifficultyAt(s.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
                s.setTarget(this.prey());
                this.level().addFreshEntity(s);
                this.army.add(s);
                this.fx(FxKind.SUMMON, at, 1.4F, 30);
            }
        });
        this.add("ray", Pose.BEAM, 92).phase(2).range(4, 40).weight(12).rest(280).pause(22).lock(14).at(1, () -> {
            this.fx(FxKind.CHARGE, this.head(0), 2, 18);
            this.sound(SoundEvents.BEACON_POWER_SELECT, 4, 0.4F);
            this.tellLane(this.floor(this.wither.position()), this.forward(), 32, 1.2, 18);
        }).every(t -> {
            if (t < 19 || t > 80) return;
            LivingEntity prey = this.prey();
            if (prey != null) this.face(prey.position(), 1.8F);
            Vec3 from = this.head(0), far = this.wither.position().add(this.forward().scale(32)), end = this.floor(far);
            // beyond an edge there is no floor to aim at
            if (end == far || end.y > from.y - 1) end = far.with(net.minecraft.core.Direction.Axis.Y, this.floor(this.wither.position()).y);
            end = end.add(0, 0.7, 0);
            Payloads.fx(this.level(), FxKind.BEAM, this.theme, from, end, 1.1F, 0, 3, -1);
            if (t % 10 == 0) this.sound(from, SoundEvents.BEACON_AMBIENT, 3, 1.4F);
            if (t % 4 == 0) this.lane(this.wither.position(), this.forward(), 32, 1.2, 0.5F, 0.2, 0.05);
        });
        this.add("blight", Pose.ROAR, 44).phase(3).range(0, 40).weight(11).rest(260).pause(12).lock(0).at(8, () -> this.sound(SoundEvents.WITHER_SPAWN, 4, 0.7F)).at(14, () -> {
            for (LivingEntity e : this.foes(this.wither.position(), 40)) {
                Vec3 at = this.floor(e.position());
                this.tellCircle(at, 3.4, 18);
                this.later(18, () -> this.zone(Zone.Kind.FLAMES, at, 3.4F, 160, 0.36F));
            }
        });
    }

    /** It runs into a wall and needs a moment. */
    private void crash() {
        this.sound(SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 3, 0.5F);
        this.fx(FxKind.RUBBLE, this.wither.position(), 3, 18);
        this.stun(60);
    }

    private void wilt(LivingEntity e) {
        e.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0), this.wither);
    }

    @Override
    protected void onPhase(int phase) {
        Vec3 at = this.floor(this.wither.position());
        this.sound(SoundEvents.WITHER_SPAWN, 8, 0.8F);
        this.fx(FxKind.ROAR, this.wither.position().add(0, 2.4, 0), 7, 24);
        this.show(Pose.ROAR, 40);
        this.immune = true;
        this.calm = 46;
        this.tellCircle(at, 9, 36);
        this.later(36, () -> {
            this.immune = false;
            this.fx(FxKind.ERUPT, at, 9, 26);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 6, 0.5F);
            this.circle(at, 9, 1.3F, 1.3, 0.6);
            for (int i = 0; i < phase; i++) this.later(4 + i * 15, () -> this.ripple(at, 28, 0.85, 0.8F));
            this.show(Pose.NONE, 0);
        });
    }

    @Override
    protected void end() {
        super.end();
        this.army.forEach(s -> {
            if (s.isAlive()) s.setTarget(null);
        });
    }
}
