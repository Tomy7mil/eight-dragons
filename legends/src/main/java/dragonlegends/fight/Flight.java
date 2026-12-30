package dragonlegends.fight;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How a dragon moves through the air: it has weight and speed, so it leans into wide turns, wins speed when it falls and loses it when it climbs, and it never jumps from one way to another.
 * Ways that are told to it are curves that begin with the speed that it has.
 */
final class Flight {
    private final EnderDragon dragon;
    private Vec3 speed = Vec3.ZERO;
    private float turn;
    private double pace = 0.9, climb, angle;
    private boolean left;
    private int since;
    @Nullable
    private Vec3 goal;

    /** a curve from a to b with its directions there, how fast at both ends, and how much it sags in the middle */
    @Nullable
    private Vec3 a, b, da, db;
    private double first, last, dip;
    private int time, length;
    @Nullable
    private Runnable done;

    Flight(EnderDragon dragon) {
        this.dragon = dragon;
    }

    boolean busy() {
        return this.b != null;
    }

    int left() {
        return this.b == null ? 0 : this.length - this.time;
    }

    void rest() {
        this.a = this.b = null;
        this.done = null;
        this.speed = Vec3.ZERO;
        this.turn = 0;
    }

    /** It moved in another way until now. */
    void wake(Vec3 speed) {
        this.rest();
        this.speed = speed;
        this.goal = null;
    }

    private static Vec3 ahead(float yaw) {
        return new Vec3(Mth.sin(yaw * Mth.DEG_TO_RAD), 0, -Mth.cos(yaw * Mth.DEG_TO_RAD));
    }

    static float yaw(Vec3 way) {
        return (float) (Mth.atan2(way.x, -way.z) * Mth.RAD_TO_DEG);
    }

    /** @param ticks how long it takes, or 0 for as long as it needs at that pace. @return how long it takes */
    int go(Vec3 to, Vec3 direction, double pace, double end, int ticks, @Nullable Runnable done) {
        Vec3 from = this.dragon.position(), now = this.speed.lengthSqr() > 0.01 ? this.speed.normalize() : ahead(this.dragon.getYRot());
        double far = Math.max(1, from.distanceTo(to));
        this.a = from;
        this.b = to;
        this.da = now.scale(far);
        this.db = direction.normalize().scale(far);
        // the curve is longer than the straight line when it has to turn
        double more = 1 + 0.28 * (1 - now.dot(to.subtract(from).normalize())) + 0.2 * (1 - direction.normalize().dot(to.subtract(from).normalize()));
        this.length = ticks > 0 ? ticks : Math.max(8, (int) Math.round(far * more / pace));
        this.first = Math.min(2.8, this.speed.length() * this.length / far);
        this.last = Math.min(2.8, end * this.length / far);
        this.dip = 0;
        this.time = 0;
        this.done = done;
        return this.length;
    }

    /** Along a line at an even pace, down to the ground in its middle and up again. */
    void sweep(Vec3 to, int ticks, double dip, @Nullable Runnable done) {
        Vec3 from = this.dragon.position(), way = to.subtract(from);
        this.a = from;
        this.b = to;
        this.da = this.db = way;
        this.first = this.last = 1;
        this.length = ticks;
        this.dip = dip;
        this.time = 0;
        this.done = done;
    }

    /** It jumps: up at first, and forward more and more. */
    void leap(Vec3 forward) {
        this.speed = new Vec3(0, 0.75, 0).add(forward.scale(0.35));
        this.go(this.dragon.position().add(forward.scale(26)).add(0, 20, 0), forward.add(0, 0.25, 0), 0.8, 0.95, 40, null);
    }

    private Vec3 on(double x) {
        double u = (x * x * x - 2 * x * x + x) * this.first + (3 - 2 * x) * x * x + (x * x * x - x * x) * this.last, v = u * u, w = v * u, s = 2 * u - 1;
        return this.a.scale(2 * w - 3 * v + 1).add(this.da.scale(w - 2 * v + u)).add(this.b.scale(3 * v - 2 * w)).add(this.db.scale(w - v)).add(0, -this.dip * (1 - s * s), 0);
    }

