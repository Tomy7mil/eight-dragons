package dragonrealms.build;

import com.mojang.serialization.Codec;
import dragonheroes.Race;
import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Faith;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** What stands alone in the wild: ruins of the first houses of every lineage with something to read, old chapels, towers, bridges, shrines and camps. */
final class Sights {
    enum Sort {
        /** @see Sights#shrine */
        WAYSIDE_SHRINE(12, 5), WATCHTOWER(16, 6), RUINED_CHAPEL(26, 7), BANDIT_CAMP(28, 7), TOLL_BRIDGE(34, 99), RUIN(22, 7);

        static final Codec<Sort> CODEC = Codec.STRING.xmap(s -> valueOf(s.toUpperCase(Locale.ROOT)), s -> s.name().toLowerCase(Locale.ROOT));
        final int radius;
        /** how much the ground may rise and fall there */
        final int steep;

        Sort(int radius, int steep) {
            this.radius = radius;
            this.steep = steep;
        }
    }

    static final int DOWN = 14, UP = 40;
    private final Site site;
    private final Land land;
    private final Plan plan;
    private final Style s;
    private final Green green;
    private final Brush b;

    private Sights(Site site) {
        this.site = site;
        this.land = site.land;
        this.plan = site.plan;
        this.s = site.style;
        this.green = new Green(site);
        this.b = new Brush(this.plan, 0, 0, 0, Rotation.NONE);
    }

    static Site draw(Sort sort, Race race, long seed, int sea, Land.Ground ground, BlockPos c) {
        List<Style> styles = Style.OF.get(race);
        Faith faith = switch ((int) Math.floorMod(seed >> 7, 5L)) {
            case 0, 1 -> Faith.CATHOLIC;
            case 2 -> Faith.SATANIC;
            default -> Faith.OLD;
        };
        Site site = new Site(sort.radius, 7, race, sort == Sort.RUIN || sort == Sort.WATCHTOWER ? Faith.OLD : sort == Sort.WAYSIDE_SHRINE && faith == Faith.SATANIC ? Faith.OLD : faith, styles.get((int) Math.floorMod(seed >> 9, (long) styles.size())), seed, DOWN, UP, sea - c.getY(), ground, c.getX(), c.getY(), c.getZ());
        Sights it = new Sights(site);
        switch (sort) {
            case WAYSIDE_SHRINE -> it.shrine();
            case WATCHTOWER -> it.watchtower();
            case RUINED_CHAPEL -> it.chapel();
            case BANDIT_CAMP -> it.camp();
            case TOLL_BRIDGE -> it.bridge();
            case RUIN -> it.ruin();
        }
        site.plan.join();
        // nobody lives here
        site.plan.spots.clear();
        return site;
    }

    private static final Taste NEAR = (x, z, _, _) -> Math.hypot(x, z) * 0.4;

    private void grounds(double r) {
        this.land.smooth(4, 2);
        this.land.homing(r, this.land.radius - 3, Math::hypot);
    }

    private void end(double trees, Green.Tree... kinds) {
        this.site.pave();
        this.green.trees(trees, this.land.radius - 6, kinds);
        this.green.weeds(0.22, 0.06);
    }

    // ---- by the road

