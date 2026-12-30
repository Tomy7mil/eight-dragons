package dragonrealms.bond;

import dragonrealms.people.Act;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * Looks after an area: some go the rounds along its edge, others stand at a good place and look out, and every minute they change. What they fight is for {@link Battle} to say;
 * afterwards they pick up what has fallen in there and go on where they were.
 */
final class Watch {
    /** ticks after which they change */
    private static final int TURN = 1100;

    private final Companion who;
    @Nullable
    private Vec3 to, out;
    private double angle = Double.NaN;
    private int until, since, way = 1, looks;
    private boolean there, rounds;

    Watch(Companion who) {
        this.who = who;
    }

    static int wide(Soul s) {
        return s.zone > 0 ? s.zone : 8;
    }

    /** Those who keep the same area, in an order that does not change. */
    private List<Companion> all(ServerLevel level, Soul s, Vec3 middle, int wide) {
        return level.getEntitiesOfClass(Companion.class, AABB.ofSize(middle, wide * 2 + 24, 40, wide * 2 + 24), c -> c.awake() && c.bond() != null && c.bond().order == Soul.Order.GUARD && s.post.equals(c.bond().post)).stream().sorted(Comparator.comparingLong(c -> c.bond().id)).toList();
    }

    void tick(ServerLevel level, @Nullable ServerPlayer lead) {
        Soul s = this.who.bond();
        int t = this.who.tickCount, wide = wide(s);
        Vec3 middle = Vec3.atBottomCenterOf(s.post.pos());
        double far = this.who.position().subtract(middle).horizontalDistance();
        // out of the way of the one who works or walks in there
        Vec3 aside = lead == null || lead.distanceToSqr(this.who) > 40 ? null : Berth.of(level, lead).aside(this.who);
        if (aside != null) {
            if (!this.who.stride.idle()) this.who.stride.stop();
            this.who.feet.step(aside, Stride.WALK);
            return;
        }
        if (far > wide + 3) {
            // back from a fight, or from wherever it was
            this.to = null;
            this.who.act(Act.IDLE);
            this.who.stride.go(middle, far > wide + 10 ? Stride.RUN : Stride.WALK, 2);
            return;
        }
        // whoever stands there with them wants some room as well
        if (lead != null && this.there && t % 10 == 0 && lead.position().subtract(this.who.position()).horizontalDistance() < 4 && Math.abs(lead.getY() - this.who.getY()) < 3) this.to = null;
        if (this.to == null || t > this.until) this.choose(level, s, middle, wide);
        if (this.to == null) {
            this.who.act(Act.GUARD);
            return;
        }
        if (!this.there) {
            Vec3 off = this.to.subtract(this.who.position());
            if (off.horizontalDistance() < 1.1 && Math.abs(off.y) < 2) {
                this.there = true;
                this.since = t;
                this.until = t + (this.rounds ? 36 + this.who.getRandom().nextInt(50) : 260 + this.who.getRandom().nextInt(260));
                this.who.stride.stop();
            } else {
                this.who.act(Act.IDLE);
                this.who.stride.go(this.to, Stride.WALK * (this.rounds ? 0.62 : 0.75), 0);
                // no way there: somewhere else, then
                if (t - this.since > 50 && this.who.stride.idle()) this.to = null;
                else if (t - this.since > 420) this.to = null;
                // the head goes from side to side on the way
                if (t >= this.looks) {
                    this.looks = t + 30 + this.who.getRandom().nextInt(30);
                    Vec3 ahead = Vec3.directionFromRotation(0, this.who.getYRot() + (this.who.getRandom().nextBoolean() ? 55 : -55)).scale(8);
                    this.who.wits.regard(this.who.getEyePosition().add(ahead), 24);
                }
                return;
            }
        }
        // stands and looks out, now a bit to the left and now a bit to the right
        if (t >= this.looks) {
            this.looks = t + 45 + this.who.getRandom().nextInt(45);
            Vec3 way = this.who.position().subtract(middle).horizontal();
            way = way.lengthSqr() < 1 ? Vec3.directionFromRotation(0, this.who.getRandom().nextFloat() * 360) : way.normalize();
            this.out = this.who.getEyePosition().add(way.yRot((this.who.getRandom().nextFloat() - 0.5F) * 1.9F).scale(12));
        }
        if (this.out != null) {
            this.who.turn(this.out, 5);
            this.who.getLookControl().setLookAt(this.out.x, this.out.y, this.out.z, 10, 20);
        }
        this.who.act(this.rounds || (t - this.since) % 200 > 150 ? Act.LOOK : Act.GUARD);
    }

