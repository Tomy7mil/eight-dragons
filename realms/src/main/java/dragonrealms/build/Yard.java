package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import net.minecraft.util.RandomSource;

/** The ground of a house besides the house: beds of leaves and flowers, hens, a tree, a place to sit. Coordinates are those of the plot. */
final class Yard {
    private final Site site;
    private final Brush b;
    private final Style s;
    private final RandomSource dice;

    Yard(Site site, Brush b, Style s) {
        this.site = site;
        this.b = b;
        this.s = s;
        this.dice = site.dice;
    }

    private boolean green() {
        return this.s.turf.equals("grass_block");
    }

    private void ground(int x, int z) {
        this.b.set(x, 0, z, this.s.turf);
        for (int y = 1; y <= 3; y++) if (this.b.get(x, y, z) == null) this.b.air(x, y, z);
    }

    private String flower() {
        for (int i = 0; i < 8; i++) {
            String f = this.site.any(this.s.flowers);
            if (!f.equals("moss_carpet") && !f.equals("torchflower")) return f;
        }
        return "dandelion";
    }

    private void bloom(int x, int z) {
        String f = this.flower();
        if (this.green()) this.b.set(x, 1, z, f);
        else this.b.set(x, 1, z, f.equals("dead_bush") || f.equals("short_dry_grass") ? f : "potted_" + f);
    }

    private static final String[] CROPS = {"wheat[age=7]", "carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]", "wheat[age=4]", "carrots[age=4]"};