    /** a niche with a candle under a small roof, a bench and flowers */
    private void shrine() {
        this.grounds(5);
        this.site.plaza(0, 0, 4, 0.3, 0);
        this.land.grade();
        this.site.pave();
        Paint stone = this.site.mix("mossy_stone_bricks,stone_bricks*2,cracked_stone_bricks,mossy_cobblestone");
        Brush b = this.b.turned(Rotation.values()[(int) Math.floorMod(this.plan.seed >> 3, 4L)]);
        for (int x = -2; x <= 2; x++) for (int z = -3; z <= -1; z++) for (int y = 0; y <= 4; y++) {
            boolean niche = x == 0 && z >= -2 && y >= 2 && y <= 3 || Math.abs(x) == 1 && z == -1 && y >= 1;
            if (Math.abs(x) == 2 && y > 1) continue;
            b.set(x, y, z, niche ? Kit.AIR : stone.at(x, y, z));
        }
        for (int z = -3; z <= -1; z++) {
            b.stairs(-2, 4, z, "deepslate_tiles", Kit.E, false);
            b.stairs(2, 4, z, "deepslate_tiles", Kit.W, false);
            b.stairs(-1, 5, z, "deepslate_tiles", Kit.E, false);
            b.stairs(1, 5, z, "deepslate_tiles", Kit.W, false);
            b.set(0, 5, z, "deepslate_tiles");
            b.set(0, 6, z, "deepslate_tile_slab");
        }
        b.set(0, 2, -2, "candle[candles=4,lit=true]");
        b.set(0, 1, -1, Kit.of("polished_andesite_slab[type=top]"));
        b.set(0, 2, -1, this.site.any(List.of("potted_poppy", "potted_azure_bluet", "potted_allium", "potted_white_tulip")));
        for (int side = -1; side <= 1; side += 2) {
            b.set(side, 1, -1, side < 0 ? "candle[candles=2,lit=true]" : this.site.any(this.s.flowers).contains("carpet") ? "poppy" : "candle[candles=3,lit=true]");
            b.set(side * 3, 1, -2, this.s.fence);
            b.set(side * 3, 2, -2, "lantern");
        }
        b.store(-2, 1, 0, "barrel", Kit.S, "shrine");
        for (int x = 1; x <= 3; x++) b.stairs(x, 1, 3, this.s.wood + "_planks", Kit.S, false);
        this.green.trees(1, 9, Green.Tree.ROUND);
        this.green.weeds(0.25, 0.16);
    }

    /** a round tower where a fire was kept for those who were on the road */
    private void watchtower() {
        boolean fallen = this.site.dice.nextInt(5) < 2;
        this.grounds(8);
        this.site.plaza(0, 9, 3, 0.2, 0);
        this.land.grade();
        Lot lot = this.site.take(-6, -6, Rotation.NONE, 13, 13, 6, 0, 1);
        House h = new House(this.site, this.s, lot, 6);
        h.shutters = false;
        h.path = false;
        h.wall = "stone_bricks*3,cracked_stone_bricks,mossy_stone_bricks,cobblestone";
        h.upper = h.wall;
        h.roof = "stone_bricks";
        h.rake = "mossy_stone_bricks";
        h.pitch = 0;
        h.round(6, 6, House.Cover.FLAT, 4.6, 4.6, 4.6, 4.6).shell().stairs();
        for (int k = 0; k < h.reached; k++) {
            Room r = h.rooms[k];
            r.barrels(k == 0 ? "house_food" : "barracks");
            if (k == 1) {
                r.bed(false, true);
                r.bed(false, true);
            }
            if (k == 2) {
                r.chest("watchtower");
                r.thing("cartography_table", false);
            }
            if (k == 3) r.thing("target", false);
        }
        h.light();
        Brush b = lot.brush();
        // the fire on the roof, for a signal
        b.drum(6, 6, -1, 1.5, 17, 17, "cobblestone");
        b.set(6, 18, 6, fallen ? "campfire[lit=false]" : "campfire[lit=true,signal_fire=true]");
        if (fallen) {
            this.decay(b, 0, 0, 12, 12, 5, 19, 0.45);
            b.store(10, 1, 14, "chest", Kit.S, "watchtower");
        }
        this.end(0.4, Green.Tree.ROUND, Green.Tree.CONE);
    }

