package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws one building in its own coordinates: x along the front, z from the back to the front, which looks to the south; height 0
 * is the ground, where the floor goes. It turns all that to where the building stands.
 */
final class Brush {
    final Plan plan;
    final int ox, oy, oz;
    final Rotation turn;

    Brush(Plan plan, int ox, int oy, int oz, Rotation turn) {
        this.plan = plan;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.turn = turn;
    }

    /** another one whose zero is somewhere else */
    Brush at(int x, int y, int z) {
        BlockPos p = this.pos(x, y, z);
        return new Brush(this.plan, p.getX(), p.getY(), p.getZ(), this.turn);
    }

    /** turned besides around its zero */
    Brush turned(Rotation more) {
        return new Brush(this.plan, this.ox, this.oy, this.oz, this.turn.getRotated(more));
    }

    int px(int x, int z) {
        return this.ox + switch (this.turn) {
            case NONE -> x;
            case CLOCKWISE_90 -> -z;
            case CLOCKWISE_180 -> -x;
            case COUNTERCLOCKWISE_90 -> z;
        };
    }

    int pz(int x, int z) {
        return this.oz + switch (this.turn) {
            case NONE -> z;
            case CLOCKWISE_90 -> x;
            case CLOCKWISE_180 -> -z;
            case COUNTERCLOCKWISE_90 -> -x;
        };
    }

    /** in the coordinates of the plan */
    BlockPos pos(int x, int y, int z) {
        return new BlockPos(this.px(x, z), this.oy + y, this.pz(x, z));
    }

    void set(int x, int y, int z, BlockState state) {
        this.plan.set(this.px(x, z), this.oy + y, this.pz(x, z), state.rotate(this.turn));
    }

    void set(int x, int y, int z, String text) {
        this.set(x, y, z, Kit.of(text));
    }

    /** only where there is nothing yet */
    void fill(int x, int y, int z, BlockState state) {
        if (this.free(x, y, z)) this.set(x, y, z, state);
    }

    void air(int x, int y, int z) {
        this.set(x, y, z, Kit.AIR);
    }

    /** as it stands in the plan, turned */
    BlockState get(int x, int y, int z) {
        return this.plan.get(this.px(x, z), this.oy + y, this.pz(x, z));
    }

    boolean free(int x, int y, int z) {
        return this.plan.free(this.px(x, z), this.oy + y, this.pz(x, z));
    }

    boolean solid(int x, int y, int z) {
        return this.plan.solid(this.px(x, z), this.oy + y, this.pz(x, z));
    }

    // ---- shapes