    private void choose(ServerLevel level, Soul s, Vec3 middle, int wide) {
        var dice = this.who.getRandom();
        List<Companion> all = this.all(level, s, middle, wide);
        int n = Math.max(1, all.size()), i = Math.max(0, all.indexOf(this.who));
        long turn = level.getGameTime() / TURN;
        // half of them walk; whoever is alone does now one thing and now the other
        this.rounds = n == 1 ? turn % 3 != 2 : (i + turn) % n < (n + 1) / 2;
        this.there = false;
        this.since = this.who.tickCount;
        this.until = this.since + 600;
        if (Double.isNaN(this.angle)) this.angle = Math.PI * 2 * i / n;
        this.to = null;
        if (!this.rounds && dice.nextInt(4) == 0) {
            // how are the animals?
            for (Animal a : level.getEntitiesOfClass(Animal.class, AABB.ofSize(middle, wide * 2, 10, wide * 2), a -> a.isAlive() && a.onGround())) if (dice.nextInt(3) == 0) {
                Vec3 at = Ground.floor(level, a.position().add(this.who.position().subtract(a.position()).horizontal().normalize().scale(2)), 2);
                if (at == null) continue;
                this.to = at;
                return;
            }
        }
        Vec3 best = null;
        double most = -1000;
        for (int k = 0; k < 7; k++) {
            double a, r;
            if (this.rounds) {
                a = this.angle + this.way * (0.75 + k * 0.35);
                r = wide * (0.86 - k * 0.07);
            } else {
                // opposite the others, and a little higher if there is anything
                a = Math.PI * 2 * (i + 0.5) / n + (dice.nextDouble() - 0.5) * 1.6;
                r = wide * (0.35 + dice.nextDouble() * 0.45);
            }
            Vec3 at = Ground.floor(level, middle.add(Math.cos(a) * r, 0, Math.sin(a) * r), 6);
            if (at == null || dragonrealms.people.Swim.wet(level, at)) continue;
            double worth = this.rounds ? -k : at.y - middle.y;
            if (this.who.lead() instanceof ServerPlayer p && p.position().subtract(at).horizontalDistance() < 4.5) worth -= 20;
            for (Companion c : all) if (c != this.who && c.watch.to != null && c.watch.to.distanceToSqr(at) < 16) worth -= 8;
            if (worth <= most) continue;
            most = worth;
            best = at;
            if (this.rounds) this.angle = a % (Math.PI * 2);
            if (this.rounds && worth >= 0) break;
        }
        this.to = best;
        // the edge of a cliff or the shore: round the other way
        if (this.rounds && (best == null || dice.nextInt(14) == 0)) this.way = -this.way;
    }

    /** Where somebody turns up who comes back to the area from far away: each one somewhere else in it, and not before the nose of the player. */
    static Vec3 arrive(ServerLevel level, Soul s, int slot, net.minecraft.world.entity.LivingEntity near) {
        Vec3 middle = Vec3.atBottomCenterOf(s.post.pos()), any = null;
        for (int k = 0; k < 16; k++) {
            double a = slot * 1.9 + k * 0.7, r = wide(s) * (0.7 - k / 6 * 0.2);
            Vec3 at = Ground.floor(level, middle.add(Math.cos(a) * r, 0, Math.sin(a) * r), 6);
            if (at == null || !level.getEntitiesOfClass(Companion.class, new AABB(at, at).inflate(1.4)).isEmpty()) continue;
            if (any == null) any = at;
            if (at.distanceToSqr(near.position()) > 30 && dragonrealms.people.Folks.unseen(level, at)) return at;
        }
        return any == null ? middle : any;
    }

    /** Whether something lies in the area. */
    static boolean inside(Soul s, Vec3 at) {
        return s.post != null && at.subtract(Vec3.atBottomCenterOf(s.post.pos())).horizontalDistance() < wide(s) + 2 && Math.abs(at.y - s.post.pos().getY()) < 12;
    }
}