    /** a church whose roof has come down; somebody still lights the candles */
    private void chapel() {
        this.grounds(15);
        this.site.plaza(0, 4, 5, 0.5, 0);
        this.site.street(0, 6, 0, 22, 1.4);
        this.land.grade();
        Lot lot = this.site.take(-8, -21, Rotation.NONE, 17, 21, 8, 0, 1);
        Brush b = lot.brush();
        Paint wall = this.site.mix("mossy_stone_bricks*2,stone_bricks*3,cracked_stone_bricks*2,cobblestone"), floor = this.site.mix("stone_bricks*2,polished_andesite,mossy_cobblestone,cracked_stone_bricks");
        for (int x = 2; x <= 14; x++) for (int z = 1; z <= 19; z++) {
            boolean rim = x == 2 || x == 14 || z == 1 || z == 19, gate = z == 19 && Math.abs(x - 8) <= 1;
            b.set(x, 0, z, rim ? wall.at(x, 0, z) : floor.at(x, 0, z));
            for (int y = 1; y <= 9; y++) {
                boolean window = rim && y >= 3 && y <= 6 && ((x == 2 || x == 14) && z % 4 == 3 || z == 1 && Math.abs(x - 8) <= 1);
                if (!rim || gate && y <= 4 || window) b.set(x, y, z, window && (x + y + z) % 4 == 0 ? Kit.of(this.site.any(List.of("blue_stained_glass_pane", "yellow_stained_glass_pane", "red_stained_glass_pane"))) : Kit.AIR);
                else b.set(x, y, z, y == 8 ? Kit.of("chiseled_stone_bricks") : wall.at(x, y, z));
            }
        }
        // the gable over the door, and pillars along the nave
        for (int r = 0; r <= 6; r++) for (int x = 2 + r; x <= 14 - r; x++) for (int z = 1; z <= 19; z += 18) b.set(x, 9 + r, z, wall.at(x, 9 + r, z));
        b.drum(8, 0, -1, 0.1, 0, 0, wall);
        for (int z = 4; z <= 16; z += 4) for (int side = -1; side <= 1; side += 2) for (int y = 1; y <= 7; y++) b.set(8 + side * 4, y, z, y == 1 || y == 7 ? "chiseled_stone_bricks" : "stone_brick_wall");
        for (int z = 4; z <= 16; z += 4) for (int x = 3; x <= 13; x++) b.set(x, 9 + Math.max(0, 5 - Math.abs(x - 8)) / 2, z, "spruce_planks");
        this.decay(b, 1, 1, 15, 20, 3, 17, 0.34);
        for (int z = 8; z <= 16; z += 2) for (int side = -1; side <= 1; side += 2) for (int n = 2; n <= 3; n++) if (b.free(8 + side * n, 1, z) && this.site.dice.nextInt(4) > 0) b.set(8 + side * n, 1, z, "spruce_stairs[facing=south]");
        Faith faith = this.site.faith;
        b.set(8, 1, 3, Holy.block(faith, "altar", Kit.S, this.site.race));
        b.set(8, 1, 2, "air");
        b.set(5, 1, 2, "candle[candles=3,lit=true]");
        b.set(11, 1, 2, "candle[candles=2,lit=true]");
        b.set(6, 1, 5, Holy.block(faith, "font", Kit.S, this.site.race));
        this.book(b, 10, 1, 5, "chapel");
        b.store(4, 1, 2, "chest", Kit.S, "chapel");
        // the bell has fallen through the floor of its tower
        b.set(12, 1, 17, "bell[attachment=floor,facing=east]");
        // a crypt that is older than the church
        Paint old = this.site.mix("deepslate_bricks*2,cracked_deepslate_bricks,cobbled_deepslate,mossy_cobblestone");
        for (int x = 3; x <= 13; x++) for (int z = 5; z <= 15; z++) for (int y = -8; y <= -3; y++) {
            boolean in = x > 3 && x < 13 && z > 5 && z < 15 && y > -8 && y < -3;
            b.set(x, y, z, in ? Kit.AIR : old.at(x, y, z));
        }
        for (int y = -7; y <= 0; y++) {
            for (int a = -1; a <= 1; a++) for (int d = -1; d <= 1; d++) if (Math.abs(a) + Math.abs(d) == 1 && y >= -3 && y < 0) b.set(12 + a, y, 13 + d, old.at(a, y, d));
            b.set(12, y, 13, y == 0 ? "spruce_trapdoor[half=top,facing=west]" : "ladder[facing=west]");
        }
        for (int y = -7; y <= -4; y++) b.set(13, y, 13, old.at(13, y, 13));
        for (int z = 7; z <= 13; z += 3) {
            b.set(5, -7, z, "chiseled_deepslate");
            b.set(6, -7, z, "polished_deepslate_slab[type=top]");
            b.set(5, -6, z, this.site.dice.nextInt(2) == 0 ? "skeleton_skull" : "candle[lit=true]");
        }
        b.store(8, -7, 6, "chest", Kit.S, "crypt");
        b.store(10, -7, 6, "barrel", Kit.S, "grave");
        b.set(9, -7, 6, "soul_lantern");
        b.set(11, -5, 6, "cobweb");
        b.set(4, -4, 14, "cobweb");
        b.lamp(8, -4, 11, "soul_lantern", 0);
        for (int i = 0; i < 6; i++) this.grave(this.green.nook(3, 3, 9, 20));
        this.end(0.5, Green.Tree.GREAT, Green.Tree.WIDE);
    }

