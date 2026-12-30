package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Fields, animals, trees, lamps and all the small things between the houses. */
final class Green {
    /** how a tree grows */
    enum Tree {ROUND, CONE, WIDE, GREAT}

    private final Site site;
    private final Plan plan;
    private final Land land;
    private final RandomSource dice;
    private final Style s;

    Green(Site site) {
        this.site = site;
        this.plan = site.plan;
        this.land = site.land;
        this.dice = site.dice;
        this.s = site.style;
    }

    // ---- plots of land

    /** a fenced field with a ditch in the middle */
    boolean field(Taste taste) {
        int w = 11 + this.dice.nextInt(3) * 2, d = 11 + this.dice.nextInt(3), door = w / 2;
        Lot lot = this.site.lot(w, d, door, 1, 4, 6, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        String[] crops = {"wheat[age=7]", "carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]", "wheat[age=5]"};
        String a = crops[this.dice.nextInt(crops.length)], c = crops[this.dice.nextInt(crops.length)];
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            boolean rim = x == 0 || z == 0 || x == w - 1 || z == d - 1;
            for (int y = 1; y <= 3; y++) b.air(x, y, z);
            if (rim) {
                b.set(x, 0, z, "grass_block");
                b.set(x, 1, z, z == d - 1 && x == door ? Kit.facing(Kit.of(this.s.gate), Kit.S) : Kit.of(this.s.fence));
            } else if (x == door && z > 1) b.set(x, 0, z, "dirt_path");
            else if (x == 3 && z > 1 && z < d - 2 || x == w - 4 && z > 1 && z < d - 2) b.set(x, 0, z, "water");
            else {
                b.set(x, 0, z, "farmland[moisture=7]");
                b.set(x, 1, z, x < door ? a : c);
            }
        }
        b.set(door, 0, 1, "dirt_path");
        // somebody of straw keeps the birds away
        b.set(door, 0, 2, "dirt_path");
        int sx = door - 2, sz = d / 2;
        b.set(sx, 0, sz, "dirt");
        b.set(sx, 1, sz, this.s.fence);
        b.set(sx, 2, sz, "hay_block");
        b.set(sx, 3, sz, "carved_pumpkin[facing=south]");
        b.set(w - 2, 0, d - 2, "dirt");
        b.set(w - 2, 1, d - 2, "composter[level=6]");
        this.site.post(b.pos(door, 1, d / 2), Job.FARMER, 6, -1);
        if (this.dice.nextBoolean()) this.site.post(b.pos(door, 1, 2), Job.FARMER, 13, -1);
        return true;
    }

    /** a pen with animals and a shed */
    boolean pen(Taste taste) {
        int w = 10 + this.dice.nextInt(3), d = 9, door = w / 2;
        Lot lot = this.site.lot(w, d, door, 1, 3, 6, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            for (int y = 1; y <= 3; y++) b.air(x, y, z);
            boolean rim = x == 0 || z == 0 || x == w - 1 || z == d - 1;
            if (rim) b.set(x, 1, z, z == d - 1 && x == door ? Kit.facing(Kit.of(this.s.gate), Kit.S) : Kit.of(this.s.fence));
            else if (this.dice.nextInt(5) == 0) b.set(x, 0, z, "coarse_dirt");
        }
        for (int x = 0; x <= 4; x++) for (int z = 0; z <= 3; z++) {
            if ((x == 0 || x == 4) && (z == 0 || z == 3)) for (int y = 1; y <= 2; y++) b.set(x, y, z, this.s.fence);
            b.slab(x, 3, z, this.s.roof, false);
        }
        b.set(1, 1, 1, "hay_block");
        b.set(w - 2, 1, 1, "water_cauldron[level=3]");
        String[] kinds = {"cow", "sheep", "pig", "chicken", "goat"};
        String kind = kinds[this.dice.nextInt(kinds.length)];
        for (int i = 0; i < 3; i++) this.plan.beasts.add(new Plan.Beast(b.pos(3 + i * 2, 1, 4 + i % 2 * 2), kind));
        this.site.post(b.pos(door, 1, d - 3), Job.TAMER, 11, -1);
        return true;
    }

    // ---- small things