    /** One tick; around the middle of the island when nothing else is told to it. */
    void tick(Vec3 middle) {
        Vec3 from = this.dragon.position();
        if (this.b != null) {
            this.time++;
            Vec3 at = this.on(Math.min(1, this.time / (double) this.length));
            this.speed = at.subtract(from);
            float before = this.dragon.getYRot();
            if (this.speed.horizontalDistance() > 0.07) this.dragon.setYRot(Mth.wrapDegrees(Mth.approachDegrees(before, yaw(this.speed), 11)));
            this.turn = clamp(Mth.wrapDegrees(this.dragon.getYRot() - before), -3, 3);
            this.pace = clamp(this.speed.length(), 0.6, 1.7);
            this.climb = this.speed.y / Math.max(0.1, this.speed.length());
            this.move(at);
            if (this.time < this.length) return;
            this.a = this.b = null;
            Runnable then = this.done;
            this.done = null;
            this.goal = null;
            if (then != null) then.run();
            return;
        }
        this.since++;
        if (this.goal == null || this.since > 160 || from.subtract(this.goal).horizontalDistance() < 16) this.next(middle);
        float off = Mth.wrapDegrees(yaw(this.goal.subtract(from)) - this.dragon.getYRot());
        this.turn += clamp(clamp(off * 0.07F, -2.3F, 2.3F) - this.turn, -0.12F, 0.12F);
        this.dragon.setYRot(Mth.wrapDegrees(this.dragon.getYRot() + this.turn));
        double up = clamp((this.goal.y - from.y) * 0.03, -0.5, 0.34);
        this.climb += clamp(up - this.climb, -0.018, 0.018);
        // falling makes it fast, climbing and narrow turns make it slow
        double want = clamp(0.92 - this.climb * 0.95 - Math.abs(this.turn) * 0.05, 0.6, 1.55);
        this.pace += clamp(want - this.pace, -0.018, 0.022);
        this.speed = ahead(this.dragon.getYRot()).scale(Math.sqrt(1 - this.climb * this.climb)).add(0, this.climb, 0).scale(this.pace);
        this.move(from.add(this.speed));
    }

    private void move(Vec3 at) {
        this.dragon.setDeltaMovement(this.speed);
        this.dragon.setPos(at);
        this.dragon.yBodyRot = this.dragon.getYRot();
    }

    /** The next point of its round: outside the pillars, or high over them from one side to the other. */
    private void next(Vec3 middle) {
        var dice = this.dragon.getRandom();
        Vec3 here = this.dragon.position().subtract(middle);
        this.since = 0;
        if (this.goal == null) {
            this.angle = Math.atan2(here.z, here.x);
            Vec3 on = ahead(this.dragon.getYRot());
            this.left = here.x * on.z - here.z * on.x < 0;
        }
        if (dice.nextInt(9) == 0) this.left = !this.left;
        if (dice.nextInt(4) == 0) {
            // across the island
            this.angle = Math.atan2(here.z, here.x) + Math.PI + (dice.nextDouble() - 0.5) * 0.8;
            this.goal = middle.add(Math.cos(this.angle) * 34, 50 + dice.nextInt(6), Math.sin(this.angle) * 34);
            return;
        }
        this.angle = Math.atan2(here.z, here.x) + (this.left ? -1 : 1) * (0.62 + dice.nextDouble() * 0.3);
        double r = 56 + dice.nextInt(14);
        this.goal = middle.add(Math.cos(this.angle) * r, 20 + dice.nextInt(26), Math.sin(this.angle) * r);
    }

    private static float clamp(float x, float a, float b) {
        return x < a ? a : Math.min(x, b);
    }

    private static double clamp(double x, double a, double b) {
        return x < a ? a : Math.min(x, b);
    }
}