    private void grave(Brush b) {
        if (b == null) return;
        b.set(1, 1, 0, this.site.dice.nextBoolean() ? "mossy_stone_brick_wall" : "chiseled_stone_bricks");
        b.set(1, 0, 1, "coarse_dirt");
        b.set(1, 1, 1, this.site.dice.nextBoolean() ? "stone_slab" : "short_grass");
        if (this.site.dice.nextInt(3) == 0) b.set(1, 1, 1, "candle[lit=true]");
    }

    // ---- those who live from what others carry

    /** tents of stolen cloth around a fire, a cage, and a lookout over the road */
    private void camp() {
        this.grounds(17);
        this.site.plaza(0, 0, 7, 0.5, 0);
        this.site.street(0, 5, 0, 26, 1.3);
        this.land.grade();
        Folk folk = new Folk(this.site);
        folk.palisade(20, false);
        // the fire, with a pot and logs to sit on
        this.b.drum(0, 0, -1, 1.6, 0, 0, "cobblestone,gravel");
        this.b.set(0, 1, 0, "campfire[lit=true]");
        for (Direction f : Kit.SIDES) for (int k = -1; k <= 1; k++) if (f != Kit.S) this.b.set(f.getStepX() * 4 + f.getStepZ() * k, 1, f.getStepZ() * 4 + f.getStepX() * k, Kit.with(Kit.of("stripped_spruce_log"), "axis", f.getStepX() == 0 ? "x" : "z"));
        String[] cloth = {"brown_wool", "gray_wool", "red_wool", "green_wool", "light_gray_wool"};
        Taste in = (x, z, _, _) -> Math.hypot(x, z) * 0.4 + (Math.hypot(x, z) > 17 ? 1e19 : 0);
        for (int i = 0; i < 5; i++) {
            Lot lot = this.site.lot(7, 7, 3, 0, 4, in);
            if (lot == null) break;
            this.tent(lot, cloth[(i + this.site.dice.nextInt(2)) % 5], i);
        }
        folk.lookout(in, 6);
        Lot cage = this.site.lot(5, 5, 2, 0, 4, in);
        if (cage != null) {
            Brush b = cage.brush();
            for (int x = 0; x <= 4; x++) for (int z = 0; z <= 4; z++) {
                boolean rim = x == 0 || z == 0 || x == 4 || z == 4, post = (x == 0 || x == 4) && (z == 0 || z == 4);
                b.set(x, 0, z, "coarse_dirt");
                for (int y = 1; y <= 2; y++) b.set(x, y, z, post ? "spruce_log" : rim && (z != 4 || x != 2) ? "iron_bars" : "air");
                b.set(x, 3, z, rim ? "spruce_planks" : "iron_bars");
            }
            b.door(2, 1, 4, "spruce_door", Kit.S, false);
            b.set(1, 1, 1, "hay_block");
            b.set(3, 1, 1, "cauldron");
        }
        // what they have taken lies in a heap
        Brush heap = this.green.nook(5, 4, 5, 17);
        if (heap != null) {
            heap.store(0, 1, 0, "chest", Kit.S, "bandits");
            heap.store(1, 1, 0, "barrel", Kit.S, "bandits");
            heap.set(2, 1, 0, "barrel[facing=up]");
            heap.set(2, 2, 0, "decorated_pot");
            heap.set(3, 1, 0, "hay_block");
            heap.set(3, 1, 1, "barrel[facing=north]");
            heap.set(0, 2, 0, "red_carpet");
            heap.set(4, 1, 1, "white_wool");
        }
        this.green.things(4, 18);
        this.site.pave();
        folk.palisade(20, true);
        this.green.trees(0.5, 24, Green.Tree.ROUND, Green.Tree.CONE);
        this.green.weeds(0.14, 0.02);
    }