    /** A free piece of ground anywhere, that is flat enough. @return a brush with its zero in a corner, or null */
    Brush nook(int w, int d, double close, double far) {
        this.land.count();
        for (int t = 0; t < 60; t++) {
            double a = this.dice.nextDouble() * Math.PI * 2, r = close + Math.sqrt(this.dice.nextDouble()) * (far - close);
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            boolean side = this.dice.nextBoolean();
            int pw = side ? d : w, pd = side ? w : d;
            if (!this.land.room(x - 1, z - 1, x + pw, z + pd)) continue;
            float low = 1e9F, high = -1e9F;
            boolean street = false;
            for (int i = -4; i < pw + 4; i++) for (int j = -4; j < pd + 4; j++) {
                if (this.land.use(x + i, z + j) != Land.FREE) street = true;
                if (i < 0 || j < 0 || i >= pw || j >= pd) continue;
                float h = this.land.soft(x + i, z + j);
                low = Math.min(low, h);
                high = Math.max(high, h);
                if (this.land.wet(x + i, z + j)) high = 1e9F;
            }
            if (!street || high - low > 1.6) continue;
            int pad = Math.round((low + high) / 2);
            for (int i = 0; i < pw; i++) for (int j = 0; j < pd; j++) this.land.pad(x + i, z + j, pad, Land.PROP);
            return side ? new Brush(this.plan, x + pw - 1, pad, z, Rotation.CLOCKWISE_90) : new Brush(this.plan, x, pad, z, Rotation.NONE);
        }
        return null;
    }

    void things(int count, double far) {
        for (int i = 0; i < count; i++) switch (i % 9) {
            case 0 -> this.cart(this.nook(5, 3, 12, far));
            case 1 -> this.hay(this.nook(3, 3, 20, far));
            case 2 -> this.line(this.nook(6, 2, 16, far));
            case 3, 4 -> this.garden(this.nook(5, 4, 14, far));
            case 5 -> this.wood(this.nook(4, 2, 16, far));
            case 6 -> this.bench(this.nook(3, 1, 12, far));
            case 7 -> this.well(this.nook(5, 5, 24, far));
            default -> this.hives(this.nook(4, 2, 24, far));
        }
    }

    private void cart(Brush b) {
        if (b == null) return;
        b.set(0, 1, 1, this.s.fence);
        b.slab(1, 1, 1, this.s.dark + "_planks", true);
        b.slab(2, 1, 1, this.s.dark + "_planks", true);
        b.slab(3, 1, 1, this.s.dark + "_planks", true);
        for (int x = 1; x <= 3; x += 2) for (int z = 0; z <= 2; z += 2) b.shutter(x, 1, z, this.s.dark + "_trapdoor", z == 0 ? Kit.N : Kit.S, true, false);
        b.set(2, 2, 1, "hay_block");
        b.set(3, 2, 1, this.dice.nextBoolean() ? "barrel[facing=up]" : "pumpkin");
        b.set(1, 2, 1, "hay_block[axis=x]");
    }

