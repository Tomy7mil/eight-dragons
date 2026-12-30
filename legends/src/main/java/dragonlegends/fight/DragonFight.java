package dragonlegends.fight;

import dragonlegends.Config;
import dragonlegends.DragonLegends;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The dragon of the End. In the air it lets stars fall, dives and burns the island from one end to the other; on its perch it fights with everything it has.
 * At two thirds and at one third of its life it hides in an eclipse that four crystals feed: whoever breaks them in time brings it down.
 */
final class DragonFight extends Legend {
    private static final int GROUND_TIME = 720, ECLIPSE = 520;
    private final EnderDragon dragon;
    private int air, perched, eclipse = -1;
    private final List<Shard> shards = new ArrayList<>();
    private final Flight flight;
    /** of a dive or a flight with the breath: 0 on the way to its line, 1 along it, 2 over */
    private int sweep;
    /** what it has begun and what would have to be forgotten when something greater happens */
    private int plan;
    private boolean leaving;
    private final Set<Integer> touched = new HashSet<>();

    DragonFight(EnderDragon dragon) {
        super(dragon, Theme.VOID, 17);
        this.dragon = dragon;
        this.flight = new Flight(dragon);
        this.air();
        this.near();
    }

    @Override
    protected double endurance() {
        return 4.6;
    }

    // ---- where it is