    private void tent(Lot lot, String cloth, int i) {
        Brush b = lot.brush();
        for (int x = 0; x <= 6; x++) for (int z = 0; z <= 6; z++) {
            b.set(x, 0, z, (x * 5 + z * 3) % 4 == 0 ? "packed_mud" : "coarse_dirt");
            for (int y = 1; y <= 4; y++) b.air(x, y, z);
        }
        for (int z = 1; z <= 5; z++) {
            for (int side = -1; side <= 1; side += 2) {
                b.set(3 + side * 3, 1, z, cloth);
                b.set(3 + side * 2, 2, z, cloth);
                b.set(3 + side, 3, z, cloth);
            }
            b.set(3, 4, z, "stripped_spruce_log[axis=z]");
        }
        for (int x = 2; x <= 4; x++) for (int y = 1; y <= 3; y++) if (y < 3 || x == 3) b.set(x, y, 1, cloth);
        b.set(1, 1, 1, cloth);
        b.set(5, 1, 1, cloth);
        for (int y = 1; y <= 3; y++) b.set(3, y, 6, y == 3 ? Kit.of(this.s.dark + "_fence") : Kit.AIR);
        BlockPos bed = b.bed(2, 1, 3, this.site.any(List.of("brown", "gray", "red")), Kit.N);
        this.site.beds.add(new Site.Bed(bed, lot.house(), false));
        if (i % 2 == 0) {
            bed = b.bed(4, 1, 3, "gray", Kit.N);
            this.site.beds.add(new Site.Bed(bed, lot.house(), false));
        } else b.store(4, 1, 2, "barrel", Kit.S, i == 1 ? "bandits" : "house_junk");
        b.set(3, 3, 3, "lantern[hanging=true]");
    }

    // ---- over the water