    private void hay(Brush b) {
        if (b == null) return;
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) for (int y = 1; y <= 3; y++) if (this.dice.nextInt(y == 3 ? 3 : 6) > (y == 1 ? -1 : 0) && (y < 3 || x == 1 || z == 1)) b.set(x, y, z, this.dice.nextBoolean() ? "hay_block" : "hay_block[axis=x]");
    }

    private void line(Brush b) {
        if (b == null) return;
        for (int y = 1; y <= 3; y++) {
            b.set(0, y, 0, this.s.fence);
            b.set(5, y, 0, this.s.fence);
        }
        for (int x = 1; x <= 4; x++) {
            b.set(x, 3, 0, this.s.dark + "_planks");
            if (this.dice.nextInt(4) > 0) b.set(x, 3, 1, Kit.facing(Kit.of(this.site.any(this.s.rugs) + "_wall_banner"), Kit.S));
        }
    }

    private void garden(Brush b) {
        if (b == null) return;
        for (int x = 0; x < 5; x++) for (int z = 0; z < 4; z++) {
            boolean rim = x == 0 || z == 0 || x == 4 || z == 3;
            if (rim) b.set(x, 1, z, (x + z) % 2 == 0 && this.dice.nextInt(5) > 0 ? Kit.with(this.site.mix(this.s.bush).at(x, 1, z), "persistent", "true") : Kit.of(this.s.fence));
            else {
                String f = this.site.any(this.s.flowers);
                if (this.s.turf.equals("grass_block")) {
                    b.set(x, 0, z, "grass_block");
                    b.set(x, 1, z, f);
                } else b.set(x, 1, z, f.equals("dead_bush") || f.equals("short_dry_grass") ? f : "potted_" + f);
            }
        }
        b.set(2, 1, 3, Kit.facing(Kit.of(this.s.gate), Kit.S));
    }

    private void wood(Brush b) {
        if (b == null) return;
        String log = this.s.trunk.endsWith("_log") ? this.s.trunk : "oak_log";
        for (int x = 0; x < 4; x++) for (int y = 1; y <= 2; y++) if (y == 1 || x == 1 || x == 2) b.set(x, y, 0, log + "[axis=z]");
        b.set(3, 1, 1, log);
    }

    private void bench(Brush b) {
        if (b == null) return;
        for (int x = 0; x < 3; x++) b.stairs(x, 1, 0, this.s.wood + "_planks", Kit.N, false);
    }

    private void well(Brush b) {
        if (b == null) return;
        Paint foot = this.site.foot();
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) {
            boolean rim = x == 0 || z == 0 || x == 4 || z == 4, ring = !rim && !(x == 2 && z == 2);
            b.set(x, 0, z, ring || !rim ? foot.at(x, 0, z) : this.site.mix(this.s.path).at(x, 0, z));
            if (ring) b.set(x, 1, z, foot.at(x, 1, z));
            if (!rim) for (int y = -3; y < 0; y++) b.set(x, y, z, ring ? foot.at(x, y, z) : Kit.of("water"));
        }
        b.set(2, -4, 2, foot.at(2, -4, 2));
        b.set(2, 0, 2, "water");
        b.set(2, 1, 2, "air");
        for (int x = 1; x <= 3; x += 2) for (int z = 1; z <= 3; z += 2) for (int y = 2; y <= 3; y++) b.set(x, y, z, this.s.fence);
        for (int x = 1; x <= 3; x++) for (int z = 1; z <= 3; z++) b.slab(x, 4, z, x == 2 && z == 2 ? this.s.rake : this.s.roof, x == 2 && z == 2);
        b.set(2, 3, 2, "iron_chain");
    }

    private void hives(Brush b) {
        if (b == null) return;
        for (int x = 0; x < 4; x++) {
            b.set(x, 1, 0, this.s.dark + "_slab[type=top]");
            if ((x & 1) == 0) b.set(x, 2, 0, "beehive[facing=south,honey_level=" + this.dice.nextInt(6) + "]");
        }
        b.set(1, 1, 1, this.s.flowers.getFirst());
    }

    // ---- once the ground is settled

    /** lamps along the streets */
    void lamps(int apart) {
        int r = this.land.radius;
        List<BlockPos> all = new ArrayList<>(), some = new ArrayList<>();
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (this.site.open(x, z)) for (Direction f : Kit.SIDES)
            if (this.land.use(x + f.getStepX(), z + f.getStepZ()) == Land.STREET && Math.abs(this.land.level(x, z) - this.land.level(x + f.getStepX(), z + f.getStepZ())) <= 1) {
                all.add(new BlockPos(x, this.land.level(x, z), z));
                break;
            }
        java.util.Collections.shuffle(all, new java.util.Random(this.dice.nextLong()));
        for (BlockPos p : all) {
            boolean close = false;
            for (BlockPos o : some) if (o.distSqr(p) < apart * apart) close = true;
            for (BlockPos o : this.site.doors) if (Math.abs(o.getX() - p.getX()) + Math.abs(o.getZ() - p.getZ()) < 3) close = true;
            for (Site.Post o : this.site.posts) if (o.at().distSqr(p.above()) < 3) close = true;
            for (int y = 1; y <= 5; y++) if (!this.plan.free(p.getX(), p.getY() + y, p.getZ())) close = true;
            if (close) continue;
            some.add(p);
            this.lamp(p.getX(), p.getY(), p.getZ());
        }
    }

    void lamp(int x, int y, int z) {
        this.plan.set(x, y + 1, z, Kit.of(this.s.rail));
        this.plan.set(x, y + 2, z, Kit.of(this.s.post));
        this.plan.set(x, y + 3, z, Kit.of(this.s.post));
        if (this.s.shade == null) this.plan.set(x, y + 4, z, Kit.of(this.s.lamp));
        else {
            // a big glowing lamp between shutters
            this.plan.set(x, y + 4, z, Kit.of("shroomlight"));
            for (Direction f : Kit.SIDES) if (this.plan.free(x + f.getStepX(), y + 4, z + f.getStepZ())) this.plan.set(x + f.getStepX(), y + 4, z + f.getStepZ(), Kit.of(this.s.shade + "_trapdoor[open=true,facing=" + f.getSerializedName() + "]"));
            this.plan.set(x, y + 5, z, Kit.of(this.s.shade + "_slab"));
        }
        this.land.use(x, z, Land.PROP);
    }

    /** Trees between the houses. @param dense from 0 to 1 */
    /** where trees would help somebody over a wall, or null */
    java.util.function.@org.jspecify.annotations.Nullable BiPredicate<Integer, Integer> bare;

    void trees(double dense, double far, Tree... kinds) {
        int r = (int) far;
        List<BlockPos> some = new ArrayList<>();
        for (int t = 0; t < far * far * 0.12; t++) {
            int x = this.dice.nextInt(r * 2 + 1) - r, z = this.dice.nextInt(r * 2 + 1) - r;
            if (Math.hypot(x, z) > far || this.plan.noise(x * 0.05, 9, z * 0.05) > dense + 0.12 || this.land.near(x, z) > 9 || !this.clear(x, z, 3) || this.land.wet(x, z) || this.bare != null && this.bare.test(x, z)) continue;
            boolean close = false;
            for (BlockPos o : some) if (o.distSqr(new BlockPos(x, 0, z)) < 30) close = true;
            if (close) continue;
            some.add(new BlockPos(x, 0, z));
            Tree kind = kinds[this.dice.nextInt(kinds.length)];
            if (kind == Tree.GREAT && !this.clear(x, z, 6)) kind = kinds[0] == Tree.GREAT ? Tree.ROUND : kinds[0];
            this.tree(x, this.land.level(x, z), z, kind);
        }
    }

    /** no house within that distance, no street right here */
    boolean clear(int x, int z, int reach) {
        for (int a = -reach; a <= reach; a++) for (int c = -reach; c <= reach; c++) {
            byte use = this.land.use(x + a, z + c);
            if (use == Land.HOUSE || use == Land.PROP || use == Land.WALL || use == Land.KEEP || use != Land.FREE && Math.max(Math.abs(a), Math.abs(c)) <= 1) return false;
        }
        return true;
    }

    /** leaves go only where there is nothing */
    private void leaf(double x, double y, double z, BlockState leaf) {
        int px = Mth.floor(x + 0.5), py = Mth.floor(y + 0.5), pz = Mth.floor(z + 0.5);
        if (this.plan.get(px, py, pz) == null && this.land.use(px, pz) != Land.HOUSE) this.plan.set(px, py, pz, leaf);
    }

    void tree(int x, int y, int z, Tree kind) {
        BlockState trunk = Kit.of(this.s.trunk.equals("azalea") ? "oak_log" : this.s.trunk), leaf = Kit.with(Kit.of(this.s.leaf), "persistent", "true");
        this.land.use(x, z, Land.PROP);
        this.tree(x, y, z, kind, trunk, leaf);
    }

    void tree(int x, int y, int z, Tree kind, BlockState trunk, BlockState leaf) {
        RandomSource d = this.dice;
        switch (kind) {
            case ROUND -> {
                int tall = 3 + d.nextInt(3);
                double r = 2.5 + d.nextDouble() * 0.9;
                for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) for (int c = -3; c <= 3; c++) if (Math.sqrt(a * a + b * b * 1.3 + c * c) + this.plan.noise(x + a * 0.8, b * 0.8, z + c * 0.8) * 0.9 <= r) this.leaf(x + a, y + tall + b + 1, z + c, leaf);
                for (int i = 1; i <= tall + 1; i++) this.plan.set(x, y + i, z, trunk);
            }
            case CONE -> {
                int tall = 8 + d.nextInt(5);
                for (int i = 2; i <= tall + 1; i++) {
                    double r = (tall + 1 - i) * 0.30 + (i % 2 == 0 ? 0.9 : 0);
                    for (int a = -4; a <= 4; a++) for (int c = -4; c <= 4; c++) if (Math.hypot(a, c) <= Math.min(3.4, r)) this.leaf(x + a, y + i, z + c, leaf);
                }
                this.leaf(x, y + tall + 2, z, leaf);
                for (int i = 1; i <= tall; i++) this.plan.set(x, y + i, z, trunk);
            }
            case WIDE -> {
                int tall = 5 + d.nextInt(3), dx = d.nextInt(3) - 1, dz = d.nextInt(3) - 1;
                for (int i = 1; i <= tall; i++) this.plan.set(x + (i > 3 ? dx : 0), y + i, z + (i > 3 ? dz : 0), trunk);
                // the bend has no gap
                this.plan.set(x + dx, y + 3, z, trunk);
                this.plan.set(x + dx, y + 4, z, trunk);
                if (dx == 0) this.plan.set(x, y + 3, z + dz, trunk);
                for (int a = -4; a <= 4; a++) for (int c = -4; c <= 4; c++) {
                    if (Math.hypot(a, c) <= 3.6) this.leaf(x + dx + a, y + tall + 1, z + dz + c, leaf);
                    if (Math.hypot(a, c) <= 2) this.leaf(x + dx + a, y + tall + 2, z + dz + c, leaf);
                }
            }
            case GREAT -> {
                int tall = 9 + d.nextInt(4);
                for (int a = 0; a < 7; a++) {
                    double t = d.nextDouble() * Math.PI * 2, out = a == 0 ? 0 : 3 + d.nextDouble() * 2, h = tall - d.nextInt(4) + (a == 0 ? 2 : 0);
                    double ex = x + Math.cos(t) * out, ez = z + Math.sin(t) * out;
                    for (int i = 0; i <= 8; i++) this.leaf(Mth.lerp(i / 8.0, x, ex), Mth.lerp(i / 8.0, y + tall - 5, y + h), Mth.lerp(i / 8.0, z, ez), trunk);
                    for (int i = -3; i <= 3; i++) for (int j = -2; j <= 2; j++) for (int k = -3; k <= 3; k++) if (Math.sqrt(i * i + j * j * 2 + k * k) + this.plan.noise(ex + i * 0.7, j, ez + k * 0.7) * 0.8 < 3) this.leaf(ex + i, y + h + 1 + j, ez + k, leaf);
                }
                for (int i = 1; i <= tall; i++) this.plan.set(x, y + i, z, trunk);
                for (Direction f : Kit.SIDES) if (d.nextBoolean() && this.plan.get(x + f.getStepX(), y + 1, z + f.getStepZ()) == null) this.plan.set(x + f.getStepX(), y + 1, z + f.getStepZ(), trunk);
            }
        }
    }

    /** grass, flowers and bushes on what is left */
    void weeds(double grass, double flowers) {
        int r = this.land.radius;
        boolean dry = !this.s.turf.equals("grass_block");
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (this.land.near(x, z) > 4 || !this.site.open(x, z) || this.land.wet(x, z)) continue;
            int y = this.land.level(x, z);
            boolean wall = false;
            for (Direction f : Kit.SIDES) wall |= this.land.use(x + f.getStepX(), z + f.getStepZ()) == Land.HOUSE;
            double n = this.plan.chance(x, 3, z, 1000) / 1000.0, patch = this.plan.noise(x * 0.12, 5, z * 0.12);
            if (wall && n < 0.10 && this.doorFar(x, z)) this.plan.set(x, y + 1, z, Kit.with(this.site.mix(this.s.bush).at(x, y, z), "persistent", "true"));
            else if (n < flowers * (patch > 0.6 ? 3 : 0.5)) {
                String f = this.s.flowers.get(this.plan.chance(x / 5, 1, z / 5, this.s.flowers.size()));
                if (!dry || f.equals("dead_bush") || f.equals("short_dry_grass")) this.plan.set(x, y + 1, z, Kit.of(f));
            } else if (n > 1 - grass) this.plan.set(x, y + 1, z, Kit.of(dry ? "short_dry_grass" : n > 1 - grass / 5 ? "fern" : "short_grass"));
        }
    }

    private boolean doorFar(int x, int z) {
        for (BlockPos o : this.site.doors) if (Math.abs(o.getX() - x) + Math.abs(o.getZ() - z) < 3) return false;
        return true;
    }
}