    void box(int x0, int y0, int z0, int x1, int y1, int z1, Paint paint) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) this.set(x, y, z, paint.at(x, y, z));
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, String mix) {
        this.box(x0, y0, z0, x1, y1, z1, this.plan.mix(mix));
    }

    void clear(int x0, int y0, int z0, int x1, int y1, int z1) {
        this.box(x0, y0, z0, x1, y1, z1, (_, _, _) -> Kit.AIR);
    }

    /** four walls */
    void walls(int x0, int y0, int z0, int x1, int y1, int z1, String mix) {
        Paint paint = this.plan.mix(mix);
        this.box(x0, y0, z0, x1, y1, z0, paint);
        this.box(x0, y0, z1, x1, y1, z1, paint);
        this.box(x0, y0, z0, x0, y1, z1, paint);
        this.box(x1, y0, z0, x1, y1, z1, paint);
    }

    /** a round wall, or a disc if the inner radius is under 0 */
    void drum(double cx, double cz, double inner, double outer, int y0, int y1, Paint paint) {
        for (int x = Mth.floor(cx - outer); x <= cx + outer + 1; x++) for (int z = Mth.floor(cz - outer); z <= cz + outer + 1; z++) {
            double r = Math.hypot(x - cx, z - cz);
            if (r <= outer + 0.3 && r > inner + 0.3) for (int y = y0; y <= y1; y++) this.set(x, y, z, paint.at(x, y, z));
        }
    }

    void drum(double cx, double cz, double inner, double outer, int y0, int y1, String mix) {
        this.drum(cx, cz, inner, outer, y0, y1, this.plan.mix(mix));
    }

    /** an ellipsoid; with some thickness it is hollow */
    void ball(double cx, double cy, double cz, double rx, double ry, double rz, double thick, int from, Paint paint) {
        for (int x = Mth.floor(cx - rx); x <= cx + rx + 1; x++) for (int z = Mth.floor(cz - rz); z <= cz + rz + 1; z++) for (int y = Math.max(from, Mth.floor(cy - ry)); y <= cy + ry + 1; y++) {
            double dx = x - cx, dy = y - cy, dz = z - cz;
            if (sq(dx / rx) + sq(dy / ry) + sq(dz / rz) > 1.02) continue;
            if (thick > 0 && sq(dx / (rx - thick)) + sq(dy / (ry - thick)) + sq(dz / (rz - thick)) < 1) continue;
            this.set(x, y, z, paint.at(x, y, z));
        }
    }

    private static double sq(double v) {
        return v * v;
    }

    /** a line of blocks of some thickness, for ropes, ribs and branches */
    void line(double x0, double y0, double z0, double x1, double y1, double z1, double thick, Paint paint) {
        int n = (int) (Math.max(Math.abs(x1 - x0), Math.max(Math.abs(y1 - y0), Math.abs(z1 - z0))) * 2) + 1;
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, x = Mth.lerp(t, x0, x1), y = Mth.lerp(t, y0, y1), z = Mth.lerp(t, z0, z1);
            int w = Mth.ceil(thick);
            for (int a = -w; a <= w; a++) for (int b = -w; b <= w; b++) for (int c = -w; c <= w; c++) {
                int px = Mth.floor(x + a + 0.5), py = Mth.floor(y + b + 0.5), pz = Mth.floor(z + c + 0.5);
                if (sq(px - x) + sq(py - y) + sq(pz - z) <= sq(thick + 0.5)) this.set(px, py, pz, paint.at(px, py, pz));
            }
        }
    }

    // ---- small things of many buildings

    void slab(int x, int y, int z, String family, boolean top) {
        this.set(x, y, z, Kit.with(Kit.of(Kit.kin(family, "slab")), "type", top ? "top" : "bottom"));
    }

    void stairs(int x, int y, int z, String family, Direction up, boolean hanging) {
        this.set(x, y, z, Kit.with(Kit.facing(Kit.of(Kit.kin(family, "stairs")), up), "half", hanging ? "top" : "bottom"));
    }

    /** @param out where one stands before it */
    void door(int x, int y, int z, String id, Direction out, boolean left) {
        BlockState door = Kit.with(Kit.facing(Kit.of(id), out.getOpposite()), "hinge", left ? "left" : "right");
        this.set(x, y, z, door);
        this.set(x, y + 1, z, Kit.with(door, "half", "upper"));
    }

    /** hangs from the ceiling at that height, some links down */
    void lamp(int x, int y, int z, String id, int links) {
        BlockState lamp = Kit.of(id);
        for (int i = 0; i < links; i++) this.set(x, y - i, z, "iron_chain");
        this.set(x, y - links, z, Kit.with(lamp, "hanging", "true"));
    }

    /** its foot at this block and its head that way */
    BlockPos bed(int x, int y, int z, String color, Direction head) {
        BlockState bed = Kit.facing(Kit.of(color.equals("straw") ? "straw_bed" : color + "_bed"), head);
        this.set(x, y, z, bed);
        this.set(x + head.getStepX(), y, z + head.getStepZ(), Kit.with(bed, "part", "head"));
        return this.pos(x, y, z);
    }

    /** a container with what is in it, facing the room */
    void store(int x, int y, int z, String id, Direction front, String loot) {
        this.set(x, y, z, Kit.facing(Kit.of(id), front));
        this.plan.loot.put(this.pos(x, y, z), loot);
    }

    void shutter(int x, int y, int z, String id, Direction out, boolean open, boolean top) {
        this.set(x, y, z, Kit.with(Kit.with(Kit.facing(Kit.of(id), out), "open", open ? "true" : "false"), "half", top ? "top" : "bottom"));
    }
}