    /** An old bridge with the house of the keeper on it. The banks have been looked for already: see {@link #across}. */
    private void bridge() {
        this.site.drowned = true;
        int[] way = across(this.land);
        if (way == null) return;
        Brush b = this.b.turned(way[0] == 0 ? Rotation.NONE : Rotation.CLOCKWISE_90);
        int from = way[1], to = way[2], sea = this.land.sea, h0 = way[3], h1 = way[4], length = to - from;
        Paint stone = this.site.mix("stone_bricks*3,mossy_stone_bricks*2,cracked_stone_bricks,cobblestone,andesite"), path = this.site.mix("cobblestone,stone_bricks,andesite,mossy_cobblestone,gravel");
        int gate = from + 6;
        for (int z = from - 4; z <= to + 4; z++) {
            double t = Math.clamp((z - from) / (double) length, 0, 1);
            int deck = (int) Math.round(h0 + (h1 - h0) * t + Math.sin(t * Math.PI) * 4);
            deck = Math.max(deck, sea + 1);
            boolean over = z >= from && z <= to, pier = over && Math.floorMod(z - from, 9) <= 1 && z - from > 3 && to - z > 3;
            for (int x = -3; x <= 3; x++) {
                boolean rim = Math.abs(x) == 3;
                if (rim && !over) continue;
                if (!pier && over) {
                    // the water under it stays, and the arches rise between the piers
                    int foot = Math.floorMod(z - from, 9), arch = foot == 2 || foot == 8 ? 2 : 1;
                    if (this.land.raw(b.px(x, z), b.pz(x, z)) < sea - 1) b.set(x, sea - 1, z, "water");
                    for (int y = deck - arch; y < deck; y++) if (y >= sea) b.set(x, y, z, stone.at(x, y, z));
                } else b.set(x, deck - 1, z, stone.at(x, deck - 1, z));
                if (pier) for (int y = sea - 1; y < deck; y++) b.set(x, y, z, stone.at(x, y, z));
                b.set(x, deck, z, rim ? stone.at(x, deck, z) : path.at(x, deck, z));
                for (int y = 1; y <= 4; y++) b.air(x, deck + y, z);
                if (rim && this.site.dice.nextInt(12) > 0) b.set(x, deck + 1, z, pier ? "chiseled_stone_bricks" : "stone_brick_wall");
                if (rim && pier && Math.floorMod(z - from, 18) <= 1) b.set(x, deck + 2, z, "lantern");
            }
            if (z >= gate && z <= gate + 6) {
                int floor = deck, z0 = z - gate;
                // the house of the keeper over the way
                for (int x = -4; x <= 4; x++) {
                    if (Math.abs(x) == 4) for (int y = sea; y <= floor + 10; y++) b.set(x, y, z, stone.at(x, y, z));
                }
            }
        }
        int mid = gate + 3, floor = Math.max(sea + 1, (int) Math.round(h0 + (h1 - h0) * ((mid - from) / (double) length) + Math.sin((mid - from) / (double) length * Math.PI) * 4)) + 6;
        for (int x = -4; x <= 4; x++) for (int z = gate; z <= gate + 6; z++) {
            boolean rim = Math.abs(x) == 4 || z == gate || z == gate + 6;
            b.set(x, floor, z, rim ? stone.at(x, floor, z) : Kit.of("spruce_planks"));
            for (int y = floor + 1; y <= floor + 4; y++) b.set(x, y, z, !rim ? Kit.AIR : y == floor + 2 && (x + z) % 3 == 0 ? Kit.of("glass_pane") : stone.at(x, y, z));
            if (rim && Math.abs(x) < 4) for (int y = floor - 1; y >= floor - 6; y--) if (Math.abs(x) == 3 || y > floor - 2) b.set(x, y, z, stone.at(x, y, z));
            int r = Math.min(x + 5, 5 - x);
            b.slab(x, floor + 4 + (r + 1) / 2, z, "deepslate_tiles", r % 2 == 0);
            if (!rim) for (int y = floor + 5; y < floor + 4 + (r + 1) / 2; y++) b.air(x, y, z);
        }
        // a ladder up to it inside, and what the keeper left
        for (int y = floor - 6; y <= floor; y++) if (b.free(2, y, gate + 5) || y == floor) b.set(2, y, gate + 5, y == floor ? "ladder[facing=north]" : "ladder[facing=north]");
        for (int y = floor - 6; y < floor; y++) b.set(2, y, gate + 6, stone.at(2, y, gate + 6));
        b.set(2, floor + 1, gate + 5, "air");
        BlockPos bed = b.bed(-2, floor + 1, gate + 2, "gray", Kit.N);
        this.site.beds.add(new Site.Bed(bed, 0, false));
        b.store(-3, floor + 1, gate + 5, "chest", Kit.N, "toll");
        b.set(-2, floor + 1, gate + 5, "barrel[facing=up]");
        b.set(-2, floor + 2, gate + 5, "candle[candles=2,lit=true]");
        this.book(b, 0, floor + 1, gate + 1, "bridge");
        b.set(0, floor + 4, gate + 3, "lantern[hanging=true]");
        b.set(0, floor - 1, gate + 3, "lantern[hanging=true]");
        this.site.doors.add(b.pos(0, h0 + 1, from - 3));
        this.site.entry = b.pos(0, h0 + 1, from - 3);
    }

