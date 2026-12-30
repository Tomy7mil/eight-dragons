package dragonrealms.build;

import dragonrealms.build.Abode.Form;
import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** Where people work with their hands: yards, sheds, kilns, folds and orchards. Which of them there are says what a place lives from. */
final class Crafts {
    private final Site site;
    private final Plan plan;
    private final RandomSource dice;
    private final Style s;
    double steep = 4;

    Crafts(Site site) {
        this.site = site;
        this.plan = site.plan;
        this.dice = site.dice;
        this.s = site.style;
    }

    private Lot lot(int w, int d, int door, Taste taste) {
        return this.site.lot(w, d, door, 1, this.steep, 6, taste);
    }

    private int roll(int least, int most) {
        return least + this.dice.nextInt(most - least + 1);
    }

    private String log() {
        return this.s.trunk.endsWith("_log") ? this.s.trunk : "oak_log";
    }

    private String post() {
        return this.s.frame == null ? this.s.dark + "_planks" : this.s.frame;
    }

    private boolean green() {
        return this.s.turf.equals("grass_block");
    }

    private void clear(Brush b, int w, int d, int high, String ground) {
        Paint floor = this.site.mix(ground);
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            b.set(x, 0, z, floor.at(b.px(x, z), 0, b.pz(x, z)));
            for (int y = 1; y <= high; y++) b.air(x, y, z);
        }
    }

    private void fence(Brush b, int w, int d, int gate, int broad, String of) {
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) if (x == 0 || z == 0 || x == w - 1 || z == d - 1) {
            boolean open = z == d - 1 && Math.abs(x - gate) <= broad;
            if (!open) b.set(x, 1, z, of);
            else if (broad == 0) b.set(x, 1, z, Kit.facing(Kit.of(this.s.gate), Kit.S));
        }
    }

    /** a roof on posts, half a block lower with every step from the ridge along x */
    private void shed(Brush b, int x0, int z0, int x1, int z1, int tall) {
        for (int x : new int[]{x0, x1}) for (int z : new int[]{z0, z1}) for (int y = 1; y < tall; y++) b.set(x, y, z, this.post());
        if (x1 - x0 > 7) for (int z : new int[]{z0, z1}) for (int y = 1; y < tall; y++) b.set((x0 + x1) / 2, y, z, this.post());
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            int ring = Math.min(z - z0, z1 - z) + 1, half = tall * 2 + ring;
            boolean rim = x < x0 || x > x1 || ring == 0;
            b.slab(x, half / 2, z, rim ? this.s.rake : this.s.roof, (half & 1) == 1);
        }
        for (int x = x0; x <= x1; x++) for (int z : new int[]{z0, z1}) if (b.free(x, tall, z)) b.set(x, tall, z, Kit.with(Kit.of(this.post()), "axis", "x"));
    }

    private void mound(Brush b, double cx, double cz, double r, double tall, String of) {
        Paint paint = this.site.mix(of);
        for (int x = (int) (cx - r - 1); x <= cx + r + 1; x++) for (int z = (int) (cz - r - 1); z <= cz + r + 1; z++) {
            int h = (int) Math.round(tall * (1 - Math.hypot(x - cx, z - cz) / r) + (this.plan.noise(b.px(x, z) * 0.6, 4, b.pz(x, z) * 0.6) - 0.5) * 1.4);
            for (int y = 1; y <= h; y++) b.set(x, y, z, paint.at(b.px(x, z), y, b.pz(x, z)));
        }
    }

    // ---- fields and beasts

    /** a great roof over the harvest */
    boolean barn(Taste taste) {
        int bw = this.roll(11, 14), bd = this.roll(9, 10), w = bw + 2, d = bd + 2, door = bw / 2 + 1;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = new Abode(this.site, this.s.vary(this.dice), lot, door);
        h.high = 5;
        h.shutters = false;
        h.panes = Abode.Panes.SMALL;
        h.wall = h.upper = this.dice.nextBoolean() ? h.s.dark + "_planks" : h.s.wood + "_planks*2," + h.s.dark + "_planks";
        h.boards = true;
        h.mass(1, 1, bw, bd, 1, true, this.dice.nextBoolean() ? Form.GAMBREL : Form.HALF, h.s.pitch).shell();
        // doors as broad as a cart
        for (int a = -1; a <= 1; a++) for (int y = 1; y <= 3; y++) h.b.air(door + a, y, bd);
        for (int a = -2; a <= 2; a += 4) for (int y = 1; y <= 4; y++) h.b.set(door + a, y, bd, this.post());
        for (int a = -1; a <= 1; a++) h.b.set(door + a, 4, bd, Kit.with(Kit.of(this.post()), "axis", "x"));
        h.b.set(door, 0, d - 1, this.s.trim);
        Room r = h.rooms[0];
        for (int z = bd - 1; z > 1; z--) for (int a = -1; a <= 1; a++) r.keep(door + a, z);
        for (int side = 0; side < 2; side++) for (int x = side == 0 ? 2 : bw - 2; side == 0 ? x <= 3 : x <= bw - 1; x++) for (int z = 2; z <= bd - 2; z++) {
            int tall = this.dice.nextInt(3) + (z < 5 ? 1 : 0);
            if (!r.free(x, z) || r.kept(x, z)) continue;
            for (int y = 1; y <= tall; y++) h.b.set(x, y, z, this.dice.nextBoolean() ? "hay_block" : "hay_block[axis=x]");
            if (tall > 0) r.take(x, z);
        }
        r.barrels("shop_food");
        r.barrels("shop_food");
        r.chest("house_food");
        r.thing("composter[level=6]", false);
        r.work(Job.FARMER, 8, door, 4);
        r.torches(3);
        this.site.building(lot).is("granary");
        return true;
    }

    /** a ring of loose stones with a hut in it, for sheep or goats */
    boolean fold(Taste taste) {
        int r = this.roll(6, 7), w = r * 2 + 1, door = r;
        Lot lot = this.lot(w, w, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        Paint wall = this.site.mix("cobblestone_wall*2,mossy_cobblestone_wall"), ground = this.site.mix(this.s.turf + "*4,coarse_dirt");
        for (int x = 0; x < w; x++) for (int z = 0; z < w; z++) {
            double far = Math.hypot(x - r, z - r);
            if (far > r + 0.4) continue;
            for (int y = 1; y <= 4; y++) b.air(x, y, z);
            b.set(x, 0, z, ground.at(b.px(x, z), 0, b.pz(x, z)));
            if (far > r - 0.7) b.set(x, 1, z, wall.at(b.px(x, z), 1, b.pz(x, z)));
        }
        b.set(r, 1, w - 1, Kit.facing(Kit.of(this.s.gate), Kit.S));
        for (int a = -1; a <= 1; a += 2) b.set(r + a, 1, w - 1, "cobblestone_wall");
        b.air(r, 1, w - 2);
        // half a roof to lie under when it rains
        for (int x = r - 3; x <= r + 3; x++) for (int z = 2; z <= 4; z++) {
            if (z == 4 && (x == r - 3 || x == r + 3 || x == r)) for (int y = 1; y <= 2; y++) b.set(x, y, z, this.s.fence);
            if (z == 2) for (int y = 1; y <= 2; y++) b.set(x, y, z, this.s.dark + "_planks");
            b.slab(x, 3, z, this.s.roof, z == 2);
        }
        b.set(r - 1, 1, 3, "hay_block");
        b.set(r + 2, 1, 3, "water_cauldron[level=3]");
        String kind = this.dice.nextInt(3) == 0 ? "goat" : "sheep";
        for (int i = 0; i < 5; i++) this.plan.beasts.add(new Plan.Beast(b.pos(r - 2 + i, 1, r + 1 + i % 3), kind));
        this.site.post(b.pos(r, 1, w - 4), Job.TAMER, 6, -1);
        this.site.building(lot).is("sheepfold").whole();
        return true;
    }

    /** rows of small trees, or of vines on their stakes */
    boolean orchard(Taste taste) {
        if (!this.green()) return this.vines(taste);
        return this.dice.nextBoolean() ? this.trees(taste) : this.vines(taste);
    }

    private boolean trees(Taste taste) {
        int w = 15, d = 13, door = 7;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 7, "grass_block");
        this.fence(b, w, d, door, 0, this.s.fence);
        String[] kinds = {"oak", "cherry", "azalea"};
        String kind = kinds[this.dice.nextInt(3)];
        for (int i = 0; i < 3; i++) for (int k = 0; k < 2; k++) {
            int x = 3 + i * 4 + (i > 0 && door == 7 ? 1 : 0), z = 3 + k * 5;
            for (int y = 1; y <= 3; y++) b.set(x, y, z, kind.equals("cherry") ? "cherry_log" : "oak_log");
            for (int a = -2; a <= 2; a++) for (int c = -2; c <= 2; c++) for (int y = 3; y <= 5; y++) {
                if (Math.sqrt(a * a + c * c + (y - 3.8) * (y - 3.8) * 1.4) > 2.1 || a == 0 && c == 0 && y == 3) continue;
                b.set(x + a, y, z + c, kind.equals("azalea") ? this.dice.nextBoolean() ? "azalea_leaves[persistent=true]" : "flowering_azalea_leaves[persistent=true]" : kind + "_leaves[persistent=true]");
            }
        }
        b.set(1, 1, d - 2, "barrel[facing=up]");
        b.set(w - 2, 1, d - 2, "composter[level=4]");
        b.set(w - 3, 1, 1, "beehive[facing=south,honey_level=4]");
        this.site.post(b.pos(door, 1, 6), Job.FARMER, 6, -1);
        this.site.building(lot).is("orchard").whole();
        return true;
    }

    private boolean vines(Taste taste) {
        int w = 13, d = 12, door = 6;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 4, this.green() ? "grass_block*2,coarse_dirt" : this.s.turf + "*2," + this.s.soil);
        this.fence(b, w, d, door, 0, this.s.fence);
        Paint leaf = this.site.mix("oak_leaves*2,azalea_leaves,flowering_azalea_leaves");
        for (int z = 2; z < d - 2; z += 2) for (int x = 2; x < w - 2; x++) {
            if (x == door) continue;
            boolean stake = x % 3 == 2;
            b.set(x, 1, z, this.s.dark + "_fence");
            b.set(x, 2, z, stake ? Kit.of(this.s.dark + "_fence") : Kit.with(leaf.at(b.px(x, z), 2, b.pz(x, z)), "persistent", "true"));
        }
        b.set(1, 1, d - 2, "barrel[facing=up]");
        b.set(w - 2, 1, d - 2, "water_cauldron[level=2]");
        this.site.post(b.pos(door, 1, 5), Job.FARMER, 6, -1);
        this.site.building(lot).is("vineyard").whole();
        return true;
    }

    // ---- wood, earth and fire

    /** logs in piles, a pit with a saw over it, and boards that dry */
    boolean sawyard(Taste taste) {
        int w = 17, d = 13, door = 8;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 6, "coarse_dirt*3,podzol,dirt_path*2");
        String log = this.log();
        for (int pile = 0; pile < 2; pile++) for (int y = 1; y <= 3; y++) for (int z = 1 + pile * 6 + y; z <= 6 + pile * 6 - y; z++) for (int x = 1; x <= 5; x++) b.set(x, y, z, log + "[axis=x]");
        // the pit: one saws above and one below
        for (int x = 8; x <= 13; x++) for (int z = 3; z <= 5; z++) {
            boolean rim = x == 8 || x == 13 || z == 3 || z == 5;
            b.set(x, 0, z, rim ? this.s.dark + "_planks" : "air");
            for (int y = -3; y < 0; y++) b.set(x, y, z, rim || y == -3 ? this.site.foot().at(x, y, z) : Kit.AIR);
        }
        b.set(9, -2, 4, "ladder[facing=east]");
        b.set(9, -1, 4, "ladder[facing=east]");
        b.set(9, 0, 4, "ladder[facing=east]");
        for (int x = 9; x <= 13; x++) if (x > 9) b.set(x, 1, 4, "stripped_" + log + "[axis=x]");
        for (int z = 3; z <= 5; z += 2) b.set(11, 1, z, this.s.fence);
        b.set(14, 1, 4, "stonecutter[facing=west]");
        this.shed(b, 11, 8, 15, 11, 4);
        for (int x = 12; x <= 14; x++) for (int y = 1; y <= 2; y++) b.slab(x, y, 9, this.s.wood + "_planks", y == 1);
        b.store(15, 1, 9, "barrel", Kit.W, "house");
        b.set(12, 1, 11, "crafting_table");
        this.site.post(b.pos(10, 1, 6), Job.MINER, 4, -1);
        this.site.post(b.pos(7, 1, 8), Job.HUNTER, 7, -1);
        this.site.building(lot).is("lumber").whole();
        return true;
    }

    /** heaps of wood under earth that smoulder for days */
    boolean charcoal(Taste taste) {
        int w = 13, d = 10, door = 6;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 6, "coarse_dirt*3,gravel,podzol,coal_block");
        for (int i = 0; i < 2; i++) {
            int cx = 3 + i * 6, cz = 3 + i;
            b.ball(cx, 0.4, cz, 2.8, 3.6, 2.8, 0, 1, this.site.mix("coarse_dirt*3,rooted_dirt,packed_mud"));
            b.set(cx, 4, cz, "campfire[lit=true]");
            b.set(cx, 3, cz, "coal_block");
            b.set(cx, 1, cz + 3, "coal_block");
        }
        for (int x = 1; x <= 3; x++) b.set(x, 1, d - 3, this.log() + "[axis=z]");
        b.store(w - 2, 1, d - 3, "barrel", Kit.S, "house");
        this.site.post(b.pos(door, 1, d - 3), Job.MINER, 9, -1);
        this.site.building(lot).is("charcoal").whole();
        return true;
    }

    /** the mine, and what came out of it that nobody wants */
    boolean spoil(Taste taste) {
        int w = 13, d = 12, door = 6;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 6, "gravel*3,cobblestone,coarse_dirt,stone");
        this.mound(b, 3.5, 3.5, 4.2, 4.6, "gravel*3,cobblestone*2,tuff,stone,coal_ore");
        this.mound(b, 9.5, 4.5, 3.4, 3.2, "gravel*2,cobbled_deepslate,tuff,cobblestone");
        // where the ore is washed and molten
        for (int x = 9; x <= 11; x++) b.set(x, 0, 9, "water");
        for (int x = 8; x <= 12; x++) for (int z = 8; z <= 10; z++) if (z != 9 || x == 8 || x == 12) b.set(x, 0, z, "stone_bricks");
        for (int y = 1; y <= 4; y++) b.set(2, y, 9, y == 1 ? "blast_furnace[facing=east,lit=true]" : y == 4 ? "campfire[lit=true]" : "bricks");
        b.set(1, 1, 9, "bricks");
        b.set(2, 1, 8, "bricks");
        b.set(2, 1, 10, "raw_iron_block");
        b.set(12, 1, 11, "raw_copper_block");
        this.site.post(b.pos(4, 1, 9), Job.SMITH, 9, -1);
        this.site.post(b.pos(7, 1, 9), Job.MINER, 8, -1);
        this.site.building(lot).is("smelter").whole();
        return true;
    }

    /** a kiln like a bottle, and pots in rows */
    boolean pottery(Taste taste) {
        int w = 14, d = 11, door = 7;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 10, "packed_mud*2,coarse_dirt,clay,gravel");
        Paint brick = this.site.mix("bricks*4,mud_bricks,granite");
        double[] r = {3, 3, 2.8, 2.4, 1.9, 1.4, 1.2, 1.2};
        for (int y = 0; y < r.length; y++) b.drum(3, 4, r[y] - 1, r[y], y + 1, y + 1, brick);
        b.box(3, 1, 6, 3, 2, 7, (_, _, _) -> Kit.AIR);
        b.set(3, 1, 4, "campfire[lit=true]");
        b.set(3, 3, 7, "brick_stairs[facing=north,half=top]");
        this.shed(b, 8, 2, 12, 5, 4);
        for (int x = 8; x <= 12; x++) if (x % 2 == 1) {
            b.set(x, 1, 2, this.s.dark + "_slab[type=top]");
            b.set(x, 2, 2, "decorated_pot");
        }
        b.set(10, 1, 4, "stonecutter[facing=south]");
        b.set(12, 1, 3, "furnace[facing=west,lit=true]");
        b.store(8, 1, 4, "barrel", Kit.E, "house");
        for (int x = 10; x <= 12; x++) for (int z = 8; z <= 9; z++) b.set(x, 0, z, x == 11 ? "water" : "clay");
        for (int i = 0; i < 3; i++) b.set(1 + i, 1, d - 1, i == 1 ? "flower_pot" : "decorated_pot");
        this.site.post(b.pos(10, 1, 5), Job.MERCHANT, 5, -1);
        this.site.post(b.pos(5, 1, 8), Job.MINER, 12, -1);
        this.site.building(lot).is("pottery").whole();
        return true;
    }

    /** vats of colour, and cloth that dries over the yard */
    boolean dyers(Taste taste) {
        int w = 14, d = 11, door = 6;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 7, this.s.path);
        String[] colours = {"red", "blue", "yellow", "green", "orange", "purple", "cyan", "magenta"};
        for (int i = 0; i < 4; i++) {
            String c = colours[(i + this.dice.nextInt(8)) % 8];
            int x = 1 + i * 3 + (i > 1 ? 1 : 0);
            for (int a = 0; a <= 1; a++) {
                b.set(x + a, 1, 2, "water_cauldron[level=3]");
                b.set(x + a, 0, 2, c + "_terracotta");
                b.set(x + a, 0, 3, c + "_terracotta");
            }
        }
        for (int z = 5; z <= 8; z += 3) {
            for (int x : new int[]{1, w - 2}) for (int y = 1; y <= 4; y++) b.set(x, y, z, this.s.dark + "_fence");
            for (int x = 1; x <= w - 2; x++) b.set(x, 5, z, this.s.dark + "_slab[type=bottom]");
            for (int x = 2; x <= w - 3; x++) {
                if (Math.abs(x - door) <= 1 || x % 4 == 1) continue;
                String c = colours[(x / 4 + z) % 8];
                for (int y = 4; y >= 3 - this.dice.nextInt(2); y--) b.set(x, y, z, c + "_wool");
            }
        }
        b.set(w - 2, 1, 1, "loom[facing=south]");
        b.store(1, 1, 1, "barrel", Kit.S, "shop_cloth");
        this.site.post(b.pos(door, 1, 4), Job.MERCHANT, 5, -1);
        this.site.building(lot).is("dyers").whole();
        return true;
    }

    /** a hut full of smoke, and hides on frames */
    boolean smokehouse(Taste taste, Folk folk) {
        int w = 13, d = 10, door = 6;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 8, "coarse_dirt*2," + this.s.turf + "*2,podzol");
        Paint wall = this.site.mix(this.s.dark + "_planks");
        for (int x = 1; x <= 5; x++) for (int z = 1; z <= 5; z++) for (int y = 1; y <= 4; y++) if (x == 1 || x == 5 || z == 1 || z == 5) b.set(x, y, z, (x == 1 || x == 5) && (z == 1 || z == 5) ? Kit.of(this.post()) : y == 1 ? this.site.foot().at(x, y, z) : wall.at(x, y, z));
        for (int x = 0; x <= 6; x++) for (int z = 0; z <= 6; z++) {
            int ring = Math.min(x, 6 - x);
            if (ring == 3) b.set(x, 7, z, z == 3 ? Kit.of("campfire[lit=true]") : Kit.of(Kit.kin(this.s.roof, "slab")));
            else b.stairs(x, 4 + ring, z, x == 0 || x == 6 || z == 0 || z == 6 ? this.s.rake : this.s.roof, x < 3 ? Kit.E : Kit.W, false);
            if ((z == 1 || z == 5) && x > 0 && x < 6) for (int y = 5; y < 4 + ring; y++) b.set(x, y, z, wall.at(x, y, z));
        }
        b.door(3, 1, 5, this.s.door, Kit.S, false);
        b.set(3, 1, 2, "campfire[lit=true]");
        b.set(2, 1, 2, "smoker[facing=south,lit=true]");
        b.store(4, 1, 2, "barrel", Kit.S, "shop_food");
        for (int z = 2; z <= 4; z++) b.set(2, 3, z, "iron_chain[axis=z]");
        folk.rack(b.at(7, 0, 2));
        folk.rack(b.at(7, 0, 5));
        this.site.post(b.pos(6, 1, 7), Job.HUNTER, 4, -1);
        this.site.building(lot).is("smokehouse").whole();
        return true;
    }

    // ---- arms, roads and trade

    /** sand to fall on, dummies of straw and targets */
    boolean training(Taste taste) {
        int w = this.roll(15, 17), d = 14, door = w / 2;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 5, this.s.path);
        this.fence(b, w, d, door, 1, this.s.fence);
        for (int x = 0; x < w; x += w - 1) for (int z = 0; z < d; z += d - 1) {
            for (int y = 1; y <= 3; y++) b.set(x, y, z, this.post());
            b.set(x, 4, z, this.s.lamp);
        }
        // the ring
        double cx = door, cz = 7;
        b.drum(cx, cz, -1, 4.4, 0, 0, this.site.mix("sand*3,coarse_dirt".replace("sand", this.s.turf.equals("red_sand") ? "red_sand" : "sand")));
        b.drum(cx, cz, 4.4, 5.2, 0, 0, this.s.trim);
        // straw men and targets along the back
        for (int i = 0; i < 4; i++) {
            int x = 2 + i * (w - 5) / 3 + (i > 1 ? 0 : 0);
            if (i % 2 == 0) {
                b.set(x, 1, 1, this.s.fence);
                b.set(x, 2, 1, "hay_block");
                b.set(x, 3, 1, "carved_pumpkin[facing=south]");
            } else {
                b.set(x, 1, 1, "hay_block");
                b.set(x, 2, 1, "target");
            }
        }
        b.set(1, 1, d - 3, "grindstone[face=floor,facing=east]");
        b.set(1, 1, d - 4, "smithing_table");
        b.store(w - 2, 1, d - 4, "barrel", Kit.W, "barracks");
        for (int z = d - 6; z >= 4; z -= 1) if (z % 2 == 0) b.stairs(w - 2, 1, z, this.s.wood + "_planks", Kit.E, false);
        for (int x = 0; x < w; x += w - 1) {
            for (int y = 2; y <= 5; y++) b.set(x, y, 6, this.s.dark + "_fence");
            b.set(x, 6, 6, this.site.any(this.s.rugs) + "_banner[rotation=" + (x == 0 ? 12 : 4) + "]");
        }
        this.site.yard = b.pos(door, 1, 7);
        this.site.post(b.pos(door - 5, 1, 4), Job.GUARD, 5, -1);
        this.site.post(b.pos(door + 5, 1, 5), Job.GUARD, 11, -1);
        this.site.building(lot).is("training_yard").whole();
        return true;
    }

    /** where wagons are loaded: stalls, crates, a fire, and a gate as broad as a cart */
    boolean caravan(Taste taste) {
        int w = 19, d = 16, door = 9;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 6, "dirt_path*2,coarse_dirt*2,gravel".replace("dirt_path", this.green() ? "dirt_path" : this.s.turf));
        Paint wall = this.site.foot();
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) if (x == 0 || z == 0 || x == w - 1 || z == d - 1) {
            if (z == d - 1 && Math.abs(x - door) <= 2) continue;
            b.set(x, 1, z, wall.at(b.px(x, z), 1, b.pz(x, z)));
            b.set(x, 2, z, (x + z) % 4 == 0 ? Kit.of(this.s.rail) : Kit.of(Kit.kin(this.s.step.endsWith("brick") ? this.s.step + "s" : this.s.step, "slab")));
        }
        for (int a = -3; a <= 3; a += 6) {
            for (int y = 1; y <= 5; y++) b.set(door + a, y, d - 1, this.post());
            b.set(door + a, 5, d - 2, Kit.with(Kit.of(this.s.lamp), "hanging", "false"));
            b.set(door + a, 4, d - 2, this.s.dark + "_planks");
        }
        for (int a = -4; a <= 4; a++) b.set(door + a, 6, d - 1, Kit.with(Kit.of(this.post()), "axis", "x"));
        b.set(door, 5, d - 1, Kit.with(Kit.of(this.s.lamp), "hanging", "true"));
        // stalls along the back
        this.shed(b, 1, 1, w - 2, 4, 4);
        for (int x = 1; x <= w - 2; x += 4) if (x > 1 && x < w - 2) for (int z = 2; z <= 3; z++) b.set(x, 1, z, this.s.fence);
        for (int i = 0; i < 4; i++) {
            int x = 2 + i * 4;
            if (i == 3) {
                b.store(x, 1, 1, "chest", Kit.S, "house");
                b.store(x + 1, 1, 1, "barrel", Kit.S, "shop_food");
                b.set(x + 2, 1, 1, "barrel[facing=up]");
                b.set(x + 1, 2, 1, "barrel[facing=south]");
                continue;
            }
            b.set(x, 1, 1, "hay_block");
            b.set(x + 2, 1, 1, "water_cauldron[level=3]");
            this.plan.beasts.add(new Plan.Beast(b.pos(x + 1, 1, 3), this.green() ? i == 0 ? "horse" : "donkey" : i == 0 ? "camel" : "donkey"));
        }
        this.wagon(b.at(2, 0, 7), true);
        this.wagon(b.at(w - 7, 0, 10), this.dice.nextBoolean());
        // the fire of those who wait for the morning
        b.set(w - 5, 1, 7, "campfire[lit=true]");
        for (Direction f : Kit.SIDES) if (f != Kit.W) b.set(w - 5 + f.getStepX() * 2, 1, 7 + f.getStepZ() * 2, "stripped_" + this.log() + "[axis=" + (f.getAxis() == Direction.Axis.X ? "z" : "x") + "]");
        this.site.caravan = b.pos(door, 1, 9);
        this.site.post(b.pos(7, 1, 6), Job.TAMER, 3, -1);
        this.site.post(b.pos(door - 1, 1, 12), Job.MERCHANT, 6, -1);
        this.site.building(lot).is("caravan_yard").whole();
        return true;
    }

    /** a covered wagon, five long and three broad */
    void wagon(Brush b, boolean full) {
        for (int x = 0; x <= 4; x++) for (int z = 0; z <= 2; z++) b.slab(x, 1, z, this.s.dark + "_planks", true);
        for (int x = 0; x <= 4; x += 4) for (int z = -1; z <= 3; z += 4) b.shutter(x == 0 ? 1 : 3, 1, z, this.s.dark + "_trapdoor", z < 0 ? Kit.N : Kit.S, true, false);
        for (int x = 0; x <= 4; x += 2) for (int z = 0; z <= 2; z++) {
            if (z != 1) b.set(x, 2, z, this.s.fence);
            b.set(x, 3, z, z == 1 ? "white_wool" : "white_wool");
        }
        for (int x = 1; x <= 3; x += 2) for (int z = 0; z <= 2; z++) {
            b.set(x, 3, z, "white_wool");
            if (z != 1) b.set(x, 2, z, "light_gray_wool");
        }
        for (int x = 0; x <= 4; x++) b.slab(x, 4, 1, "white_wool", false);
        if (full) {
            b.set(1, 2, 1, "barrel[facing=up]");
            b.set(2, 2, 1, "hay_block");
            b.set(3, 2, 1, "barrel[facing=east]");
        }
        b.set(-1, 1, 1, this.s.fence);
    }

    /** a roof on columns over the stalls of the market */
    boolean marketHall(Taste taste) {
        int w = 17, d = 13, door = 8;
        Lot lot = this.site.lot(w, d, door, 1, this.steep, 3, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 9, this.site.style.square);
        Style s = this.s;
        String post = s.frame == null ? s.trim : s.frame;
        for (int x = 1; x <= w - 2; x += 5) for (int z = 1; z <= d - 2; z += 5) if (z != 6 || x == 1 || x == w - 2 + 0 || x == 16) {
            for (int y = 1; y <= 4; y++) b.set(x, y, z, y == 1 ? Kit.of(s.trim) : Kit.of(post));
        }
        for (int x = 1; x <= w - 2; x++) for (int z = 1; z <= d - 2; z++) if (x == 1 || x == w - 2 || z == 1 || z == d - 2) b.set(x, 5, z, Kit.with(Kit.of(post), "axis", z == 1 || z == d - 2 ? "x" : "z"));
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            int ring = Math.min(Math.min(z, d - 1 - z), Math.min(x, w - 1 - x));
            boolean cap = z == d / 2 && ring == Math.min(6, Math.min(x, w - 1 - x)) && x >= 6 && x <= w - 7;
            int y = 5 + ring;
            Direction up = Math.min(z, d - 1 - z) <= Math.min(x, w - 1 - x) ? z < d / 2 ? Kit.S : Kit.N : x < w / 2 ? Kit.E : Kit.W;
            if (cap) b.slab(x, y, z, s.roof, false);
            else b.stairs(x, y, z, ring == 0 ? s.rake : s.roof, up, false);
        }
        String[] goods = {"shop_food", "shop_cloth", "shop_hunt", "shop_food"}, colours = {"red", "yellow", "blue", "green"};
        for (int i = 0; i < 4; i++) {
            int x = i < 2 ? 3 : w - 6, z = i % 2 == 0 ? 2 : 8;
            for (int a = 0; a < 3; a++) b.set(x + a, 1, z + (i % 2 == 0 ? 2 : 0), s.dark + "_slab[type=top]");
            b.set(x, 2, z + (i % 2 == 0 ? 2 : 0), i % 2 == 0 ? "decorated_pot" : "cake");
            b.set(x + 2, 2, z + (i % 2 == 0 ? 2 : 0), "candle[candles=2,lit=true]");
            int back = i % 2 == 0 ? z : z + 2;
            b.store(x + 1, 1, back, "barrel", i % 2 == 0 ? Kit.S : Kit.N, goods[i]);
            b.set(x + 2, 1, back, "hay_block");
            for (int a = 0; a < 3; a++) b.set(x + a, 0, z + 1, colours[i] + "_wool");
            this.site.post(b.pos(x + 1, 1, z + 1), i == 2 ? Job.HUNTER : i == 0 ? Job.COOK : Job.MERCHANT, 5, -1);
        }
        for (int x = 5; x <= w - 6; x += 6) b.lamp(x, 7, 6, s.lamp, 2);
        this.site.building(lot).is("market_hall").whole();
        return true;
    }

    /** two floors of goods and a beam to pull them up */
    boolean warehouse(Taste taste) {
        int bw = 10, bd = 11, w = bw + 2, d = bd + 3, door = 5;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = new Abode(this.site, this.s.vary(this.dice), lot, door);
        h.shutters = false;
        h.quoins = true;
        h.boards = true;
        h.panes = Abode.Panes.SMALL;
        h.mass(1, 1, bw, bd, 2, false, Form.GABLE, Math.max(1, h.s.pitch)).shell().stairs();
        for (int k = 0; k < h.reached; k++) {
            Room r = h.rooms[k];
            for (int i = 0; i < 4; i++) r.barrels(k == 0 ? "shop_cloth" : "shop_food");
            r.thing("cartography_table", false);
            int[] at = r.middle(2, 2);
            if (at != null) for (int a = 0; a < 2; a++) for (int c = 0; c < 2; c++) for (int y = 0; y < 1 + this.dice.nextInt(2); y++) h.b.set(at[0] + a, r.y + y, at[1] + c, this.dice.nextBoolean() ? "barrel[facing=up]" : "hay_block");
            if (k == 0) r.work(Job.MERCHANT, 6, door, 5);
        }
        if (h.reached > 1) h.rooms[1].bed(false, false);
        else h.rooms[0].bed(false, false);
        // the hoist
        for (int z = bd - 1; z <= bd + 1; z++) h.b.set(6, 9, z, "stripped_" + this.log() + "[axis=z]");
        for (int y = 6; y <= 8; y++) h.b.set(6, y, bd + 1, "iron_chain");
        h.b.set(6, 5, bd + 1, "barrel[facing=up]");
        this.site.building(lot).is("warehouse");
        h.light();
        return true;
    }

    // ---- for everybody

    /** a roof over a long basin where the washing is done and the news are told */
    boolean washhouse(Taste taste) {
        int w = 11, d = 9, door = 5;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 7, this.s.square);
        for (int x = 2; x <= 8; x++) for (int z = 3; z <= 5; z++) {
            boolean rim = x == 2 || x == 8 || z == 3 || z == 5;
            b.set(x, 1, z, rim ? Kit.with(Kit.of(Kit.kin(this.s.step.endsWith("brick") ? this.s.step + "s" : this.s.step, "slab")), "type", "top") : Kit.of("water"));
            b.set(x, 0, z, this.s.trim);
            if (rim) b.set(x, 1, z, this.s.trim);
        }
        this.shed(b, 1, 2, 9, 6, 4);
        for (int z = 3; z <= 5; z += 2) b.set(1, 1, z, "hay_block");
        b.set(9, 1, 4, "water_cauldron[level=3]");
        for (int x = 3; x <= 7; x += 2) b.set(x, 2, 3, this.site.any(this.s.rugs) + "_carpet");
        this.site.building(lot).is("washhouse").whole();
        this.site.post(b.pos(5, 1, 7), Job.FARMER, 20, -1);
        return true;
    }

    /** white doves in a round tower with a hat */
    boolean dovecote(Taste taste) {
        int w = 7, door = 3;
        Lot lot = this.lot(w, w, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        Paint wall = this.site.mix(this.s.wall);
        b.drum(3, 3, 1.4, 2.5, 1, 8, wall);
        b.drum(3, 3, -1, 1.4, 0, 0, "hay_block");
        b.drum(3, 3, -1, 1.4, 1, 8, (_, _, _) -> Kit.AIR);
        for (int y = 4; y <= 7; y++) for (Direction f : Kit.SIDES) b.set(3 + f.getStepX() * 2 + (y % 2 == 0 ? 0 : f.getStepZ()), y, 3 + f.getStepZ() * 2 + (y % 2 == 0 ? 0 : f.getStepX()), "air");
        for (int ring = 0; ring <= 3; ring++) for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) {
            double far = Math.hypot(x - 3, z - 3);
            if (far <= 3.4 - ring && far > 2.4 - ring) {
                int dx = 3 - x, dz = 3 - z;
                if (ring == 3) b.set(x, 9 + ring, z, this.s.rail);
                else b.stairs(x, 9 + ring, z, ring == 0 ? this.s.rake : this.s.roof, Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Kit.E : Kit.W : dz > 0 ? Kit.S : Kit.N, false);
            }
        }
        for (int y = 1; y <= 2; y++) b.air(3, y, 5);
        b.set(2, 1, 3, "hay_block");
        for (int i = 0; i < 3; i++) this.plan.beasts.add(new Plan.Beast(b.pos(3, 1, 3), "chicken"));
        this.site.building(lot).is("dovecote").whole();
        return true;
    }

    /** a square tower of stone where somebody looks out for all */
    boolean watch(Taste taste, int floors) {
        int bw = 7, w = bw + 2, d = bw + 2, door = 4;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = new Abode(this.site, this.s.vary(this.dice), lot, door);
        h.shutters = false;
        h.quoins = true;
        h.panes = Abode.Panes.SMALL;
        h.upper = h.wall;
        h.flat = true;
        h.mass(1, 1, bw, bw, floors, false, Form.HIP, 1).shell().stairs();
        h.rooms[0].chest("barracks");
        for (int k = 1; k < h.reached; k++) h.rooms[k].bed(false, true);
        if (h.reached == 1) h.rooms[0].bed(false, true);
        // up to the platform
        Room top = h.rooms[Math.max(0, h.reached - 1)];
        Room.Slot at = top.wall(1, 1, false, true);
        int y = h.reached * h.high;
        if (at != null && h.reached == floors) {
            for (int q = top.y; q <= y; q++) h.b.set(at.x(), q, at.z(), Kit.facing(Kit.of("ladder"), at.front()));
            h.b.air(at.x(), y + 1, at.z());
            h.b.air(at.x(), y + 2, at.z());
            this.site.post(h.b.pos(at.x(0, 1), y + 1, at.z(0, 1)), Job.GUARD, 5, lot.house());
            for (int a = -1; a <= 1; a++) h.b.air(at.x(0, 1), y + 1, at.z(0, 1));
        }
        h.b.set(1, y + 3, 1, "campfire[lit=true]");
        h.b.set(1, y + 2, 1, this.s.trim);
        this.site.building(lot).is("watchtower");
        h.light();
        return true;
    }

    /** a long house with many beds, for those who come to pray */
    boolean hostel(Taste taste) {
        int bw = this.roll(15, 18), bd = 8, w = bw + 2, d = bd + 5, door = bw / 2 + 1;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Abode h = new Abode(this.site, this.s.vary(this.dice), lot, door);
        h.shutters = false;
        h.mass(1, 1, bw, bd, 1, true, Form.HALF, h.s.pitch).shell();
        h.porch(1, bw, 2);
        Room r = h.rooms[0];
        r.table(true);
        Comfort.dormitory(r, 6, false);
        r.shelves(2);
        r.chest("house");
        r.torches(4);
        r.work(Job.COOK, 10, door, 5);
        this.site.building(lot).is("hostel");
        return true;
    }

    /** beds of herbs in a pattern, with something that hums in the middle */
    boolean herbs(Taste taste) {
        int w = 11, d = 11, door = 5;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        this.clear(b, w, d, 5, this.green() ? "grass_block" : this.s.turf);
        this.fence(b, w, d, door, 0, this.s.rail);
        String[] plants = this.green() ? new String[]{"allium", "blue_orchid", "azure_bluet", "fern", "cornflower", "lily_of_the_valley", "brown_mushroom"} : new String[]{"potted_blue_orchid", "potted_cactus", "potted_allium", "potted_dead_bush"};
        for (int x = 1; x < w - 1; x++) for (int z = 1; z < d - 1; z++) {
            double far = Math.hypot(x - 5, z - 5);
            boolean way = x == 5 || z == 5 || far > 2.4 && far < 3.4;
            if (way) b.set(x, 0, z, this.s.trim);
            else if (far >= 2) b.set(x, 1, z, plants[(int) ((Math.atan2(z - 5, x - 5) + Math.PI) * 1.27 + far) % plants.length]);
        }
        b.set(5, 1, 5, "water_cauldron[level=3]");
        b.set(4, 1, 4, "amethyst_cluster[facing=up]");
        b.set(6, 1, 6, "amethyst_cluster[facing=up]");
        b.set(6, 1, 4, "medium_amethyst_bud[facing=up]");
        b.set(4, 1, 6, "medium_amethyst_bud[facing=up]");
        this.site.post(b.pos(5, 1, 7), Job.MAGE, 6, -1);
        this.site.building(lot).is("herb_garden").whole();
        return true;
    }

    /** what is left of a house that somebody has forgotten */
    boolean ruin(Taste taste) {
        int w = this.roll(9, 12), d = this.roll(9, 11), door = w / 2;
        Lot lot = this.lot(w, d, door, taste);
        if (lot == null) return false;
        Brush b = lot.brush();
        Paint wall = this.site.mix("mossy_cobblestone*2,cobblestone*2,cracked_stone_bricks,mossy_stone_bricks"), floor = this.site.mix("coarse_dirt*2," + this.s.turf + "*2,cobblestone,gravel");
        for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
            b.set(x, 0, z, floor.at(b.px(x, z), 0, b.pz(x, z)));
            for (int y = 1; y <= 5; y++) b.air(x, y, z);
            boolean rim = (x == 1 || x == w - 2) && z > 0 && z < d - 1 || (z == 1 || z == d - 2) && x > 0 && x < w - 1;
            if (!rim || x == door && z == d - 2) continue;
            int tall = (int) (this.plan.noise(b.px(x, z) * 0.28, 11, b.pz(x, z) * 0.28) * 6.4 - 0.6);
            for (int y = 1; y <= tall; y++) b.set(x, y, z, (x + z) % 4 == 0 && y == 2 ? Kit.AIR : wall.at(b.px(x, z), y, b.pz(x, z)));
        }
        if (this.green()) {
            int tx = w / 2 - 1, tz = d / 2;
            for (int y = 1; y <= 4; y++) b.set(tx, y, tz, "oak_log");
            for (int a = -2; a <= 2; a++) for (int c = -2; c <= 2; c++) for (int y = 4; y <= 6; y++) if (Math.sqrt(a * a + c * c + (y - 4.6) * (y - 4.6)) < 2.4 && b.free(tx + a, y, tz + c)) b.set(tx + a, y, tz + c, "oak_leaves[persistent=true]");
            for (int i = 0; i < 6; i++) {
                int x = 2 + this.dice.nextInt(w - 4), z = 2 + this.dice.nextInt(d - 4);
                if (b.free(x, 1, z) && x != door) b.set(x, 0, z, "grass_block");
                if (b.free(x, 1, z) && x != door) b.set(x, 1, z, this.dice.nextBoolean() ? "fern" : "short_grass");
            }
        }
        b.store(w - 3, 1, 2, "chest", Kit.S, "house_junk");
        b.set(2, 1, 2, "cobweb");
        this.site.building(lot).is("ruin").whole();
        return true;
    }

    // ---- by the water

    /** Piers from the street along the water, with boats, nets and a crane. The ground has to be settled, and nothing paved yet. */
    void jetties(java.util.List<double[]> quay, int most) {
        Land land = this.site.land;
        int made = 0, sea = land.sea;
        for (int i = 2; i + 1 < quay.size() && made < most; i++) {
            int x = (int) Math.round(quay.get(i)[0]), z = (int) Math.round(quay.get(i)[1]);
            for (Direction f : Kit.SIDES) {
                int edge = 0;
                while (edge < 12 && !land.wet(x + f.getStepX() * edge, z + f.getStepZ() * edge)) edge++;
                if (edge > 10 || edge < 2) continue;
                int out = 0;
                while (out < 13 && land.raw(x + f.getStepX() * (edge + out), z + f.getStepZ() * (edge + out)) < sea - 1) out++;
                if (out < 7) continue;
                // nothing in the way, and no other pier close to it
                boolean free = true;
                Direction r = f.getClockWise();
                for (int k = 2; k <= edge + out && free; k++) for (int a = -4; a <= 5; a++) {
                    byte use = land.use(x + f.getStepX() * k + r.getStepX() * a, z + f.getStepZ() * k + r.getStepZ() * a);
                    if (use == Land.PROP || use == Land.HOUSE || k > 4 && use == Land.STREET) free = false;
                }
                int from = land.level(x, z);
                if (!free || from > sea + 6) continue;
                this.pier(x, z, f, edge, out, from, sea, made);
                made++;
                i += 2;
                break;
            }
        }
    }

    private void pier(int x, int z, Direction f, int edge, int out, int from, int sea, int number) {
        Land land = this.site.land;
        Direction r = f.getClockWise();
        String wood = this.s.dark.equals("crimson") || this.s.dark.equals("warped") ? "dark_oak" : this.s.dark;
        int h = from;
        for (int k = 1; k <= edge + out; k++) {
            int want = Math.max(sea + 1, from - k + 1);
            h = Math.min(h, want);
            for (int a = 0; a <= 1; a++) {
                int px = x + f.getStepX() * k + r.getStepX() * a, pz = z + f.getStepZ() * k + r.getStepZ() * a;
                if (land.use(px, pz) == Land.STREET) {
                    h = Math.min(h, land.level(px, pz));
                    continue;
                }
                this.plan.set(px, h, pz, Kit.of(wood + "_planks"));
                for (int y = 1; y <= 3; y++) this.plan.set(px, h + y, pz, Kit.AIR);
                if (k % 4 == 0 || k == edge + out) for (int y = h - 1; y > h - 14 && y >= Math.min(h - 1, Math.round(land.raw(px, pz))) - 1; y--) this.plan.set(px, y, pz, Kit.of(wood + "_log"));
                land.use(px, pz, Land.PROP);
            }
            if (k > edge && k % 4 == 0) for (int a = -1; a <= 2; a += 3) {
                int px = x + f.getStepX() * k + r.getStepX() * a, pz = z + f.getStepZ() * k + r.getStepZ() * a;
                for (int y = h - 5; y <= h + 1; y++) this.plan.set(px, y, pz, Kit.of(y <= h ? wood + "_log" : wood + "_fence"));
            }
        }
        BlockPos end = new BlockPos(x + f.getStepX() * (edge + out), h, z + f.getStepZ() * (edge + out));
        this.plan.set(end.getX(), h + 1, end.getZ(), Kit.of(this.s.rail));
        this.plan.set(end.getX(), h + 2, end.getZ(), Kit.of(this.s.lamp));
        BlockPos crate = end.relative(f.getOpposite(), 3);
        this.plan.set(crate.getX(), h + 1, crate.getZ(), Kit.of("barrel[facing=up]"));
        String boat = wood.equals("pale_oak") || wood.equals("poplar") ? "oak" : wood;
        for (int k = 0; k < 2; k++) {
            BlockPos at = end.relative(f.getOpposite(), 2 + k * 4).relative(r, k == 0 ? -3 : 4);
            if (land.raw(at.getX(), at.getZ()) < sea - 1) this.plan.beasts.add(new Plan.Beast(new BlockPos(at.getX(), sea + 1, at.getZ()), boat + "_boat"));
        }
        BlockPos stand = end.relative(f.getOpposite(), 5).relative(r, 1);
        this.site.post(new BlockPos(stand.getX(), h + 1, stand.getZ()), number == 0 ? Job.MERCHANT : Job.HUNTER, 6 + number, -1);
    }

    /** nets and fish on lines */
    void nets(Brush b) {
        if (b == null) return;
        for (int x = 0; x <= 4; x += 4) for (int y = 1; y <= 3; y++) b.set(x, y, 0, this.s.fence);
        for (int x = 1; x <= 3; x++) {
            b.set(x, 3, 0, this.s.fence);
            if (x != 2) b.set(x, 2, 0, "dried_kelp_block");
        }
    }

    BlockState wool(String color) {
        return Kit.of(color + "_wool");
    }
}
