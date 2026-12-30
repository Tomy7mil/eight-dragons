package dragonrealms.date.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** From where one sees two people who have something to say to each other. Never through a wall; and where there is no room for it, with one's own eyes. */
public final class Cine {
    public record Shot(Vec3 at, float yaw, float pitch) {
    }

    private interface View {
        @Nullable
        Shot at(float t, float partial);
    }

    @Nullable
    private static View view;
    /** seen with the own eyes, because the player wants it */
    static boolean own;
    private static float began;

    private Cine() {
    }

    private static float now(float partial) {
        return Minecraft.getInstance().player.tickCount + partial;
    }

    @Nullable
    public static Shot shot(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (view == null || own || mc.player == null || mc.level == null) return null;
        return view.at(now(partial) - began, partial);
    }

    static boolean on() {
        return view != null && !own;
    }

    static void off() {
        view = null;
        own = false;
    }

    private static void cut(View to) {
        view = to;
        began = now(0);
    }

    // ---- looking

    /** From there to a point, pulled in before whatever stands between. @return null if it would be too close */
    @Nullable
    private static Shot look(Vec3 from, Vec3 to, double least) {
        double far = reach(to, from);
        if (far < least) return null;
        Vec3 way = from.subtract(to).normalize(), at = to.add(way.scale(far)), look = to.subtract(at);
        return new Shot(at, (float) Math.toDegrees(Math.atan2(-look.x, look.z)), (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())));
    }

    private static double reach(Vec3 from, Vec3 to) {
        Minecraft mc = Minecraft.getInstance();
        double far = from.distanceTo(to), best = far;
        Vec3 side = new Vec3(-(to.z - from.z), 0, to.x - from.x).normalize().scale(0.18);
        for (Vec3 off : new Vec3[]{Vec3.ZERO, side, side.reverse(), new Vec3(0, 0.18, 0), new Vec3(0, -0.18, 0)}) {
            HitResult hit = mc.level.clip(new ClipContext(from, to.add(off), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() != HitResult.Type.MISS) best = Math.min(best, hit.getLocation().distanceTo(from) - 0.25);
        }
        return best;
    }

    /** How much of the way from the camera to a face goes through candles, pots and the like, which stop nobody but are all that one would see. Nearer to the camera it is worse. */
    private static double clutter(Vec3 at, Vec3 face) {
        Minecraft mc = Minecraft.getInstance();
        double all = 0, far = at.distanceTo(face);
        for (double d = -0.3; d < far - 0.35; d += 0.1) {
            Vec3 p = at.lerp(face, d / far);
            BlockPos pos = BlockPos.containing(p);
            // a flame stands a little higher than its candle
            for (BlockPos q : new BlockPos[]{pos, pos.below()}) {
                BlockState state = mc.level.getBlockState(q);
                if (state.isAir() || state.isCollisionShapeFullBlock(mc.level, q)) continue;
                var shape = state.getShape(mc.level, q);
                if (shape.isEmpty()) continue;
                boolean lit = state.getLightEmission(mc.level, q) > 0;
                AABB box = shape.bounds().move(q).inflate(0.1, 0, 0.1).expandTowards(0, lit ? 0.38 : state.getBlock() instanceof FlowerPotBlock ? 0.6 : 0.04, 0);
                if (box.contains(p)) all += 1.6 - d / far;
            }
        }
        return all;
    }

    private static Vec3 way(float yaw) {
        return Vec3.directionFromRotation(0, yaw);
    }

    /** The side from which one sees furthest. */
    private static float side(Vec3 middle, float yaw, double high, double far) {
        float best = yaw + 90;
        double most = -1;
        for (float turn : new float[]{78, -78, 100, -100, 58, -58, 122, -122}) {
            double r = reach(middle, middle.add(way(yaw + turn).scale(far)).add(0, high, 0)) - Math.abs(Math.abs(turn) - 78) * 0.006;
            if (r > most) {
                most = r;
                best = yaw + turn;
            }
        }
        return best;
    }

    private static Vec3 eyes(int entity, float partial) {
        Entity e = Minecraft.getInstance().level.getEntity(entity);
        return e == null ? null : e.getEyePosition(partial);
    }

    // ---- the shots

    /** Both of them and what is on the table. In a small room from higher up, where there is always some more space. */
    static void wide(Vec3 middle, float yaw, boolean ground) {
        // what is looked at, and a point over the plates from where nothing may stand in the way
        Vec3 to = middle.add(0, ground ? 0.35 : 0.8, 0), over = middle.add(0, ground ? 0.6 : 1.45, 0);
        double far = ground ? 3.1 : 3.3, best = -1, high = 0.7;
        float side = yaw + 90;
        for (double h : new double[]{0.7, 1.25, 1.8}) {
            float s = side(over, yaw, h - 0.4, far);
            double r = reach(over, over.add(way(s).scale(far)).add(0, h - 0.4, 0)) - h * 0.35;
            if (r <= best) continue;
            best = r;
            high = h;
            side = s;
        }
        float from = side;
        double up = high;
        cut((t, _) -> aim(over, over.add(way(from + Mth.sin(t * 0.008F) * 7).scale(far - Math.min(0.5, t * 0.0016))).add(0, up - 0.4, 0), to));
    }

    /** Over the shoulder of one to the face of the other one, from the side where there is room. */
    static void face(int from, int who, float yaw, boolean ground, boolean right) {
        Vec3 a = eyes(from, 0), b = eyes(who, 0);
        double best = -100, chosen = 0, high = 0.2;
        if (a != null && b != null) for (double up : new double[]{0.2, 0.55}) for (double side : right ? new double[]{0.7, -0.7, 0.4, -0.4, 1.05, -1.05} : new double[]{-0.7, 0.7, -0.4, 0.4, -1.05, 1.05}) {
            Vec3 face = sunk(b, ground), from1 = shoulder(a, face, side, up, 0);
            double r = reach(face, from1);
            r -= clutter(face.add(from1.subtract(face).normalize().scale(Math.max(0.3, r))), face) * 0.2 + up * 0.3;
            // the first one that is as good as any
            if (r <= best + 0.12) continue;
            best = r;
            chosen = side;
            high = up;
        }
        double side = chosen, up = high;
        cut((t, partial) -> {
            Vec3 one = eyes(from, partial), two = eyes(who, partial);
            if (one == null || two == null) return null;
            Vec3 face = sunk(two, ground);
            return aim(face, shoulder(one, face, side, up, t), face.subtract(0, 0.44, 0));
        });
    }

    private static Vec3 sunk(Vec3 eyes, boolean ground) {
        return eyes.subtract(0, ground ? 0.62 : 0.16, 0);
    }

    private static Vec3 shoulder(Vec3 from, Vec3 face, double side, double up, float t) {
        Vec3 way = face.subtract(from).horizontal().normalize();
        return face.subtract(way.scale(1.72 - Math.min(0.16, t * 0.001))).add(new Vec3(-way.z, 0, way.x).scale(side)).add(0, up, 0);
    }

    /** From there to a point under a face that has to be seen from there, with nothing between. */
    @Nullable
    private static Shot aim(Vec3 face, Vec3 from, Vec3 to) {
        double far = reach(face, from);
        if (far < 1.15) return null;
        Vec3 at = face.add(from.subtract(face).normalize().scale(far)), look = to.subtract(at);
        return new Shot(at, (float) Math.toDegrees(Math.atan2(-look.x, look.z)), (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())));
    }

    /** Somebody at a table with many, seen from over the plates. */
    static void portrait(int who, float turn) {
        float best = turn;
        double high = 0.24;
        if (Minecraft.getInstance().level.getEntity(who) instanceof LivingEntity e) {
            Vec3 face = e.getEyePosition(0).subtract(0, 0.12, 0);
            double most = -100;
            for (double up : new double[]{0.24, 0.6}) for (float w : new float[]{turn, -turn, turn * 2.2F, -turn * 2.2F, turn * 3.4F, -turn * 3.4F}) {
                Vec3 from = lean(e, face, w, up, 0);
                double r = reach(face, from);
                r -= clutter(face.add(from.subtract(face).normalize().scale(Math.max(0.3, r))), face) * 0.2 + up * 0.3 + Math.abs(w) * 0.004;
                if (r <= most + 0.05) continue;
                most = r;
                best = w;
                high = up;
            }
        }
        float w = best;
        double up = high;
        cut((t, partial) -> {
            if (!(Minecraft.getInstance().level.getEntity(who) instanceof LivingEntity e)) return null;
            Vec3 face = e.getEyePosition(partial).subtract(0, 0.12, 0);
            return aim(face, lean(e, face, w, up, t), face.subtract(0, 0.4, 0));
        });
    }

    private static Vec3 lean(LivingEntity e, Vec3 face, float turn, double up, float t) {
        return face.add(way(e.yBodyRot + turn).scale(1.7 - Math.min(0.15, t * 0.001))).add(0, up, 0);
    }

    /** Two backs and a great sky. */
    static void sky(Vec3 middle, float yaw) {
        cut((t, _) -> {
            Vec3 to = middle.add(0, 1.25 + Math.min(0.9, t * 0.006), 0).add(way(yaw).scale(2));
            return look(middle.subtract(way(yaw + 9).scale(2.7)).add(0, 0.85, 0), to, 1.4);
        });
    }

    /** From the front, for those who sit side by side. */
    static void faces(Vec3 middle, float yaw) {
        cut((t, _) -> look(middle.add(way(yaw + 24 + Mth.sin(t * 0.009F) * 6).scale(2.6)).add(0, 0.95, 0), middle.add(0, 0.42, 0), 1.1));
    }

    /** Two who stand close to each other. */
    static void close(int one, int two, double far) {
        Minecraft mc = Minecraft.getInstance();
        Entity a = mc.level.getEntity(one), b = mc.level.getEntity(two);
        if (a == null || b == null) return;
        Vec3 w = b.position().subtract(a.position());
        float yaw = (float) Math.toDegrees(Math.atan2(-w.x, w.z));
        Vec3 first = a.position().add(b.position()).scale(0.5).add(0, 1.25, 0);
        float side = side(first, yaw, 0.25, far);
        cut((t, partial) -> {
            Vec3 pa = a.getPosition(partial), pb = b.getPosition(partial), to = pa.add(pb).scale(0.5).add(0, 1.22, 0);
            return look(to.add(way(side + t * 0.07F).scale(far - Math.min(0.7, t * 0.006))).add(0, 0.25, 0), to, 1.2);
        });
    }

    /** Around two who dance. */
    static void around(Vec3 middle) {
        Vec3 to = middle.add(0, 1.15, 0);
        float side = side(to, Minecraft.getInstance().player.getYRot(), 0.9, 3.6);
        cut((t, _) -> look(to.add(way(side + Mth.sin(t * 0.006F) * 38).scale(3.6)).add(0, 0.9, 0), to, 1.4));
    }
}