    /** Whether a bridge can stand here: over which axis, from where to where, and how high the banks are; or null. */
    static int[] across(Land land) {
        int[] best = null;
        for (int axis = 0; axis < 2; axis++) {
            int a = 0, b = 0;
            if (!land.wet(0, 0)) return null;
            while (a > -28 && land.wet(axis == 0 ? 0 : -a, axis == 0 ? a : 0)) a--;
            while (b < 28 && land.wet(axis == 0 ? 0 : -b, axis == 0 ? b : 0)) b++;
            if (a <= -28 || b >= 28 || b - a < 9) continue;
            a -= 2;
            b += 2;
            int h0 = Math.round(land.raw(axis == 0 ? 0 : -a, axis == 0 ? a : 0)), h1 = Math.round(land.raw(axis == 0 ? 0 : -b, axis == 0 ? b : 0));
            if (Math.max(h0, h1) > land.sea + 6 || Math.abs(h0 - h1) > 5) continue;
            if (best == null || b - a < best[2] - best[1]) best = new int[]{axis, a, b, Math.max(h0, land.sea + 1), Math.max(h1, land.sea + 1)};
        }
        return best;
    }

    // ---- the first houses

    /** what is left of a house of the first days of this lineage, with the one who built it in stone */
    private void ruin() {
        this.grounds(13);
        this.site.plaza(0, 0, 6, 0.6, 0);
        this.site.street(0, 4, 0, 18, 1.3);
        this.land.grade();
        Folk folk = new Folk(this.site);
        Works works = new Works(this.site);
        int posts = this.site.posts.size(), before = this.site.houses;
        Race race = this.site.race;
        for (int i = 0; i < 2; i++) switch (race) {
            case FELINE -> folk.adobe(NEAR, 1 + i);
            case ELF, REVENANT -> folk.gaunt(NEAR);
            case TIEFLING -> folk.crooked(NEAR, 2);
            case LYCAN -> folk.lodge(NEAR, 1);
            case DRAGONBORN -> folk.pagoda(NEAR, 1);
            case STONEKIN -> folk.barrow(NEAR, 1);
            case FAE -> folk.mushroom(NEAR, 1);
            case ORC -> folk.tent(NEAR);
            default -> works.house(NEAR);
        }
        while (this.site.posts.size() > posts) this.site.posts.removeLast();
        for (var e : this.site.buildings.entrySet()) {
            Lot lot = e.getValue().lot;
            this.decay(lot.brush(), -1, -1, lot.w(), lot.d(), 2, 24, 0.62);
        }
        Grand grand = new Grand(this.site, this.b);
        Brush b = this.b.turned(Rotation.values()[(int) Math.floorMod(this.plan.seed >> 3, 4L)]).at(0, 0, -2);
        Paint old = this.site.mix(this.s.foot);
        b.box(-2, 0, -1, 2, 0, 2, old);
        b.box(-1, 1, -1, 1, 1, 0, old);
        grand.figure(b.at(0, 1, -1), 1);
        // time has taken an arm or the crown
        if (this.site.dice.nextBoolean()) b.air(2, 5, -1);
        else b.set(0, 7, -1, "mossy_cobblestone_slab");
        this.book(b, -2, 1, 1, "ruin_" + race.id());
        b.store(2, 1, 1, "chest", Kit.S, "ruins");
        b.set(2, 1, -1, "candle[candles=2,lit=true]");
        // pillars around it, few of them whole
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7 + 0.45;
            int x = (int) Math.round(Math.cos(a) * 5.6), z = (int) Math.round(Math.sin(a) * 5.6), tall = 1 + this.site.dice.nextInt(5);
            if (this.land.use(x, z) == Land.STREET || this.land.use(x, z) == Land.HOUSE) continue;
            for (int y = 1; y <= tall; y++) this.b.set(x, y, z, y == 1 ? "chiseled_stone_bricks" : grand.k.pillar());
            if (tall == 5) this.b.set(x, 6, z, grand.k.capital());
        }
        this.end(switch (race) {
            case FELINE, DRAGONBORN, ORC -> 0.2;
            default -> 0.6;
        }, race == Race.FELINE || race == Race.DRAGONBORN || race == Race.ORC ? Green.Tree.WIDE : Green.Tree.GREAT);
    }

    // ---- what time does

    /** Walls crumble from above, roofs come down, moss and grass come in. @param how from 0, nothing, to 1 */
    private void decay(Brush b, int x0, int z0, int x1, int z1, int least, int tall, double how) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int px = b.px(x, z), pz = b.pz(x, z);
            double n = this.plan.noise(px * 0.21 + 50, 9, pz * 0.21 + 50);
            int left = (int) Math.max(least, tall * (1.25 - how * 1.5 - (1 - n) * how));
            for (int y = 0; y <= tall + 14; y++) {
                BlockState s = b.get(x, y, z);
                if (s == null || s.isAir()) continue;
                BlockPos at = b.pos(x, y, z);
                String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
                boolean frail = !s.isSolidRender() && !id.endsWith("_wall") && !id.endsWith("stairs") && !id.endsWith("slab") && !id.equals("ladder") && y > 0;
                // what stood on the upper floors has come down long ago
                if (y > left || y > 2 && this.plan.loot.containsKey(at) || frail && (y > 1 || this.plan.chance(px, y, pz, 3) > 0 || id.endsWith("_bed"))) {
                    if (id.equals("ladder")) continue;
                    b.set(x, y, z, Kit.AIR);
                    this.plan.loot.remove(at);
                    this.plan.signs.remove(at);
                    this.site.beds.removeIf(bed -> bed.at().equals(at) || bed.at().distManhattan(at) <= 1 && id.endsWith("_bed"));
                    continue;
                }
                int c = this.plan.chance(px, y + 40, pz, 10);
                String aged = AGED.get(id);
                if (aged != null && c < 4) b.set(x, y, z, aged);
                else if (y == 0 && c < 3 && s.isSolidRender()) b.set(x, 0, z, c == 0 ? "moss_block" : "coarse_dirt");
                else if (y > 0 && c == 9 && id.endsWith("_planks")) b.set(x, y, z, Kit.AIR);
            }
            // rubble and grass on the floor
            if (!b.free(x, 1, z) || !b.solid(x, 0, z)) continue;
            int c = this.plan.chance(px, 90, pz, 14);
            if (c == 0) b.set(x, 1, z, "mossy_cobblestone_slab");
            else if (c == 1) b.set(x, 1, z, "cobblestone");
            else if (c == 2 || c == 3) b.set(x, 1, z, "moss_carpet");
            else if (c == 4) b.set(x, 1, z, "cobweb");
        }
    }

    private static final Map<String, String> AGED = Map.of("stone_bricks", "mossy_stone_bricks", "cobblestone", "mossy_cobblestone", "deepslate_bricks", "cracked_deepslate_bricks", "polished_calcite_bricks", "mossy_stone_bricks", "stone_brick_wall", "mossy_stone_brick_wall", "cobblestone_wall", "mossy_cobblestone_wall", "polished_blackstone_bricks", "cracked_polished_blackstone_bricks", "calcite", "diorite");

    /** a lectern with something to read */
    private void book(Brush b, int x, int y, int z, String id) {
        b.set(x, y, z, "lectern[facing=south,has_book=true]");
        this.plan.books.put(b.pos(x, y, z), id);
    }
}