    private Vec3 perch() {
        return Vec3.atBottomCenterOf(this.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EnderDragonFight.getPodiumLocation(this.dragon.getFightOrigin())));
    }

    /** the floor of the island beside the perch */
    private Vec3 island() {
        Vec3 p = this.perch();
        return this.floor(new Vec3(p.x + 6, p.y + 1, p.z)).multiply(0, 1, 0).add(p.x, 0, p.z);
    }

    private boolean sits() {
        return this.dragon.getPhaseManager().getCurrentPhase().getPhase() == Sky.GROUND;
    }

    private boolean flies() {
        return this.dragon.getPhaseManager().getCurrentPhase().getPhase() == Sky.SKY && !this.flight.busy();
    }

    /** The dragon looks where its yaw does not say: the other way round. */
    @Override
    public Vec3 forward() {
        float y = this.dragon.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(Mth.sin(y), 0, -Mth.cos(y));
    }

    @Override
    protected void face(Vec3 at, float most) {
        Vec3 way = flat(at.subtract(this.dragon.position()));
        this.dragon.setYRot(Mth.approachDegrees(this.dragon.getYRot(), Flight.yaw(way), Math.min(most, this.sits() ? 3.2F : most)));
        this.dragon.yBodyRot = this.dragon.getYRot();
    }

    private Vec3 mouth() {
        return this.dragon.head.position().add(0, 0.6, 0).add(this.forward().scale(1.5));
    }

    @Override
    public boolean canHit(Entity entity) {
        return super.canHit(entity) && !(entity instanceof Enemy);
    }

    @Override
    @Nullable
    protected LivingEntity prey() {
        Vec3 middle = this.perch();
        return this.level().getPlayers(p -> this.canHit(p) && p.position().subtract(middle).horizontalDistance() < 110).stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(this.dragon) * (p == this.dragon.getLastHurtByMob() ? 0.6 : 1))).orElse(null);
    }

    @Override
    protected boolean ready() {
        return this.eclipse < 0 && !this.leaving && (this.sits() || this.flies());
    }

    @Override
    protected void still() {
        if (this.sits()) this.dragon.setDeltaMovement(Vec3.ZERO);
    }

    // ---- every tick

    @Override
    protected void always() {
        var phases = this.dragon.getPhaseManager();
        var phase = phases.getCurrentPhase().getPhase();
        if (phase == EnderDragonPhase.DYING) {
            this.end();
            return;
        }
        if (phase != Sky.SKY && phase != Sky.GROUND) {
            // whatever the game wanted to do with it
            if (!Config.FIGHTS.get()) return;
            Vec3 speed = this.dragon.getDeltaMovement();
            phases.setPhase(Sky.SKY);
            this.flight.wake(speed.length() > 0.3 ? speed : this.forward().scale(0.5));
        }
        if (this.eclipse >= 0) {
            if (this.flight.busy()) this.flight.tick(this.island());
            this.eclipse();
        } else if (this.sits()) this.stand();
        else {
            this.perched = 0;
            // what it began on the ground does not go on in the air
            if (this.now != null && this.grounded(this.now)) this.stop();
            this.flight.tick(this.island());
            int crystals = this.level().getDragonFight() == null ? 0 : this.level().getDragonFight().aliveCrystals();
            this.air++;
            // it is a fight and not a hunt: it comes down again soon, a little later as long as its crystals burn
            if (this.flies() && this.now == null && this.air > (crystals > 0 ? 900 : 520) && this.prey() != null) this.descend();
        }
        Body.place(this.dragon, this.sits(), this.stun > 0);
    }

    private void stand() {
        this.air = 0;
        this.flight.rest();
        if (this.leaving) return;
        LivingEntity prey = this.prey();
        if (this.now == null && this.stun <= 0 && prey != null) {
            this.face(prey.position(), 2.2F);
            this.walk(prey);
        }
        // its feet are where the ground is
        Vec3 at = this.dragon.position(), ground = this.ground(at);
        if (ground != null) this.dragon.setPos(at.x, Mth.lerp(0.25, at.y, ground.y), at.z);
        if (++this.perched > GROUND_TIME && this.now == null && this.stun <= 0) this.depart();
    }

    /** Step by step after its prey, as long as there is ground to walk on. */
    private void walk(LivingEntity prey) {
        Vec3 to = prey.position().subtract(this.dragon.position()), way = this.forward();
        if (to.horizontalDistance() < 11 || flat(to).dot(way) < 0.85) return;
        Vec3 next = this.dragon.position().add(way.scale(0.2));
        for (double[] d : new double[][]{{7, 0}, {5, 3}, {5, -3}}) {
            Vec3 there = next.add(way.scale(d[0])).add(way.z * d[1], 0, -way.x * d[1]), ground = this.ground(there);
            if (ground == null || Math.abs(ground.y - next.y) > 2.2 || there.subtract(this.perch()).horizontalDistance() < 5) return;
        }
        this.dragon.setPos(next);
    }

    /** the floor there, or nothing where the island ends */
    @Nullable
    private Vec3 ground(Vec3 at) {
        Vec3 up = at.add(0, 5, 0);
        var hit = this.level().clip(new net.minecraft.world.level.ClipContext(up, at.add(0, -9, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.isInside() ? null : hit.getLocation();
    }

    // ---- down and up again

    /** Where there is room for it: flat ground beside the fountain, on the side of its prey but not on top of it. */
    private Vec3 site() {
        Vec3 middle = this.island(), best = middle.add(14, 0, 0);
        LivingEntity prey = this.prey();
        double most = -1e9;
        for (int i = 0; i < 40; i++) {
            double a = this.random.nextDouble() * Math.PI * 2, r = 13 + this.random.nextDouble() * 13;
            Vec3 at = this.ground(middle.add(Math.cos(a) * r, 0, Math.sin(a) * r));
            if (at == null) continue;
            double rough = 0;
            for (int k = 0; k < 6; k++) {
                Vec3 side = this.ground(at.add(Math.cos(k * 1.05) * 6, 0, Math.sin(k * 1.05) * 6));
                rough = Math.max(rough, side == null ? 20 : Math.abs(side.y - at.y));
            }
            double d = prey == null ? 14 : at.subtract(prey.position()).horizontalDistance(), good = -rough * 4 - Math.abs(d - 13) * 0.5 + this.random.nextDouble() * 2;
            if (good > most) {
                most = good;
                best = at;
            }
        }
        return best;
    }

    /** Where it comes to lie: where it stands already, or on open ground not far from below it, and never on the fountain. Null when there is no island. */
    Vec3 grave() {
        Vec3 middle = this.island(), here = this.dragon.position(), best = null;
        Vec3 under = this.ground(new Vec3(here.x, middle.y, here.z));
        if (under != null && Math.abs(here.y - under.y) < 1.5 && here.subtract(middle).horizontalDistance() > 12) return under;
        double most = -1e9;
        for (int i = 0; i < 64; i++) {
            double a = this.random.nextDouble() * Math.PI * 2, r = 18 + this.random.nextDouble() * 12;
            Vec3 at = this.ground(middle.add(Math.cos(a) * r, 0, Math.sin(a) * r));
            if (at == null) continue;
            double rough = 0;
            for (int k = 0; k < 8; k++) {
                Vec3 side = this.ground(at.add(Math.cos(k * 0.785) * 7, 0, Math.sin(k * 0.785) * 7));
                rough = Math.max(rough, side == null ? 20 : Math.abs(side.y - at.y));
            }
            double good = -rough * 5 - at.subtract(here).horizontalDistance() * 0.35;
            if (good > most) {
                most = good;
                best = at;
            }
        }
        return best;
    }

    /** It comes in low, lifts its body, brakes with its wings and stands. Whoever is below sees where. */
    private void descend() {
        this.air = 0;
        int plan = ++this.plan;
        Vec3 site = this.site(), way = flat(site.subtract(this.dragon.position())), gate = site.subtract(way.scale(27)).add(0, 12, 0);
        if (site.subtract(this.dragon.position()).horizontalDistance() < 45) {
            // too near: once around first
            way = flat(this.forward().scale(1.2).add(flat(site.subtract(this.dragon.position()))));
            gate = site.subtract(way.scale(27)).add(0, 12, 0);
        }
        Vec3 in = way;
        this.flight.go(gate, in.add(0, -0.16, 0), 1.25, 0.95, 0, () -> {
            if (this.plan != plan) return;
            int ticks = 46;
            this.show(Pose.LAND, ticks);
            this.fx(FxKind.TELL_CIRCLE, site, 7, ticks);
            this.sound(SoundEvents.ENDER_DRAGON_GROWL, 6, 0.8F);
            for (int i = 0; i < 3; i++) this.later(ticks - 24 + i * 9, () -> this.sound(SoundEvents.ENDER_DRAGON_FLAP, 7, 0.55F));
            this.flight.go(site, in.add(0, -0.7, 0), 0.6, 0.16, ticks, () -> {
                if (this.plan != plan) return;
                this.touch();
                this.circle(site, 6.5, 0.4F, 1.1, 0.35);
            });
        });
    }

    private void touch() {
        this.dragon.getPhaseManager().setPhase(Sky.GROUND);
        this.flight.rest();
        this.leaving = false;
        this.perched = 0;
        this.calm = 22;
        this.show(Pose.NONE, 0);
        this.sound(SoundEvents.GENERIC_EXPLODE.value(), 3, 0.5F);
        this.fx(FxKind.RUBBLE, this.dragon.position(), 5, 20);
    }

    /** It crouches and jumps. */
    private void depart() {
        int plan = ++this.plan;
        this.leaving = true;
        this.show(Pose.TAKEOFF, 40);
        this.sound(SoundEvents.ENDER_DRAGON_GROWL, 5, 1);
        this.later(14, () -> {
            if (this.plan != plan) return;
            this.leaving = false;
            this.dragon.getPhaseManager().setPhase(Sky.SKY);
            this.sound(SoundEvents.ENDER_DRAGON_FLAP, 8, 0.45F);
            this.fx(FxKind.RUBBLE, this.dragon.position(), 5, 18);
            Vec3 out = this.forward(), to = this.dragon.position().subtract(this.perch());
            // not into the fountain
            if (to.horizontalDistance() < 30 && flat(to).dot(out) < -0.6) out = flat(out.add(new Vec3(-out.z, 0, out.x)));
            this.flight.leap(out);
            this.calm = 30;
        });
    }

    /** Comes down now, or goes: for trying things out. */
    void land() {
        this.plan++;
        this.dragon.setPos(this.site());
        this.touch();
    }

    void descendNow() {
        if (this.sits()) this.depart();
        else this.descend();
    }

    private boolean grounded(Feat f) {
        return f.name.startsWith("g_");
    }

    /** Back to its rounds. */
    private void free() {
        this.plan++;
        this.leaving = false;
        this.dragon.getPhaseManager().setPhase(Sky.SKY);
    }

    // ---- in the air

    private void air() {
        this.add("a_stars", Pose.CAST, 90).range(0, 130).when(this::flies).weight(14).rest(160).pause(60).lock(0).at(2, () -> {
            this.sound(SoundEvents.ENDER_DRAGON_GROWL, 6, 0.7F);
            this.fx(FxKind.CHARGE, this.dragon.position().add(0, 2, 0), 5, 24);
        }).every(t -> {
            if (t < 14 || t > 78 || t % 7 != 0) return;
            for (ServerPlayer p : this.players(130)) this.star(this.floor(p.position().add(p.getKnownMovement().multiply(9, 0, 9))), 2.6);
            for (int i = 0; i < this.phase; i++) this.star(this.around(this.island(), 4, 34), 3.2);
        });
        // it chooses a line over the island, and one sees which one
        this.add("a_dive", Pose.NONE, 320).range(0, 120).when(this::flies).weight(14).rest(100).pause(70).lock(0).at(1, () -> this.line(24, 17, 15.6, 25, 2.8, Pose.DIVE)).every(t -> {
            if (this.sweep == 2) this.stop();
            if (this.sweep != 1) return;
            for (LivingEntity e : this.foes(this.dragon.position(), 4.4)) if (Math.abs(e.getY() + 0.9 - this.dragon.getY() - 1) < 5 && this.touched.add(e.getId())) this.hit(e, 1.35F, this.dragon.position(), 1.5, 0.75);
        });
        this.add("a_breath", Pose.NONE, 340).range(0, 120).when(this::flies).weight(12).rest(160).pause(60).lock(0).at(1, () -> this.line(27, 13, 2, 46, 3.6, Pose.RUN)).every(t -> {
            if (this.sweep == 2) this.stop();
            if (this.sweep != 1) return;
            Vec3 below = this.floor(this.dragon.position().add(0, -4, 0));
            if (t % 2 == 0) Payloads.fx(this.level(), FxKind.BREATH, this.theme, this.mouth(), below.add(this.forward().scale(5)).subtract(this.mouth()).normalize(), 16, 0, 3, this.dragon.getId());
            if (t % 5 != 0 || Math.abs(below.y - this.island().y) > 14) return;
            this.zone(Zone.Kind.FLAMES, below, 3.6F, 110, 0.32F);
            this.circle(below, 3.6, 0.6F, 0.2, 0.1);
        });
        this.add("a_orbs", Pose.BREATH, 46).range(0, 110).when(this::flies).weight(10).rest(200).pause(50).lock(0).every(t -> {
            if (t < 14 || t > 38 || t % 8 != 6) return;
            for (ServerPlayer p : this.players(110)) {
                this.sound(this.mouth(), SoundEvents.ENDER_DRAGON_SHOOT, 3, 1.2F);
                this.shoot(Missile.Kind.ORB, this.mouth(), p.getEyePosition(), 0.75, 0.55F).scale(2.2F).seek(p, 0.05);
            }
        });
    }

    /** A line through its prey. It flies to its beginning first; then it shows which line it is, and comes. */
    private void line(double half, double high, double dip, int ticks, double wide, Pose pose) {
        LivingEntity prey = this.prey();
        this.sweep = 0;
        if (prey == null) {
            this.sweep = 2;
            return;
        }
        int plan = ++this.plan, warn = 28;
        Vec3 at = this.floor(prey.position()), to = flat(at.subtract(this.dragon.position())), inward = flat(this.perch().subtract(at));
        // along the island and not away from it
        Vec3 way = at.subtract(this.perch()).horizontalDistance() > 14 && Math.abs(to.dot(inward)) < 0.5 ? inward : to;
        double pace = half * 2 / ticks;
        this.flight.go(at.subtract(way.scale(half + 30)).add(0, high + 7, 0), way.add(0, -0.1, 0), 1.5, pace * 0.8, 0, () -> {
            if (this.plan != plan) return;
            Vec3 now = this.floor(prey.isAlive() ? prey.position() : at), start = now.subtract(way.scale(half)), end = now.add(way.scale(half));
            Payloads.fx(this.level(), FxKind.TELL_LANE, this.theme, new Vec3(start.x, now.y, start.z), way, (float) (half * 2), (float) wide, warn + 4, -1);
            this.sound(now, SoundEvents.ENDER_DRAGON_GROWL, 4, 1.3F);
            this.flight.go(start.add(0, high, 0), way.add(0, -0.12, 0), 1.5, pace, warn, () -> {
                if (this.plan != plan) return;
                this.sweep = 1;
                this.touched.clear();
                this.show(pose, ticks);
                this.sound(SoundEvents.ENDER_DRAGON_FLAP, 8, 0.5F);
                this.sound(pose == Pose.RUN ? SoundEvents.ENDER_DRAGON_SHOOT : SoundEvents.ENDER_DRAGON_GROWL, 6, pose == Pose.RUN ? 0.6F : 1.1F);
                this.flight.sweep(end.add(0, high + 2, 0), ticks, dip, () -> this.sweep = 2);
            });
        });
    }

    /** A star that falls from the black sky, with its shadow before it. */
    private void star(Vec3 at, double radius) {
        if (at.y < this.island().y - 20) return;
        int ticks = 26;
        Vec3 from = at.add(9, 34, -6);
        this.shoot(Missile.Kind.FIREBALL, from, at, from.distanceTo(at) / ticks, 0).scale(2.6F);
        this.fall(FxKind.IMPACT, at, radius, ticks, 0.85F, null);
        this.later(ticks, () -> this.fx(FxKind.ERUPT, at, (float) radius * 0.7F, 16));
    }

    // ---- on its perch

    private Vec3 under(double ahead) {
        return this.floor(this.dragon.position().add(this.forward().scale(ahead)));
    }

    private void near() {
        java.util.function.BooleanSupplier sits = this::sits;
        this.add("g_bite", Pose.BITE, 30).range(0, 15).when(sits).weight(14).pause(8).lock(9).at(1, () -> this.tellCone(this.forward(), 13, 24, 13)).at(13, () -> this.sound(this.mouth(), SoundEvents.ENDER_DRAGON_GROWL, 4, 1.5F)).at(14, () -> {
            this.fx(FxKind.SLASH, this.mouth(), this.forward(), 5, 2, 9);
            this.cone(this.forward(), 13, 24, 1.15F, 0.7, 0.25);
        });
        this.add("g_claws", Pose.CLAW, 44).range(0, 13).when(sits).weight(13).pause(8).lock(10).at(1, () -> this.tellCone(this.forward(), 11, 70, 13)).at(14, () -> this.claw(0)).at(18, () -> this.tellCone(this.forward(), 11, 70, 11)).at(29, () -> this.claw(1));
        this.add("g_tail", Pose.TAIL, 40).range(0, 22).when(sits).weight(9).rest(80).pause(10).lock(0).when(() -> this.sits() && !this.behind(18, 75).isEmpty()).at(1, () -> this.tellCone(this.forward().scale(-1), 19, 70, 15)).at(16, () -> {
            this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 5, 0.4F);
            this.cone(this.forward().scale(-1), 19, 70, 1, 1.5, 0.55);
        });
        this.add("g_wings", Pose.GUST, 62).range(4, 34).when(sits).weight(11).rest(160).pause(14).lock(12).at(1, () -> this.tellCone(this.forward(), 26, 42, 17)).every(t -> {
            if (t != 18 && t != 31 && t != 44) return;
            this.sound(SoundEvents.ENDER_DRAGON_FLAP, 8, 0.6F);
            for (double turn : new double[]{-26, 0, 26}) if (t != 31 || turn != 0) this.wall(this.under(5), turn(this.forward(), turn), 3.4, 0.95, 26, 0.55F);
            this.fx(FxKind.RUBBLE, this.under(6), 4, 14);
        });
        this.add("g_stomp", Pose.STOMP, 48).range(0, 30).when(sits).weight(12).rest(130).pause(12).lock(0).at(1, () -> this.tellCircle(this.under(3), 9, 18)).at(19, () -> {
            Vec3 at = this.under(3);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 5, 0.6F);
            this.fx(FxKind.IMPACT, at, 8, 20);
            this.circle(at, 9, 1.2F, 1.1, 0.5);
            this.ripple(at, 32, 0.9, 0.8F);
            if (this.phase > 1) this.later(15, () -> this.ripple(at, 32, 0.9, 0.8F));
            if (this.phase > 2) this.later(30, () -> this.ripple(at, 32, 0.9, 0.8F));
        });
        this.add("g_stars", Pose.ROAR, 96).range(0, 60).when(sits).weight(10).rest(260).pause(12).lock(0).at(3, () -> this.sound(SoundEvents.ENDER_DRAGON_GROWL, 8, 0.6F)).every(t -> {
            if (t < 14 || t > 84 || t % 6 != 0) return;
            for (ServerPlayer p : this.players(70)) if (this.random.nextInt(3) > 0) this.star(this.floor(p.position().add(p.getKnownMovement().multiply(6, 0, 6))), 2.4);
            for (int i = 0; i < 1 + this.phase; i++) this.star(this.around(this.dragon.position(), 9, 30), 3);
        });
        this.add("g_flame", Pose.BREATH, 74).range(4, 30).when(sits).weight(12).rest(150).pause(14).lock(14).at(1, () -> this.tellCone(this.forward(), 24, 22, 18)).every(t -> {
            if (t < 19 || t > 62) return;
            LivingEntity prey = this.prey();
            if (prey != null) this.face(prey.position(), 1.1F);
            Vec3 mouth = this.mouth(), aim = this.under(17).add(0, 0.5, 0).subtract(mouth).normalize();
            Payloads.fx(this.level(), FxKind.BREATH, this.theme, mouth, aim, 21, 0, 2, this.dragon.getId());
            if (t % 8 == 3) this.sound(mouth, SoundEvents.ENDER_DRAGON_SHOOT, 2, 0.7F);
            if (t % 5 == 0) this.cone(this.forward(), 24, 20, 0.38F, 0.15, 0);
            if (t % 14 == 0) this.zone(Zone.Kind.FLAMES, this.under(11 + this.random.nextInt(9)), 3, 120, 0.3F);
        });
        // a ray that turns with it: one runs around it, or stands behind a pillar
        this.add("g_ray", Pose.BEAM, 100).phase(2).range(0, 44).when(sits).weight(13).rest(320).pause(20).lock(16).at(1, () -> {
            this.sound(SoundEvents.BEACON_POWER_SELECT, 6, 0.5F);
            this.fx(FxKind.CHARGE, this.mouth(), 3, 20);
            this.tellLane(this.under(4), this.forward(), 40, 1.6, 20);
        }).every(t -> {
            if (t < 21 || t > 88) return;
            LivingEntity prey = this.prey();
            if (prey != null) this.face(prey.position(), 1.7F);
            Vec3 mouth = this.mouth(), end = this.under(42).add(0, 0.6, 0);
            Payloads.fx(this.level(), FxKind.BEAM, this.theme, mouth, end, 1.5F, 0, 3, -1);
            if (t % 10 == 1) this.sound(mouth, SoundEvents.BEACON_AMBIENT, 5, 1.7F);
            if (t % 4 == 0) for (LivingEntity e : this.foes(mouth.add(this.forward().scale(20)), 22)) {
                Vec3 to = e.position().subtract(mouth);
                double along = to.x * this.forward().x + to.z * this.forward().z, side = Math.abs(to.x * this.forward().z - to.z * this.forward().x);
                if (along > -1 && along < 42 && side < 1.7 + e.getBbWidth() / 2 && this.clear(mouth, e)) this.hit(e, 0.62F, mouth, 0.3, 0.1);
            }
        });
        // the void opens beside the perch and pulls
        this.add("g_void", Pose.CAST, 60).phase(3).range(0, 40).when(sits).weight(12).rest(420).pause(10).lock(10).at(1, () -> {
            LivingEntity prey = this.prey();
            if (prey == null) return;
            Vec3 at = this.floor(this.dragon.position().add(flat(prey.position().subtract(this.dragon.position())).scale(14)).add(0, 2, 0));
            this.tellCircle(at, 5, 24);
            this.later(24, () -> {
                this.sound(at, SoundEvents.PORTAL_TRIGGER, 3, 0.6F);
                this.zone(Zone.Kind.WHIRLPOOL, at, 7, 150, 0.5F);
                this.later(152, () -> {
                    this.fx(FxKind.ERUPT, at, 6, 24);
                    this.sound(at, SoundEvents.GENERIC_EXPLODE.value(), 4, 0.5F);
                    this.circle(at, 5, 1.2F, 1.2, 0.6);
                });
            });
        });
    }

    private boolean clear(Vec3 from, LivingEntity e) {
        return this.level().clip(new net.minecraft.world.level.ClipContext(from, e.getBoundingBox().getCenter(), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    private void claw(int way) {
        this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 4, 0.5F);
        this.fx(FxKind.SLASH, this.dragon.position().add(this.forward().scale(3)), this.forward(), 9, way, 9);
        this.cone(this.forward(), 11, 70, 0.95F, 1, 0.4);
    }

    private List<LivingEntity> behind(double range, double half) {
        Vec3 back = this.forward().scale(-1);
        return this.foes(this.dragon.position(), range).stream().filter(e -> Math.acos(Math.clamp(flat(e.position().subtract(this.dragon.position())).dot(back), -1, 1)) * Mth.RAD_TO_DEG < half).toList();
    }

    // ---- the eclipse between two phases

    @Override
    protected void onPhase(int phase) {
        this.eclipse = 0;
        this.immune = true;
        this.stun = 0;
        this.sound(SoundEvents.ENDER_DRAGON_GROWL, 10, 0.5F);
        this.fx(FxKind.ROAR, this.dragon.position().add(0, 2, 0), 9, 24);
        this.show(Pose.ECLIPSE, ECLIPSE);
        this.free();
        this.flight.go(this.perch().add(0, 26, 0), new Vec3(0, 1, 0), 1, 0.05, 50, null);
    }

    private void eclipse() {
        this.eclipse++;
        int t = this.eclipse;
        Vec3 middle = this.island(), sun = this.perch().add(0, 26, 0);
        if (!this.flight.busy() && t > 50) {
            // slowly around itself
            this.dragon.setPos(sun.add(0, Math.sin(t * 0.06) * 0.8, 0));
            this.dragon.setDeltaMovement(Vec3.ZERO);
            this.dragon.setYRot(Mth.wrapDegrees(this.dragon.getYRot() + 1.1F));
        }
        if (t == 40) {
            double turn = this.random.nextDouble() * Math.PI;
            for (int i = 0; i < 4; i++) {
                double a = turn + i * Math.PI / 2;
                Vec3 at = this.floor(middle.add(Math.cos(a) * 21, 6, Math.sin(a) * 21));
                Shard shard = DragonLegends.SHARD.get().create(this.level(), EntitySpawnReason.MOB_SUMMONED);
                if (shard == null) continue;
                shard.snapTo(at.x, at.y + 0.4, at.z, 0, 0);
                shard.of(this.dragon);
                this.level().addFreshEntity(shard);
                this.shards.add(shard);
                this.fx(FxKind.SUMMON, at, 2.4F, 30);
                this.sound(at, SoundEvents.RESPAWN_ANCHOR_CHARGE, 4, 0.7F);
            }
            for (ServerPlayer p : this.players(140)) p.sendOverlayMessage(Component.translatable("fight." + DragonLegends.ID + ".eclipse").withColor(0xE0A8FF));
        }
        if (t < 46) return;
        this.shards.removeIf(Entity::isRemoved);
        if (t % 12 == 0) for (Shard s : this.shards) Payloads.fx(this.level(), FxKind.TETHER, this.theme, s.position().add(0, 1.6, 0), this.dragon.position().add(0, 2, 0), 0.5F, 0, 14, -1);
        if (t % 40 == 0) this.fx(FxKind.CHARGE, this.dragon.position().add(0, 2, 0), 3 + 5F * t / ECLIPSE, 40);
        if (t % 9 == 0) this.star(this.around(middle, 6, 32), 2.6);
        if (this.shards.isEmpty()) {
            // blinded by its own light: it falls
            this.over();
            this.sound(SoundEvents.ENDER_DRAGON_HURT, 10, 0.5F);
            this.fx(FxKind.ERUPT, this.dragon.position(), 7, 26);
            this.show(Pose.STUNNED, 40);
            Vec3 site = this.site();
            this.flight.wake(new Vec3(0, -0.1, 0));
            this.flight.go(site, new Vec3(0, -1, 0).add(flat(site.subtract(this.dragon.position())).scale(0.3)), 1, 2.2, 24, () -> {
                this.touch();
                this.fx(FxKind.IMPACT, site, 8, 22);
                this.sound(SoundEvents.GENERIC_EXPLODE.value(), 6, 0.5F);
                this.stun(170);
                for (ServerPlayer p : this.players(140)) p.sendOverlayMessage(Component.translatable("fight." + DragonLegends.ID + ".fallen").withColor(0xFFE08A));
            });
        } else if (t >= ECLIPSE) {
            this.shards.forEach(Entity::discard);
            this.over();
            this.sound(SoundEvents.WARDEN_SONIC_BOOM, 10, 0.5F);
            this.fx(FxKind.ERUPT, this.dragon.position(), 10, 30);
            for (int i = 0; i < 3; i++) this.later(10 + i * 16, () -> {
                this.sound(this.island(), SoundEvents.GENERIC_EXPLODE.value(), 5, 0.6F);
                this.ripple(this.island(), 44, 1.05, 1.3F);
            });
            this.free();
            this.flight.wake(this.forward().scale(0.35));
            this.calm = 60;
        }
    }

    private void over() {
        this.eclipse = -1;
        this.immune = false;
        this.shards.clear();
        this.show(Pose.NONE, 0);
    }

    @Override
    protected void end() {
        super.end();
        this.shards.forEach(Entity::discard);
        this.shards.clear();
        this.eclipse = -1;
        this.immune = false;
        this.plan++;
        this.leaving = false;
        this.flight.rest();
    }
}