    /** a garden behind a fence, with a gate to the street; z1 is the side of the street */
    void draw(int x0, int z0, int x1, int z1) {
        if (x1 - x0 < 2 || z1 - z0 < 2) return;
        Brush b = this.b;
        int gate = (x0 + x1) / 2, w = x1 - x0 + 1;
        boolean hedge = this.green() && this.dice.nextInt(4) == 0, wall = !hedge && this.dice.nextInt(4) == 0;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            this.ground(x, z);
            boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
            if (!rim) continue;
            if (x == gate && z == z1) b.set(x, 1, z, Kit.facing(Kit.of(this.s.gate), Kit.S));
            else if (hedge) b.set(x, 1, z, Kit.with(this.site.mix(this.s.leaf).at(b.px(x, z), 1, b.pz(x, z)), "persistent", "true"));
            else b.set(x, 1, z, wall ? this.s.rail : this.s.fence);
        }
        int kind = this.dice.nextInt(w < 5 ? 3 : 8), i0 = x0 + 1, i1 = x1 - 1, k0 = z0 + 1, k1 = z1 - 1;
        for (int z = k0; z <= k1; z++) b.set(gate, 0, z, this.green() ? "dirt_path" : this.s.trim);
        switch (kind) {
            case 0, 3 -> {   // leaves and roots
                String a = CROPS[this.dice.nextInt(CROPS.length)], c = CROPS[this.dice.nextInt(CROPS.length)];
                for (int x = i0; x <= i1; x++) for (int z = k0; z < k1; z++) {
                    if (x == gate) continue;
                    if (z == (k0 + k1) / 2 && (x == i0 || x == i1)) {
                        b.set(x, 0, z, "water");
                        b.set(x, -1, z, this.s.soil);
                        continue;
                    }
                    b.set(x, 0, z, "farmland[moisture=7]");
                    b.set(x, 1, z, z % 2 == 0 ? a : c);
                }
                b.set(i0, 1, k1, "composter[level=5]");
            }
            case 1 -> {   // flowers
                for (int x = i0; x <= i1; x++) for (int z = k0; z <= k1; z++) if (x != gate && this.dice.nextInt(3) > 0) this.bloom(x, z);
            }
            case 2, 4 -> {   // hens
                for (int x = i0; x <= Math.min(i1, i0 + 1); x++) for (int z = k0; z <= k0 + 1; z++) {
                    b.set(x, 1, z, z == k0 ? "hay_block" : this.s.fence);
                    b.slab(x, 2, z, this.s.roof, false);
                }
                b.set(i1, 1, k1, "composter[level=3]");
                for (int i = 0; i < 2; i++) this.site.plan.beasts.add(new Plan.Beast(b.pos(gate, 1, k1 - i), "chicken"));
            }
            case 5 -> {   // a tree with a bench under it
                int tx = i0 + (i1 - i0) / 2 + 1, tz = (k0 + k1) / 2;
                this.sapling(Math.min(i1, tx), tz);
                for (int x = i0; x <= i1; x++) for (int z = k0; z <= k1; z++) if (b.free(x, 1, z) && x != gate && this.dice.nextInt(6) == 0) this.bloom(x, z);
                if (b.free(i0, 1, k1)) b.stairs(i0, 1, k1, this.s.wood + "_planks", Kit.W, false);
            }
            case 6 -> {   // bees
                for (int z = k0; z <= k1; z += 2) {
                    b.set(i1, 1, z, this.s.dark + "_slab[type=top]");
                    b.set(i1, 2, z, "beehive[facing=west,honey_level=" + this.dice.nextInt(6) + "]");
                }
                for (int x = i0; x < i1; x++) for (int z = k0; z <= k1; z++) if (x != gate && this.dice.nextInt(2) == 0) this.bloom(x, z);
            }
            default -> {   // wood for the winter, and a barrel under the eaves
                for (int x = i0; x <= i1; x++) if (x != gate) for (int y = 1; y <= 1 + this.dice.nextInt(2); y++) b.set(x, y, k0, (this.s.trunk.endsWith("_log") ? this.s.trunk : "oak_log") + "[axis=z]");
                b.set(i1, 1, k1, "water_cauldron[level=3]");
                if (i1 > i0 + 1) b.set(i0, 1, k1, "barrel[facing=up]");
            }
        }
    }

    private void sapling(int x, int z) {
        Brush b = this.b;
        String log = this.s.trunk.equals("azalea") ? "oak_log" : this.s.trunk;
        for (int y = 1; y <= 4; y++) b.set(x, y, z, log);
        for (int a = -2; a <= 2; a++) for (int c = -2; c <= 2; c++) for (int y = 3; y <= 6; y++) {
            double far = Math.sqrt(a * a + c * c + (y - 4.3) * (y - 4.3) * 1.2);
            if (far < 2.3 && b.get(x + a, y, z + c) == null || far < 2.3 && b.free(x + a, y, z + c)) b.set(x + a, y, z + c, Kit.with(Kit.of(this.s.leaf), "persistent", "true"));
        }
    }

    /** flowers or bushes along the front, without a fence */
    void bed(int x0, int z0, int x1, int z1) {
        if (x1 - x0 < 1 || z1 < z0) return;
        boolean fence = z1 - z0 >= 2 && this.dice.nextBoolean();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            this.ground(x, z);
            if (fence && (x == x0 || x == x1 || z == z1)) this.b.set(x, 1, z, this.s.fence);
            else if (this.dice.nextInt(5) < 3 && z < z1) this.bloom(x, z);
        }
    }

    /** paved ground between two wings, open to the street */
    void court(int x0, int z0, int x1, int z1, int door) {
        if (x1 - x0 < 1 || z1 < z0) return;
        Paint square = this.site.mix(this.s.square);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (x == door) continue;
            this.b.set(x, 0, z, square.at(this.b.px(x, z), 0, this.b.pz(x, z)));
            for (int y = 1; y <= 3; y++) if (this.b.get(x, y, z) == null) this.b.air(x, y, z);
        }
        int cx = door - x0 > x1 - door ? x0 + 1 : x1 - 1, cz = (z0 + z1) / 2;
        if (Math.abs(cx - door) < 2) return;
        switch (this.dice.nextInt(4)) {
            case 0 -> {
                this.b.set(cx, 0, cz, this.s.turf);
                this.sapling(cx, cz);
            }
            case 1 -> {
                this.b.set(cx, 1, cz, "barrel[facing=up]");
                this.b.set(cx, 1, cz - 1, "hay_block");
                this.b.set(cx, 2, cz - 1, "hay_block[axis=x]");
            }
            case 2 -> {
                this.b.set(cx, 1, cz, this.s.dark + "_fence");
                this.b.set(cx, 2, cz, this.site.any(this.s.rugs) + "_carpet");
                for (int side = -1; side <= 1; side += 2) this.b.stairs(cx, 1, cz + side, this.s.wood + "_planks", side > 0 ? Kit.S : Kit.N, false);
            }
            default -> {
                this.b.set(cx, 1, cz, "water_cauldron[level=3]");
                this.b.set(cx, 1, z0, this.s.dark + "_slab[type=top]");
            }
        }
    }

    /** what stands in the middle of a yard with walls around, beside the way to the door */
    void middle(int x, int z, int x1, int door) {
        Brush b = this.b;
        if (Math.abs(x - door) < 2) x = door - 2;
        switch (this.dice.nextInt(4)) {
            case 0 -> {
                b.set(x, 0, z, this.s.turf);
                this.sapling(x, z);
            }
            case 1 -> {   // a well
                for (int y = -4; y < 1; y++) b.set(x, y, z, "water");
                b.set(x, -5, z, "cobblestone");
                b.set(x, 1, z, "water_cauldron[level=3]");
                b.set(x, 2, z, "iron_chain");
                b.set(x, 3, z, "iron_chain");
                b.set(x, 4, z, this.s.dark + "_planks");
                for (int y = 1; y <= 4; y++) b.set(x - 1, y, z, this.s.fence);
            }
            case 2 -> {
                b.set(x, 1, z, this.s.rail);
                b.set(x, 2, z, "decorated_pot");
            }
            default -> {
                b.set(x, 0, z, "water");
                b.set(x, -1, z, "cobblestone");
                b.set(x, 1, z, "lily_pad");
            }
        }
        if (door + 2 <= x1) {
            b.set(door + 2, 1, z, "flowering_azalea");
            b.set(door + 2, 0, z, this.green() ? "grass_block" : "dirt");
        }
    }
}
