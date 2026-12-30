package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;

/** What only a capital has: a castle on a rise, a university, an arena, a theatre, baths and a great shrine. Each lineage builds them its own way. */
final class Grand {
    enum Crown {PEAK, FLAT, DOME}

    /** of what a lineage builds when it wants to be seen from afar */
    record Look(String wall, String foot, String roof, String rake, String pillar, String capital, String marble, String checker, String window, String light, String carpet, Crown crown) {
        static Look of(Site site) {
            return switch (site.race) {
                case ELF -> new Look("polished_calcite*3,calcite*2,smooth_quartz", "mossy_stone_bricks*2,stone_bricks,mossy_cobblestone", "waxed_oxidized_cut_copper", "smooth_quartz", "quartz_pillar", "chiseled_quartz_block", "smooth_quartz", "moss_block", "lime_stained_glass_pane", "verdant_froglight[axis=y]", "green", Crown.PEAK);
                case DWARF -> new Look("deepslate_bricks*3,polished_deepslate*2,cracked_deepslate_bricks", "cobbled_deepslate*2,polished_deepslate", "waxed_cut_copper", "polished_deepslate", "polished_tuff", "chiseled_tuff_bricks", "polished_tuff", "polished_blackstone", "orange_stained_glass_pane", "ochre_froglight[axis=y]", "orange", Crown.FLAT);
                case ORC -> new Look("dark_oak_wood*2,stripped_dark_oak_wood*2,mud_bricks", "cobblestone*2,cobbled_deepslate,packed_mud", "dark_oak_planks", "spruce_planks", "bone_block", "stripped_spruce_wood", "mud_bricks", "packed_mud", "iron_bars", "shroomlight", "red", Crown.PEAK);
                case FELINE -> new Look("smooth_red_sandstone*3,red_sandstone,cut_red_sandstone", "sandstone*2,cut_sandstone", "waxed_oxidized_cut_copper", "smooth_sandstone", "cut_sandstone", "chiseled_sandstone", "smooth_sandstone", "cyan_terracotta", "orange_stained_glass_pane", "ochre_froglight[axis=y]", "cyan", Crown.DOME);
                default -> site.faith == Faith.SATANIC ? new Look("polished_blackstone_bricks*4,cracked_polished_blackstone_bricks,blackstone", "blackstone*2,basalt", "red_nether_bricks", "polished_blackstone_bricks", "polished_basalt", "chiseled_polished_blackstone", "polished_blackstone", "red_nether_bricks", "red_stained_glass_pane", "shroomlight", "red", Crown.PEAK)
                        : new Look("polished_calcite_bricks*3,calcite,smooth_sandstone", "sandstone*2,cut_sandstone,smooth_sandstone", "deepslate_tiles", "polished_deepslate", "quartz_pillar", "chiseled_quartz_block", "smooth_quartz", "polished_diorite", "light_blue_stained_glass_pane", "ochre_froglight[axis=y]", "red", Crown.PEAK);
            };
        }
    }

    private final Site site;
    private final Land land;
    private final Style s;
    private final Brush g;
    final Look k;
    private final Paint wall, foot;
    private final boolean dark;

    Grand(Site site, Brush g) {
        this.site = site;
        this.land = site.land;
        this.s = site.style;
        this.g = g;
        this.k = Look.of(site);
        this.wall = site.mix(this.k.wall);
        this.foot = site.mix(this.k.foot);
        this.dark = site.style.grim;
    }

    /** a plot at a place of its own. @param x of its left back corner in the coordinates of that brush */
    Lot fixed(Brush from, int x, int z, int w, int d, int door, int walk, Rotation more, Integer height) {
        Rotation turn = from.turn.getRotated(more);
        Brush b = new Brush(this.site.plan, from.px(x, z), 0, from.pz(x, z), turn);
        int cx = b.px(w / 2, d / 2), cz = b.pz(w / 2, d / 2);
        int pad = height != null ? height : Math.round(this.land.soft(cx, cz));
        if (height == null) this.land.flatten(cx, cz, Math.min(w, d) / 2.0, pad, 12);
        return this.site.take(b.ox, b.oz, turn, w, d, door, pad, walk);
    }

    private static final int WIDE = 44, WALK = 8;
    /** the middle of the castle, from the square to the north */
    static final int CASTLE = 103;
    private int high;
    private Brush c;
    private Lot hall, west, east, barracks, stable;

    /** Takes the hill of the castle, its walls and courts, and the way up to it. To be called before there are any streets. */
    void rise() {
        double mean = 0;
        int n = 0;
        for (int x = -WIDE; x <= WIDE; x += 8) for (int z = -WIDE; z <= WIDE; z += 8, n++) mean += this.land.soft(this.g.px(x, z - CASTLE), this.g.pz(x, z - CASTLE));
        this.high = Math.clamp(Math.round(mean / n) + 7, 9, 12);
        this.c = this.g.at(0, this.high, -CASTLE);
        for (int x = -WIDE - 13; x <= WIDE + 13; x++) for (int z = -WIDE - 13; z <= WIDE + 13; z++) {
            int far = Math.max(Math.abs(x), Math.abs(z)) - WIDE, i = this.land.index(this.c.px(x, z), this.c.pz(x, z));
            if (i < 0) continue;
            if (far <= 1) {
                this.land.soft[i] = this.high;
                if (far > -3) this.land.pad(this.c.px(x, z), this.c.pz(x, z), this.high, Land.WALL);
            } else {
                double t = (far - 1) / 12.0;
                this.land.soft[i] = (float) (this.high + (this.land.soft[i] - this.high) * t * t * (3 - 2 * t));
                this.land.use[i] = Land.KEEP;
            }
        }
        // behind the castle the walls stand on even ground
        for (int x = -76; x <= 76; x++) for (int z = CASTLE + WIDE + 3; z <= CityShape.wall(this.site.kind) + 14; z++) {
            int i = this.land.index(this.g.px(x, -z), this.g.pz(x, -z));
            if (i >= 0) this.land.soft[i] += (Math.clamp(this.land.soft[i], 0, 4) - this.land.soft[i]) * Math.clamp((76 - Math.abs(x)) / 14F, 0, 1);
        }
        // the way up, broad and even
        for (int z = 24; z <= CASTLE - WIDE + 6; z++) for (int x = -7; x <= 7; x++) {
            int px = this.g.px(x, -z), pz = this.g.pz(x, -z), i = this.land.index(px, pz);
            float h = this.high * Math.clamp((z - 25) / (float) (CASTLE - WIDE - 5 - 25), 0, 1);
            if (z > CASTLE - WIDE - 4) {
                // the guards stand beside it
                if (Math.abs(x) <= 5) this.land.pad(px, pz, this.high, Math.abs(x) <= 2 ? Land.STREET : Land.PROP);
                continue;
            }
            this.land.soft[i] = Math.abs(x) <= 4 ? h : h + (this.land.soft[i] - h) * (Math.abs(x) - 4) / 4F;
            this.land.use[i] = Math.abs(x) <= 2 ? Land.STREET : Math.abs(x) <= 5 ? Land.PROP : Land.KEEP;
        }
        // the court before the great hall
        for (int x = -12; x <= 12; x++) for (int z = -5; z <= WIDE - 3; z++) if (Math.hypot(x, Math.max(0, z - 22)) < 13) this.land.pad(this.c.px(x, z), this.c.pz(x, z), this.high, Land.PLAZA);
        for (int x = -2; x <= 2; x++) for (int z = 20; z <= WIDE - 3; z++) this.land.pad(this.c.px(x, z), this.c.pz(x, z), this.high, Land.STREET);
        this.hall = this.fixed(this.c, -9, -41, 19, 36, 9, 1, Rotation.NONE, this.high);
        this.west = this.fixed(this.c, -31, -41, 21, 27, 10, 1, Rotation.NONE, this.high);
        this.east = this.fixed(this.c, 10, -41, 21, 27, 10, 1, Rotation.NONE, this.high);
        this.barracks = this.fixed(this.c, -38, 24, 23, 21, 11, 3, Rotation.COUNTERCLOCKWISE_90, this.high);
        this.stable = this.fixed(this.c, 38, 10, 21, 15, 10, 3, Rotation.CLOCKWISE_90, this.high);
        for (int x = -30; x <= 30; x++) for (int z = -13; z <= -10; z++) if (this.land.use(this.c.px(x, z), this.c.pz(x, z)) == Land.FREE || this.land.use(this.c.px(x, z), this.c.pz(x, z)) == Land.YARD) this.land.pad(this.c.px(x, z), this.c.pz(x, z), this.high, Land.STREET);
        // nobody else builds here
        for (int x = -WIDE; x <= WIDE; x++) for (int z = -WIDE; z <= WIDE; z++) {
            int px = this.c.px(x, z), pz = this.c.pz(x, z);
            if (this.land.use(px, pz) == Land.FREE) this.land.pad(px, pz, this.high, Land.KEEP);
        }
    }

    /** gives back the slopes of the hill, for grass and trees */
    void slopes() {
        for (int i = 0; i < this.land.use.length; i++) if (this.land.use[i] == Land.KEEP) this.land.use[i] = Land.FREE;
    }

    /** the whole castle; the ground has to be settled */
    void castle() {
        this.hall();
        this.wing(this.west, true);
        this.wing(this.east, false);
        this.guards();
        this.stables();
        this.ward();
        this.garden();
    }

    /** a passage two blocks high between a wing and the hall, or none if there is no floor on the other side */
    private void passage(int side, int z, Room room, int inner) {
        if (!room.free(inner, z + 41)) return;
        room.keep(inner, z + 41);
        for (int x = 8; x <= 11; x++) for (int a = -1; a <= 1; a++) for (int y = 0; y <= 3; y++) {
            boolean in = a == 0 && y > 0 && y < 3;
            if (x == 10 && !in) this.c.set(side * x, y, z + a, this.wall.at(side * x, y, z + a));
            if (in) this.c.air(side * x, y, z);
        }
        this.c.set(side * 10, 1, z, this.k.carpet + "_carpet");
    }

    /** two thrones at the end of a hall as high as a church */
    private void hall() {
        Look k = this.k;
        Brush b = this.hall.brush();
        int c = 9, tall = 17;
        Paint floor = (x, y, z) -> Kit.of((x + z & 1) == 0 ? k.marble : k.checker);
        for (int x = 0; x <= 18; x++) for (int z = 0; z <= 35; z++) {
            boolean in = x > 0 && x < 18 && z > 0 && z < 32, body = z <= 32;
            b.set(x, 0, z, !body ? this.foot.at(x, 0, z) : x == 0 || x == 18 ? this.foot.at(x, 0, z) : Math.abs(x - c) == 3 ? Kit.of(k.capital) : floor.at(x, 0, z));
            for (int y = 1; y <= tall; y++) {
                if (!body || in) b.air(x, y, z);
                else b.set(x, y, z, y == 1 ? this.foot.at(x, y, z) : y == 11 || y == tall ? Kit.of(k.capital) : this.wall.at(x, y, z));
            }
        }
        // ribs outside and high windows over the wings
        for (int side = 0; side <= 18; side += 18) for (int z = 0; z <= 32; z++) {
            boolean rib = z % 5 == 1;
            if (rib) for (int y = 1; y <= tall; y++) b.set(side, y, z, y % 6 == 5 ? k.capital : k.pillar);
            else if (z % 5 != 2 && z % 5 != 0 && z > 2 && z < 31) for (int y = 12; y <= 15; y++) b.set(side, y, z, k.window);
        }
        // pillars, with galleries of light between them
        for (int z = 6; z <= 30; z += 5) for (int side = -1; side <= 1; side += 2) {
            int x = c + side * 6;
            for (int y = 1; y <= tall; y++) b.set(x, y, z, y == 1 || y == 10 || y == tall ? k.capital : k.pillar);
            for (Direction f : Kit.SIDES) {
                b.stairs(x + f.getStepX(), 1, z + f.getStepZ(), k.marble, f.getOpposite(), false);
                b.stairs(x + f.getStepX(), 10, z + f.getStepZ(), k.marble, f.getOpposite(), true);
            }
            b.lamp(x - side, 9, z, this.s.lamp, 1);
            b.set(x - side, 7, z, Kit.facing(Kit.of(this.s.banner + "_wall_banner"), side > 0 ? Kit.W : Kit.E));
            for (int x2 = Math.min(x, c + side * 8); x2 <= Math.max(x, c + side * 8); x2++) if (x2 != x) b.set(x2, 11, z, k.capital);
        }
        this.cover(b, 0, 18, 0, 32, tall);
        // the steps and the thrones
        for (int x = c - 6; x <= c + 6; x++) for (int z = 1; z <= 6; z++) for (int y = 1; y <= 3; y++) {
            int far = Math.max(Math.abs(x - c) - 3, z - 3);
            if (y <= 3 - far) if (y == 3 - far && far > 0 && (Math.abs(x - c) - 3 < z - 3)) b.stairs(x, y, z, k.marble, Kit.N, false);
            else if (y == 3 - far && far > 0 && Math.abs(x - c) - 3 > z - 3) b.stairs(x, y, z, k.marble, x < c ? Kit.E : Kit.W, false);
            else b.set(x, y, z, k.marble);
        }
        for (int side = -1; side <= 1; side += 2) {
            int x = c + side;
            b.set(x, 4, 2, Kit.facing(Kit.of(this.dark ? "crimson_stairs" : this.s.dark + "_stairs"), Kit.N));
            b.set(x, 5, 1, "gold_block");
            b.set(x, 4, 1, "gold_block");
            b.set(x, 6, 1, k.capital);
            b.set(c + side * 2, 4, 2, "gold_block");
            b.set(c + side * 2, 5, 2, "candle[lit=true,candles=3]");
            b.set(c + side * 4, 4 - 1, 1, k.capital);
            b.set(c + side * 4, 4, 1, this.dark ? "soul_campfire[lit=true]" : "campfire[lit=true]");
            for (int y = 14; y >= 9; y -= 5) b.set(c + side * 4, y, 1, Kit.facing(Kit.of(this.s.banner + "_wall_banner"), Kit.S));
        }
        b.set(c, 4, 1, "gold_block");
        b.set(c, 5, 1, k.light);
        // a great window behind them
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 8; y++) {
            double r = Math.hypot(x, Math.max(0, y - 5));
            if (r <= 3.3) b.set(c + x, 8 + y, 0, x == 0 && y > 3 || y == 5 ? Kit.of(k.window) : Kit.of((x + y) % 3 == 0 ? k.carpet + "_stained_glass_pane" : "yellow_stained_glass_pane"));
        }
        for (int z = 7; z <= 32; z++) for (int x = c - 1; x <= c + 1; x++) b.set(x, 1, z, x == c ? k.carpet + "_carpet" : this.dark ? "black_carpet" : "yellow_carpet");
        for (int z : new int[]{9, 18, 27}) this.wheel(b, c, 11, z, tall - 1);
        // the way in: an arch, and over it a rose
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 7 - Math.abs(x) / 2 * 2; y++) b.air(c + x, y, 32);
        b.set(c - 2, 1, 32, k.pillar);
        b.set(c + 2, 1, 32, k.pillar);
        for (int y = 2; y <= 5; y++) for (int side = -2; side <= 2; side += 4) b.set(c + side, y, 32, k.pillar);
        for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) if (Math.hypot(x, y) <= 3.2) b.set(c + x, 13 + y, 32, Math.hypot(x, y) > 2.4 ? k.capital : (x * x + y * y) % 3 == 0 ? k.window : k.carpet + "_stained_glass_pane");
        for (int side = -1; side <= 1; side += 2) {
            // slim turrets at the corners of the front
            for (int y = 1; y <= 24; y++) for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) b.set(c + side * (8 + dx), y, 32 + dz, y % 6 == 5 ? Kit.of(k.capital) : this.wall.at(c + side * 8 + dx, y, 32 + dz));
            this.cap(b, c + side * 8 + (side > 0 ? 0 : -1), 25, 32);
            b.set(c + side * 4, 3, 33, this.s.lamp);
            b.set(c + side * 4, 2, 33, this.s.rail);
            b.set(c + side * 4, 1, 33, k.capital);
            for (int y = 9; y >= 6; y -= 3) b.set(c + side * 5, y, 33, Kit.facing(Kit.of(this.s.banner + "_wall_banner"), Kit.S));
            this.site.post(b.pos(c + side * 3, 1, 34), Job.KNIGHT, 1, this.hall.house());
            for (int z : new int[]{11, 21}) this.site.post(b.pos(c + side * 4, 1, z), Job.KNIGHT, 2, this.hall.house());
        }
        // benches for those who wait
        for (int z : new int[]{13, 14, 15, 23, 24, 25}) for (int side = -1; side <= 1; side += 2) b.set(c + side * 8, 1, z, Kit.facing(Kit.of(this.s.dark + "_stairs"), side > 0 ? Kit.E : Kit.W));
        this.site.post(b.pos(c - 1, 4, 3), Job.LORD, 0, this.hall.house());
        this.site.post(b.pos(c + 1, 4, 3), Job.LORD, 0, this.hall.house());
        this.site.post(b.pos(c + 4, 1, 8), Job.MAGE, 2, this.hall.house());
        this.site.post(b.pos(c - 4, 1, 8), Job.PRIEST, 2, this.hall.house());
        Building known = this.site.building(this.hall).is("palace").high(tall);
        known.part(Access.FORBIDDEN, "palace", c - 6, 1, 0, c + 6, 9, 5).part(Access.PUBLIC, "palace", 0, 0, 0, 18, tall, 35);
        known.door = b.pos(c, 1, 34);
        this.site.doors.set(this.site.doors.indexOf(b.pos(c, 1, 36)) < 0 ? 0 : this.site.doors.indexOf(b.pos(c, 1, 36)), b.pos(c, 1, 34));
    }

    /** the roof of a long building, as its lineage makes them */
    private void cover(Brush b, int x0, int x1, int z0, int z1, int tall) {
        Look k = this.k;
        int half = (x1 - x0) / 2;
        switch (k.crown) {
            case PEAK -> {
                new Temples(this.site).gable(b, x0, x1, z0, z1, tall, k.roof, k.rake, this.wall);
                // beams under it, and a slim spire on the ridge
                for (int z = z0 + 6; z < z1; z += 5) for (int x = 1; x < half; x++) for (int side = -1; side <= 1; side += 2) b.set((x0 + x1) / 2 + side * (half - x), tall + x, z, this.s.dark + "_planks");
                for (int z = z0 + 6; z < z1; z += 5) for (int x = x0 + 5; x <= x1 - 5; x++) b.set(x, tall + 4, z, Kit.with(Kit.of("stripped_" + this.s.dark + "_log"), "axis", "x"));
                int top = tall + half + 1, mz = (z0 + z1) / 2, mx = (x0 + x1) / 2;
                b.box(mx - 1, top - 1, mz - 1, mx + 1, top + 3, mz + 1, this.wall);
                for (Direction f : Kit.SIDES) b.set(mx + f.getStepX(), top + 2, mz + f.getStepZ(), k.window);
                new Works(this.site).spire(b, mx, top + 4, mz, 2, 2, k.roof, k.rake);
            }
            case FLAT -> {
                for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                    int rim = Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z)), y = tall + Math.min(4, rim / 2);
                    if (rim < 8) {
                        b.set(x, y + 1, z, rim % 2 == 0 ? k.roof : k.rake);
                        if (rim % 2 == 0 && rim > 0) b.set(x, y, z, k.rake);
                    } else b.set(x, tall + 5, z, k.light);
                    for (int q = tall + 1; q <= y && rim > 0; q++) if (b.get(x, q, z) == null) b.air(x, q, z);
                    if (rim == 0 && (x + z) % 4 < 2) b.set(x, tall + 2, z, k.marble);
                }
            }
            case DOME -> {
                for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
                    int rim = Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z));
                    b.set(x, tall + 1, z, rim == 0 ? k.capital : k.marble);
                    if (rim == 0 && (x + z) % 3 == 0) b.set(x, tall + 2, z, this.s.rail);
                }
                for (int i = 0; i < 3; i++) {
                    double cz = z0 + (z1 - z0) * (i * 2 + 1) / 6.0, r = i == 1 ? 7 : 4.6;
                    int mid = (int) Math.round(cz), mx = (x0 + x1) / 2;
                    b.drum(mx, mid, -1, r - 1, tall + 1, tall + 1, (_, _, _) -> Kit.AIR);
                    b.ball(mx, tall + 1, mid, r, r * 1.05, r, 1, tall + 2, this.site.mix(k.roof));
                    b.drum(mx, mid, r - 1, r, tall + 1, tall + 2, k.capital);
                    int top = (int) Math.round(tall + 1 + r * 1.05);
                    for (int q = 1; q <= 3; q++) b.set(mx, top + q, mid, q == 3 ? "lightning_rod" : "gold_block");
                }
            }
        }
    }

    /** the point of a small tower of two by two */
    private void cap(Brush b, int x, int y, int z) {
        switch (this.k.crown) {
            case PEAK -> {
                for (int dx = -1; dx <= 2; dx++) for (int dz = -1; dz <= 2; dz++) {
                    boolean out = dx < 0 || dx > 1 || dz < 0 || dz > 1;
                    if (out) b.slab(x + dx, y, z + dz, this.k.rake, false);
                    else for (int q = 0; q <= 5; q++) b.set(x + dx, y + q, z + dz, q == 5 ? this.k.rake : this.k.roof);
                }
                b.set(x, y + 6, z, "lightning_rod");
            }
            case FLAT -> {
                for (int dx = -1; dx <= 2; dx++) for (int dz = -1; dz <= 2; dz++) b.set(x + dx, y, z + dz, this.k.capital);
                for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) b.set(x + dx, y + 1, z + dz, (dx + dz) % 2 == 0 ? "campfire[lit=true]" : this.k.capital);
            }
            case DOME -> {
                for (int dx = -1; dx <= 2; dx++) for (int dz = -1; dz <= 2; dz++) b.set(x + dx, y, z + dz, this.k.rake);
                for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) for (int q = 1; q <= 3; q++) b.set(x + dx, y + q, z + dz, q < 3 ? this.k.roof : "gold_block");
            }
        }
    }

    /** a wheel of candles that hangs from the roof */
    private void wheel(Brush b, int cx, int y, int cz, int from) {
        for (int q = y + 1; q <= from + 3; q++) if (b.free(cx, q, cz)) b.set(cx, q, cz, "iron_chain");
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            int far = Math.abs(x) + Math.abs(z);
            if (far == 0) b.set(cx, y, cz, this.k.light);
            else if (far == 1 || far == 2 && x * z == 0) b.set(cx + x, y, cz + z, this.s.dark + "_slab[type=top]");
            else if (far == 3) {
                b.set(cx + x, y, cz + z, this.s.dark + "_slab[type=top]");
                b.set(cx + x, y + 1, cz + z, "candle[lit=true,candles=3]");
            }
        }
    }

    private House house(Lot lot, int door, int high) {
        House h = new House(this.site, this.s, lot, door);
        h.high = high;
        h.shutters = false;
        h.path = false;
        h.pitch = 1;
        h.wall = this.k.wall;
        h.upper = this.k.wall;
        h.roof = this.k.roof;
        h.rake = this.k.rake;
        h.flat = this.k.crown != Crown.PEAK;
        return h;
    }

    /** the west wing has the kitchen and the banquets, the east wing the books, the maps and the rooms of the family */
    private void wing(Lot lot, boolean west) {
        House h = this.house(lot, 10, 5);
        h.wing(1, 1, 19, 25, 2, false).shell();
        Room low = h.rooms[0];
        int inner = west ? 18 : 2;
        for (int z : new int[]{-20, -30}) this.passage(west ? -1 : 1, z, low, inner);
        h.stairs();
        var parts = low.split(false, 11, this.k.wall, this.s.door);
        Room back = parts.getFirst(), front = parts.getLast();
        if (west) {
            h.chimney(back.hearth(this.s.chimney));
            back.work(Job.COOK, 2, back.kitchen());
            back.work(Job.COOK, 6, back.kitchen());
            for (int i = 0; i < 3; i++) back.barrels("shop_food");
            back.table(true);
            back.thing("smoker", false);
            for (int i = 0; i < 6; i++) front.table(true);
            front.rug(3, 3);
            front.chest("rich_house");
            front.plant();
            front.shelves(2);
        } else {
            for (int i = 0; i < 7; i++) back.shelves(3);
            back.table(true);
            back.thing("lectern", false);
            back.thing("cartography_table", false);
            back.work(Job.MAGE, 5, 10, 5);
            h.chimney(front.hearth(this.s.chimney));
            front.rug(3, 2);
            front.table(true);
            front.table(true);
            front.chest("rich_house");
            front.shelves(3);
            front.thing("lectern", false);
            front.fill("rich_house");
            Palace.vault(this.site, lot, h, back, 10);
        }
        back.lamps(5);
        front.lamps(5);
        if (h.reached > 1) {
            Room up = h.rooms[1];
            if (west) {
                int n = 0;
                while (n < 12 && up.bed(false, true)) n++;
                up.chest("barracks");
                up.barrels("barracks");
                up.table(false);
                up.fill("barracks");
            } else {
                up.chest("royal");
                h.bedrooms(1, 8, 9);
            }
        }
        h.light();
        // a part of the palace, but not one that anybody has to look for
        Building known = this.site.building(lot).is("court");
        known.part(Access.FORBIDDEN, "palace", 0, -1, 0, 20, 30, 26).part(Access.FORBIDDEN, "vault", 0, -11, 0, 20, -2, 26);
        // the great door is the one of the hall
        known.door = null;
    }

    /** the house of the royal guard and the yard where they train */
    private void guards() {
        Brush b = this.barracks.brush();
        House h = this.house(this.barracks, 11, 4);
        h.wing(1, 1, 21, 11, 2, true).shell().stairs();
        Room r = h.rooms[0];
        r.thing("anvil", false);
        r.thing("grindstone[face=floor]", false);
        r.table(true);
        r.table(true);
        r.chest("barracks");
        r.barrels("barracks");
        r.kitchen();
        r.work(Job.GUARD, 3, 11, 6);
        int n = 0;
        for (int k = h.reached - 1; k >= 0; k--) while (n < 14 && h.rooms[k].bed(false, true)) n++;
        if (h.reached > 1) h.rooms[1].chest("barracks");
        h.light();
        Paint sand = this.site.mix("coarse_dirt*2,gravel,packed_mud");
        for (int x = 0; x <= 22; x++) for (int z = 13; z <= 20; z++) {
            b.set(x, 0, z, sand.at(x, 0, z));
            boolean rim = x == 0 || x == 22 || z == 20;
            if (rim && Math.abs(x - 11) > 2) b.set(x, 1, z, this.s.fence);
        }
        for (int x = 3; x <= 19; x += 4) if (Math.abs(x - 11) > 1) {
            b.set(x, 1, 14, this.s.fence);
            b.set(x, 2, 14, "target");
            if (x % 8 == 3) b.set(x, 3, 14, "carved_pumpkin[facing=south]");
        }
        this.site.post(b.pos(5, 1, 17), Job.GUARD, 4, this.barracks.house());
        this.site.post(b.pos(17, 1, 17), Job.GUARD, 5, this.barracks.house());
        this.site.post(b.pos(14, 1, 18), Job.KNIGHT, 5, this.barracks.house());
        this.site.building(this.barracks).is("barracks");
    }

    /** stalls for the horses of the court, open to the yard */
    private void stables() {
        Brush b = this.stable.brush();
        Paint floor = this.site.mix("coarse_dirt*2,packed_mud,gravel");
        for (int x = 0; x <= 20; x++) for (int z = 0; z <= 14; z++) {
            b.set(x, 0, z, floor.at(x, 0, z));
            for (int y = 1; y <= 5; y++) b.air(x, y, z);
            boolean box = x % 5 == 0 && z <= 5;
            if (z == 0 || box && z < 5) for (int y = 1; y <= 4; y++) b.set(x, y, z, y <= 2 || z == 0 ? y == 1 ? this.foot.at(x, y, z) : this.wall.at(x, y, z) : Kit.AIR);
            if (box && z == 5) for (int y = 1; y <= 4; y++) b.set(x, y, z, this.k.pillar);
            if (z == 5 && x % 5 != 0) b.set(x, 1, z, x % 5 == 2 ? Kit.with(Kit.of(this.s.gate), "facing", "south") : Kit.of(this.s.fence));
            if (z <= 6) b.slab(x, 5 + (z < 3 ? 1 : 0), z, this.k.roof, z >= 3 && z < 5);
            if (z > 0 && z < 4 && x % 5 == 1) b.set(x, 1, z, z == 1 ? "hay_block" : "air");
        }
        for (int i = 0; i < 4; i++) {
            b.lamp(i * 5 + 3, 4, 3, this.s.lamp, 0);
            if (i != 2) this.site.plan.beasts.add(new Plan.Beast(b.pos(i * 5 + 3, 1, 3), "horse"));
        }
        for (int x = 8; x <= 12; x++) for (int z = 9; z <= 10; z++) if (x != 10) b.set(x, 1, z, x == 8 || x == 12 ? "hay_block" : "water_cauldron[level=3]");
        this.site.post(b.pos(10, 1, 8), Job.TAMER, 5, this.stable.house());
        this.site.building(this.stable).is("stables");
    }

    /** walls with a walk on them, a tower in every corner and the inner gate */
    private void ward() {
        for (int x = -WIDE; x <= WIDE; x++) for (int z = -WIDE; z <= WIDE; z++) {
            int far = Math.max(Math.abs(x), Math.abs(z));
            if (far < WIDE - 2 || Math.abs(x) <= 2 && z > 0) continue;
            for (int y = -3; y <= WALK; y++) this.c.set(x, y, z, y == WALK ? Kit.of(this.k.marble) : y <= 1 ? this.foot.at(x, y, z) : y == 6 && far == WIDE ? Kit.of(this.k.capital) : this.wall.at(x, y, z));
            for (int y = 1; y <= 4; y++) this.c.air(x, WALK + y, z);
            int along = Math.abs(x) == far ? z : x;
            if (far == WIDE) for (int y = 1; y <= (Math.floorMod(along, 4) < 2 ? 2 : 1); y++) this.c.set(x, WALK + y, z, this.wall.at(x, y, z));
            else if (far == WIDE - 2) this.c.set(x, WALK + 1, z, this.s.rail);
        }
        // the foot of the wall goes down into the hill
        for (int x = -WIDE - 1; x <= WIDE + 1; x++) for (int z = -WIDE - 1; z <= WIDE + 1; z++) {
            int far = Math.max(Math.abs(x), Math.abs(z));
            if (far != WIDE + 1 || Math.abs(x) <= 2 && z > 0) continue;
            for (int y = -4; y <= 0; y++) this.c.set(x, y, z, this.foot.at(x, y, z));
            this.c.stairs(x, 1, z, this.k.marble, Math.abs(x) == far ? x > 0 ? Kit.W : Kit.E : z > 0 ? Kit.N : Kit.S, false);
        }
        int t = WIDE - 4;
        for (int side = -1; side <= 1; side += 2) {
            this.tower(side * t, -t, Rotation.NONE, new int[][]{{-side, 0}, {0, 1}}, false);
            this.tower(side * t, t, Rotation.CLOCKWISE_180, new int[][]{{-side, 0}, {0, -1}}, false);
            this.tower(side * 9, WIDE - 1, Rotation.CLOCKWISE_180, new int[][]{{1, 0}, {-1, 0}}, true);
        }
        // over the gate
        for (int x = -4; x <= 4; x++) for (int z = WIDE - 3; z <= WIDE + 1; z++) for (int y = 0; y <= WALK + 2; y++) {
            boolean way = Math.abs(x) <= 2 && y > 0 && y <= 6 - (Math.abs(x) == 2 ? 1 : 0);
            if (way) this.c.air(x, y, z);
            else if (y == 0) this.c.set(x, y, z, this.k.marble);
            else if (y <= WALK) this.c.set(x, y, z, y == WALK ? Kit.of(this.k.marble) : this.wall.at(x, y, z));
            else if ((z == WIDE - 3 || z == WIDE + 1) && (y == WALK + 1 || Math.floorMod(x, 2) == 0)) this.c.set(x, y, z, this.wall.at(x, y, z));
            else this.c.air(x, y, z);
        }
        for (int x = -1; x <= 1; x++) this.c.set(x, 6, WIDE - 1, "iron_bars");
        this.c.set(0, 8, WIDE + 2, Kit.facing(Kit.of(this.s.banner + "_wall_banner"), Kit.S));
        for (int side = -1; side <= 1; side += 2) {
            this.site.post(this.c.pos(side * 3, 1, WIDE + 3), Job.GUARD, 1, -1);
            this.site.post(this.c.pos(side * 4, 1, WIDE - 6), Job.KNIGHT, 3, -1);
            this.site.post(this.c.pos(side * 22, WALK + 1, WIDE - 1), Job.GUARD, 7, -1);
            // posts of the way up
            for (int z = WIDE + 6; z <= WIDE + 30; z += 8) {
                int px = this.c.px(side * 4, z), pz = this.c.pz(side * 4, z), y = this.land.level(px, pz);
                for (int q = -2; q <= 3; q++) this.site.plan.set(px, y + q, pz, q < 2 ? this.foot.at(px, q, pz) : Kit.of(q == 2 ? this.s.rail : this.s.lamp));
            }
        }
    }

    /** @param ways to where the walk of the walls goes on */
    private void tower(int cx, int cz, Rotation look, int[][] ways, boolean gate) {
        Brush b = this.c.at(cx, 0, cz).turned(look).at(-7, 0, -7);
        Lot lot = new Lot(b, 15, 15, this.site.houses++, this.site.dice);
        for (int x = 0; x < 15; x++) for (int z = 0; z < 15; z++) if (Math.hypot(x - 7, z - 7) < 5.6) {
            this.land.pad(b.px(x, z), b.pz(x, z), this.high, Land.WALL);
            for (int y = -4; y < 0; y++) b.set(x, y, z, this.foot.at(x, y, z));
        }
        House h = new House(this.site, this.s, lot, 7);
        h.shutters = false;
        h.path = false;
        h.wall = this.k.wall;
        h.upper = this.k.wall;
        h.roof = this.k.roof;
        h.rake = this.k.rake;
        h.pitch = 2;
        h.round(7, 7, switch (this.k.crown) {
            case PEAK -> House.Cover.CONE;
            case FLAT -> House.Cover.FLAT;
            case DOME -> House.Cover.DOME;
        }, 4.6, 4.6, 4.6, gate ? 4.6 : 5.2).shell();
        for (int[] way : ways) for (int x = 0; x < 15; x++) for (int z = 0; z < 15; z++) {
            Palace.BlockAt at = Palace.to(this.c, b, x, z);
            int along = (at.x() - cx) * way[0] + (at.z() - cz) * way[1], off = Math.abs(Math.max(Math.abs(at.x()), Math.abs(at.z())) - WIDE + 1);
            if (along < 2 || along > 7 || off > 1) continue;
            h.rooms[2].keep(x, z);
            if (along > 3) for (int q = 1; q <= (off == 0 ? 3 : 2); q++) if (b.get(x, WALK + q, z) != null) b.air(x, WALK + q, z);
        }
        h.stairs();
        for (int k = 0; k < h.reached; k++) {
            Room room = h.rooms[k];
            switch (k) {
                case 0 -> {
                    room.barrels("barracks");
                    room.thing("target", false);
                }
                case 1 -> {
                    room.bed(false, true);
                    room.bed(false, true);
                }
                case 2 -> room.barrels("barracks");
                default -> {
                    room.bed(false, true);
                    room.chest("barracks");
                }
            }
        }
        h.light();
        if (h.reached >= 4 && !gate) h.rooms[3].work(Job.GUARD, 6, 7, 7);
        this.site.doors.add(b.pos(7, 1, 13));
        this.site.building(lot).is("tower").door = b.pos(7, 1, 13);
    }

    /** the gardens of the court, and in the middle of it the well or the tree of the founder */
    private void garden() {
        for (int side = -1; side <= 1; side += 2) for (int x = 14; x <= 38; x++) for (int z = 14; z <= 38; z++) {
            int px = side * x;
            if (this.land.use(this.c.px(px, z), this.c.pz(px, z)) != Land.KEEP && this.land.use(this.c.px(px, z), this.c.pz(px, z)) != Land.YARD) continue;
            boolean path = x == 26 || z == 26 || x < 16, hedge = !path && (Math.abs(x - 26) == 2 || Math.abs(z - 26) == 2) && Math.abs(x - 26) >= 2 && Math.abs(z - 26) >= 2;
            if (path) {
                this.land.use(this.c.px(px, z), this.c.pz(px, z), Land.STREET);
                continue;
            }
            this.c.set(px, 0, z, this.s.turf);
            if (hedge) this.c.set(px, 1, z, Kit.with(this.site.mix(this.s.bush).at(px, 1, z), "persistent", "true"));
            else if (Math.floorMod(x * 7 + z * 3, 5) < 2) this.c.set(px, 1, z, Kit.of(this.site.any(this.s.flowers)));
        }
        if (this.site.race == dragonheroes.Race.ELF) {
            this.great(this.c, 0, 22);
            return;
        }
        this.c.drum(0, 22, -1, 4, 0, 0, this.k.marble);
        this.c.drum(0, 22, 3, 4, 1, 1, this.k.marble);
        this.c.drum(0, 22, -1, 3, 1, 1, "water");
        this.c.box(-1, 1, 21, 1, 2, 23, this.k.capital);
        this.figure(this.c.at(0, 2, 22), 1);
    }

    /** an old tree, taller than the walls */
    private void great(Brush b, int cx, int cz) {
        Paint bark = this.site.mix("oak_wood*4,moss_block"), leaf = this.site.mix("oak_leaves[persistent=true]*3,azalea_leaves[persistent=true]*2,flowering_azalea_leaves[persistent=true]");
        b.drum(cx, cz, 3, 4, 1, 1, this.k.marble);
        b.drum(cx, cz, -1, 3, 1, 1, "moss_block");
        for (int y = 1; y <= 22; y++) b.drum(cx, cz, -1, y < 4 ? 2.6 - y * 0.3 : y < 14 ? 1.5 : 1, y, y, bark);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI * 2 / 11 + 0.3, out = i == 11 ? 0 : 6 + this.site.dice.nextDouble() * 4, h = 19 + (i == 11 ? 7 : this.site.dice.nextDouble() * 6), r = 3.6 + this.site.dice.nextDouble() * 1.4, ex = cx + Math.cos(a) * out, ez = cz + Math.sin(a) * out;
            b.line(cx, 15, cz, ex, h, ez, 0.4, bark);
            for (int x = (int) (ex - r - 1); x <= ex + r + 1; x++) for (int y = (int) (h - r); y <= h + r; y++) for (int z = (int) (ez - r - 1); z <= ez + r + 1; z++)
                if (Math.sqrt((x - ex) * (x - ex) + (y - h) * (y - h) * 1.7 + (z - ez) * (z - ez)) + this.site.plan.noise(x * 0.6, y * 0.6, z * 0.6) * 1.4 < r && b.get(x, y, z) == null) b.set(x, y, z, leaf.at(x, y, z));
            if (i % 3 == 0) b.lamp((int) Math.round(ex), (int) Math.round(h - 3), (int) Math.round(ez), this.s.lamp, 2);
        }
    }

    /** The founder, in stone, with a crown and a sword before them. It stands on this height and looks to the south. */
    void figure(Brush b, int size) {
        String stone = this.dark ? "polished_blackstone" : this.site.race == dragonheroes.Race.DWARF ? "polished_tuff" : "smooth_quartz", cloth = this.k.wall.contains("red_sandstone") ? "cut_sandstone" : this.dark ? "polished_basalt" : "polished_andesite", step = stone;
        if (size == 1) {
            // in the wild somebody has been here before
            String gold = this.site.kind == Kind.HAMLET ? "waxed_exposed_chiseled_copper" : "gold_block";
            b.set(-1, 1, 0, cloth);
            b.set(1, 1, 0, cloth);
            b.set(-1, 2, 0, cloth);
            b.set(1, 2, 0, cloth);
            b.box(-1, 3, 0, 1, 4, 0, stone);
            for (int side = -1; side <= 1; side += 2) b.set(side * 2, 4, 0, Kit.with(Kit.facing(Kit.of(Kit.kin(step, "stairs")), side > 0 ? Kit.W : Kit.E), "half", "top"));
            b.set(0, 5, 0, stone);
            b.set(0, 6, 0, gold);
            for (int y = 1; y <= 4; y++) b.set(0, y, 1, y == 4 ? gold : this.s.rail);
            return;
        }
        String robe = this.k.carpet + "_terracotta";
        // boots and legs, a long tunic, and a belt
        for (int side = -1; side <= 1; side += 2) {
            b.box(side * 2, 1, 0, side, 2, 1, cloth);
            b.box(side * 2, 3, 0, side, 6, 0, stone);
            b.set(side, 1, 2, cloth);
            // sleeves, and the hands that meet before the breast
            b.box(side * 3, 10, 0, side * 4, 13, 0, stone);
            b.box(side * 4, 9, 0, side * 4, 10, 1, stone);
            b.box(side * 3, 9, 2, side * 2, 9, 2, stone);
            b.set(side * 3, 9, 1, stone);
            b.set(side, 9, 3, stone);
            b.set(side * 2, 9, 3, stone);
            b.set(side * 4, 14, 0, Kit.with(Kit.of(Kit.kin(step, "slab")), "type", "bottom"));
            b.set(side * 3, 14, 0, "gold_block");
        }
        b.box(-2, 6, 0, 2, 8, 1, stone);
        b.box(-2, 9, 0, 2, 9, 1, "gold_block");
        b.box(-2, 10, 0, 2, 13, 1, stone);
        // the cape falls to the ground
        for (int y = 1; y <= 13; y++) for (int x = -3; x <= 3; x++) if (Math.abs(x) <= (y > 9 ? 2 : 3)) b.set(x, y, y < 4 ? -2 : -1, robe);
        b.set(0, 14, 0, stone);
        b.box(-1, 15, -1, 1, 17, 1, stone);
        b.set(0, 15, 2, this.site.race == dragonheroes.Race.DWARF ? "polished_andesite" : "air");
        if (this.site.race == dragonheroes.Race.DWARF) b.box(-1, 13, 2, 1, 14, 2, "polished_andesite");
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            b.set(x, 18, z, "gold_block");
            if (x != 0 && z != 0) b.set(x, 19, z, "gold_block");
        }
        // the sword, its point on the ground
        for (int y = 1; y <= 8; y++) b.set(0, y, 3, y == 1 ? "iron_bars" : "iron_block");
        for (int x = -2; x <= 2; x++) b.set(x, 8, 3, "gold_block");
        b.set(0, 9, 3, stone);
        b.set(0, 10, 3, "gold_block");
    }

    /** the great monument of the main square */
    void founder() {
        Brush b = this.g.at(0, 0, 0);
        b.drum(0, 0, -1, 8, 0, 0, this.k.marble);
        b.drum(0, 0, 7, 8, 1, 1, this.k.marble);
        b.drum(0, 0, 4, 7, 0, 0, this.k.checker);
        b.drum(0, 0, 4, 7, 1, 1, "water");
        b.drum(0, 0, -1, 4.6, 1, 2, this.k.capital);
        b.drum(0, 0, -1, 4, 3, 3, this.k.marble);
        this.figure(b.at(0, 3, 0), 2);
        for (int i = 0; i < 8; i++) {
            int x = (int) Math.round(Math.cos(i * Math.PI / 4) * 8), z = (int) Math.round(Math.sin(i * Math.PI / 4) * 8);
            b.set(x, 2, z, this.s.rail);
            b.set(x, 3, z, this.s.lamp);
        }
    }

    // ---- learning

    /** Three wings around a lawn: the library, the lecture hall and the rooms of those who study, and a tower for the stars. */
    void university(Lot lot) {
        Brush b = lot.brush();
        House h = this.house(lot, 20, 5);
        h.wing(1, 1, 39, 12, 2, true).wing(1, 1, 11, 33, 2, false).wing(29, 1, 39, 33, 2, false).wing(15, 1, 25, 14, 3, false).shell().stairs();
        var parts = new java.util.ArrayList<>(h.rooms[0].split(true, 12, this.k.wall, this.s.door));
        Room library = parts.getFirst();
        var rest = parts.getLast().split(true, 28, this.k.wall, this.s.door);
        Room middle = rest.getFirst(), lecture = rest.getLast();
        // without a wall between them the library is the room in the middle, and not all three at once
        if (this.site.design != null && parts.size() == 1) library = middle;
        for (int i = 0; i < 14; i++) library.shelves(2 + i % 2);
        library.table(true);
        library.table(true);
        library.table(true);
        library.thing("lectern", false);
        library.thing("lectern", false);
        library.chest("library");
        library.rug(1, 4);
        library.lamps(5);
        library.work(Job.MAGE, 1, 6, 24);
        library.work(Job.MAGE, 7, 6, 10);
        for (int i = 0; i < 9; i++) lecture.table(false);
        lecture.thing("lectern", false);
        lecture.thing("cartography_table", false);
        lecture.shelves(3);
        lecture.shelves(3);
        lecture.lamps(5);
        lecture.work(Job.MAGE, 2, 34, 24);
        h.chimney(middle.hearth(this.s.chimney));
        middle.table(true);
        middle.shelves(3);
        middle.plant();
        middle.plant();
        middle.rug(3, 2);
        middle.lamps(4);
        if (h.reached > 1) {
            Room up = h.rooms[1];
            var halves = new java.util.ArrayList<>(up.split(true, 13, this.k.wall, this.s.door));
            Room lab = halves.getFirst();
            for (int i = 0; i < 3; i++) lab.thing("brewing_stand", false);
            for (int i = 0; i < 2; i++) lab.thing("water_cauldron[level=3]", false);
            lab.shelves(3);
            lab.shelves(2);
            lab.barrels("shop_mage");
            lab.barrels("shop_mage");
            lab.chest("shop_mage");
            lab.table(true);
            lab.work(Job.MAGE, 6, 6, 20);
            lab.lamps(4);
            Room sleep = halves.getLast();
            int n = 0;
            while (n < 12 && sleep.bed(false, false)) n++;
            sleep.fill("house");
            sleep.shelves(3);
        }
        if (h.reached > 2) {
            Room top = h.rooms[2];
            int[] at = top.middle(1, 1);
            if (at != null) b.set(at[0], top.y, at[1], "enchanting_table");
            for (int i = 0; i < 6; i++) top.shelves(2);
            top.chest("shop_mage");
            top.work(Job.MAGE, 5, 20, 8);
        }
        h.light();
        // the lawn between the wings
        for (int x = 12; x <= 28; x++) for (int z = 15; z <= 34; z++) {
            boolean path = Math.abs(x - 20) <= 1 || z == 24 || z == 34 || x == 12 || x == 28;
            b.set(x, 0, z, path ? Kit.of(this.k.marble) : Kit.of(this.s.turf));
            for (int y = 1; y <= 4; y++) if (b.get(x, y, z) == null) b.air(x, y, z);
            if (!path && (z == 23 || z == 25 || Math.abs(x - 20) == 2 || z == 33)) b.set(x, 1, z, Kit.with(this.site.mix(this.s.bush).at(x, 1, z), "persistent", "true"));
            else if (!path && Math.floorMod(x * 3 + z * 5, 7) < 2) b.set(x, 1, z, Kit.of(this.site.any(this.s.flowers)));
        }
        b.drum(20, 24, -1, 2.4, 0, 0, this.k.marble);
        b.drum(20, 24, -1, 1.2, 1, 1, this.k.capital);
        for (int x = 18; x <= 22; x++) for (int z = 22; z <= 26; z++) if (Math.hypot(x - 20, z - 24) > 1.5 && Math.hypot(x - 20, z - 24) < 3) b.air(x, 1, z);
        // a globe of the world on its axis
        b.set(20, 2, 24, this.s.rail);
        b.ball(20, 5, 24, 1.9, 1.9, 1.9, 0, 3, this.site.mix("lapis_block*2,moss_block,prismarine_bricks"));
        b.set(20, 7, 24, "lightning_rod");
        this.site.post(b.pos(17, 1, 24), Job.MAGE, 8, lot.house());
        this.site.building(lot).is("university");
    }

    // ---- to be seen

    /** A ring of sand with seats around it. Four gates lead in, and from four of the corners one climbs to the seats. */
    void arena(Lot lot) {
        Look k = this.k;
        Brush b = lot.brush();
        int c = 22;
        Paint sand = this.site.mix("sand*4,smooth_sandstone,red_sand"), seat = this.site.mix(k.foot);
        for (int x = 0; x <= 44; x++) for (int z = 0; z <= 44; z++) {
            double r = Math.hypot(x - c, z - c), a = Math.atan2(z - c, x - c);
            if (r > 22.3) continue;
            int tier = (int) Math.floor(r) - 12, top = r < 10.5 ? 0 : r < 11.5 ? 4 : r < 13 ? 3 : r < 20.3 ? 3 + Math.max(0, tier) : 14;
            // the way in along an axis, and the way up on a diagonal
            int axis = Math.min(Math.abs(x - c), Math.abs(z - c));
            double turn = Math.abs(Math.abs(Math.toDegrees(a)) % 90 - 45), off = Math.sin(Math.toRadians(turn)) * r;
            boolean gate = axis <= 1 && r >= 10.5, stair = off < 1.6 && r >= 11.5 && turn < 30;
            for (int y = 1; y <= 17; y++) b.air(x, y, z);
            b.set(x, 0, z, r < 10.5 ? sand.at(x, 0, z) : gate || r > 21.4 ? Kit.of(k.marble) : this.foot.at(x, 0, z));
            if (r > 21.4) {
                // the outside: arches one over another
                int slice = (int) Math.floorMod(Math.round(Math.toDegrees(a) / 7.5), 48);
                boolean pier = slice % 3 == 0;
                for (int y = 1; y <= 14; y++) b.set(x, y, z, y == 5 || y == 10 || y == 14 ? Kit.of(k.capital) : y == 1 ? this.foot.at(x, y, z) : this.wall.at(x, y, z));
                if (!pier && !gate && !stair) for (int y : new int[]{7, 8, 12, 13}) b.set(x, y, z, y > 10 ? Kit.of(k.window) : this.wall.at(x, y, z));
                if (pier) {
                    b.set(x, 15, z, k.capital);
                    b.set(x, 16, z, slice % 2 == 0 ? this.s.lamp : this.s.rail);
                }
            } else if (r >= 10.5) {
                for (int y = 1; y <= Math.min(top, 14); y++) b.set(x, y, z, r < 11.5 ? y == 4 ? Kit.of(this.s.rail) : Kit.of(k.marble) : seat.at(x, y, z));
                if (r >= 13 && r < 20.3 && Math.floorMod(tier, 2) == 0) {
                    Direction in = Math.abs(x - c) > Math.abs(z - c) ? x > c ? Kit.W : Kit.E : z > c ? Kit.N : Kit.S;
                    b.stairs(x, top, z, this.s.dark + "_planks", in.getOpposite(), false);
                }
                if (r >= 20.3) for (int y = 1; y <= 10; y++) b.set(x, y, z, y == 10 ? Kit.of(k.marble) : seat.at(x, y, z));
                if (r >= 20.3) for (int y = 11; y <= 14; y++) b.air(x, y, z);
            }
            if (gate) for (int y = 1; y <= 4 - (axis == 1 ? 1 : 0); y++) b.air(x, y, z);
            if (stair) {
                // from the street up to the first row
                int up = r > 18.4 ? 0 : r > 15.4 ? (int) Math.floor(18.4 - r) + 1 : 3;
                for (int y = up + 1; y <= up + 3 + (off < 0.8 ? 1 : 0); y++) b.air(x, y, z);
                b.set(x, up, z, k.marble);
                if (r <= 18.4 && r > 15.4) {
                    Direction in = Math.abs(x - c) > Math.abs(z - c) ? x > c ? Kit.W : Kit.E : z > c ? Kit.N : Kit.S;
                    b.stairs(x, up, z, k.marble, in, false);
                }
            }
        }
        // iron before two of the ways to the sand, and lamps in all of them
        for (int i = 0; i < 4; i++) {
            Brush q = b.at(c, 0, c).turned(Rotation.values()[i]);
            for (int z = 13; z <= 19; z += 6) q.set(0, 5, z, k.light);
            for (int side = -1; side <= 1; side += 2) q.set(side * 3, 7, 23, Kit.facing(Kit.of(this.s.banner + "_wall_banner"), Kit.S));
        }
        // the box of the court, over the way in from the back
        Brush q = b.at(c, 0, c).turned(Rotation.CLOCKWISE_180);
        for (int x = -4; x <= 4; x++) for (int z = 12; z <= 17; z++) {
            for (int y = 5; y <= 9; y++) q.set(x, y, z, y == 5 ? Kit.of(k.marble) : Kit.AIR);
            if (z == 12) q.set(x, 6, z, this.s.rail);
            if (Math.abs(x) == 4 && (z == 12 || z == 17)) for (int y = 6; y <= 9; y++) q.set(x, y, z, k.pillar);
            q.slab(x, 10, z, k.roof, false);
        }
        for (int side = -1; side <= 1; side += 2) {
            q.set(side, 6, 15, Kit.facing(Kit.of(this.s.dark + "_stairs"), Kit.S));
            // a step from the seats to the box
            for (int z = 15; z <= 16; z++) for (int y = 6; y <= 9; y++) q.air(side * 5, y, z);
            q.set(side * 5, 5, 15, k.marble);
            q.set(side * 5, 5, 16, k.marble);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.5;
            int x = c + (int) Math.round(Math.cos(a) * 7), z = c + (int) Math.round(Math.sin(a) * 7);
            b.set(x, 1, z, i % 2 == 0 ? this.s.fence : "hay_block");
            b.set(x, 2, z, i % 2 == 0 ? "target" : "air");
        }
        this.site.arena = b.pos(c, 1, c);
        this.site.post(b.pos(c + 2, 1, c), Job.KNIGHT, 7, -1);
        this.site.post(b.pos(c - 2, 1, c), Job.GUARD, 7, -1);
        this.site.post(b.pos(c, 1, c + 4), Job.HUNTER, 8, -1);
        this.site.building(lot).is("arena").whole().high(17);
        for (int[] d : new int[][]{{c, -1}, {-1, c}, {45, c}}) this.site.doors.add(b.pos(d[0], 1, d[1]));
    }

    /** seats in half a ring before a stage with a roof on pillars */
    void theatre(Lot lot) {
        Look k = this.k;
        Brush b = lot.brush();
        int c = 15, cz = 11;
        Paint seat = this.site.mix(k.foot);
        for (int x = 0; x <= 30; x++) for (int z = 0; z <= 27; z++) {
            double r = Math.hypot(x - c, z - cz);
            for (int y = 1; y <= 12; y++) b.air(x, y, z);
            if (z < 9) {
                if (x < 3 || x > 27) {
                    b.set(x, 0, z, this.s.turf);
                    continue;
                }
                boolean rim = z == 0 || (x == 3 || x == 27) && z < 8;
                b.set(x, 0, z, this.foot.at(x, 0, z));
                if (z >= 1 && z <= 8 && !rim) b.set(x, 1, z, z >= 4 ? this.s.wood + "_planks" : this.s.dark + "_planks");
                if (rim) for (int y = 1; y <= 9; y++) b.set(x, y, z, y == 9 ? Kit.of(k.capital) : this.wall.at(x, y, z));
                // the scene: a wall with a door and cloth at both sides
                if (z == 3 && !rim) for (int y = 2; y <= 9; y++) b.set(x, y, z, x == c && y < 4 ? Kit.AIR : Math.abs(x - c) > 7 ? Kit.of(k.carpet + "_wool") : y >= 8 || Math.abs(x - c) % 4 == 2 ? Kit.of(k.pillar) : this.wall.at(x, y, z));
                if (z == 8 && Math.abs(x - c) % 6 == 0 && x != c) for (int y = 2; y <= 8; y++) b.set(x, y, z, y == 2 || y == 8 ? k.capital : k.pillar);
                if (z <= 8) b.slab(x, 9 + (z < 5 ? 1 : 0), z, k.roof, z >= 3 && z < 5);
                continue;
            }
            if (r > 15.4) {
                b.set(x, 0, z, this.s.turf);
                continue;
            }
            boolean aisle = Math.abs(x - c) <= 1;
            int row = r < 5.5 ? 0 : r > 14.4 ? 6 : (int) Math.floor((r - 5.5) / 2) + 1;
            for (int y = 0; y <= row; y++) b.set(x, y, z, y == 0 && r < 5.5 ? Kit.of((x + z & 1) == 0 ? k.marble : k.checker) : seat.at(x, y, z));
            if (r > 14.4) for (int y = 1; y <= 7; y++) b.set(x, y, z, y == 7 ? Kit.of(k.capital) : y == 5 && (x + z) % 3 == 0 ? Kit.of(k.window) : this.wall.at(x, y, z));
            else if (row > 0 && (r - 5.5) % 2 >= 1) {
                Direction in = Math.abs(x - c) > z - cz ? x > c ? Kit.W : Kit.E : Kit.N;
                b.stairs(x, row + 1, z, this.s.dark + "_planks", in.getOpposite(), false);
            }
            if (aisle && z > cz) {
                // one comes in through the middle, and can go up to the rows from here
                for (int y = 1; y <= 9; y++) if (r <= 14.4 || y < 4) b.air(x, y, z);
                b.set(x, 0, z, k.marble);
                if (r <= 14.4) for (int y = 0; y < 1; y++) b.set(x, y, z, k.marble);
            }
        }
        // small steps beside the aisle to every row
        for (int side = -1; side <= 1; side += 2) for (int z = cz + 6; z <= cz + 14; z++) {
            int row = (int) Math.floor((z - cz - 5.5) / 2) + 1;
            for (int y = 1; y <= row + 3; y++) if (y <= Math.max(0, z - cz - 6 > 3 ? 3 : z - cz - 6)) b.set(c + side * 2, y, z, seat.at(c, y, z));
            else b.air(c + side * 2, y, z);
        }
        for (int side = -1; side <= 1; side += 2) {
            b.lamp(c + side * 5, 8, 6, this.s.lamp, 1);
            // up to the stage
            b.stairs(c + side * 9, 1, 9, k.marble, Kit.N, false);
            b.set(c + side * 6, 2, 1, "barrel[facing=up]");
            b.set(c + side * 7, 2, 1, "loom[facing=south]");
            b.set(c + side * 4, 0, 9, k.light);
        }
        b.store(c + 2, 2, 1, "chest", Kit.S, "house");
        this.site.post(b.pos(c - 2, 2, 6), Job.MERCHANT, 7, lot.house());
        this.site.post(b.pos(c + 3, 2, 5), Job.MERCHANT, 8, lot.house());
        this.site.building(lot).is("theatre").whole().high(12);
    }

    // ---- baths

    /** a dome over warm water, and rooms to change */
    boolean baths(Taste taste) {
        Lot lot = this.site.lot(25, 25, 12, 1, 4, taste);
        if (lot == null) return false;
        Look k = this.k;
        Brush b = lot.brush();
        House h = new House(this.site, this.s, lot, 12);
        h.high = 6;
        h.shutters = false;
        h.wall = k.wall;
        h.upper = k.wall;
        h.roof = k.roof;
        h.rake = k.rake;
        h.round(12, 12, House.Cover.DOME, 10.6).shell();
        Room r = h.rooms[0];
        for (int x = 0; x < 25; x++) for (int z = 0; z < 25; z++) {
            double far = Math.hypot(x - 12, z - 12);
            if (r.has(x, z)) b.set(x, 0, z, (x + z & 1) == 0 ? k.marble : k.checker);
            if (far > 5.6) continue;
            r.take(x, z);
            boolean rim = far > 4.6;
            b.set(x, -2, z, k.marble);
            b.set(x, -1, z, rim ? Kit.of(k.marble) : (x * 3 + z) % 7 == 0 ? Kit.of("sea_lantern") : Kit.of(k.checker));
            b.set(x, 0, z, rim ? Kit.with(Kit.of(Kit.kin(k.marble, "slab")), "type", "top") : Kit.of("water"));
        }
        // pillars around the water, with fire on two of them
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) * Math.PI / 4;
            int x = 12 + (int) Math.round(Math.cos(a) * 6.8), z = 12 + (int) Math.round(Math.sin(a) * 6.8);
            if (!r.free(x, z)) continue;
            r.take(x, z);
            for (int y = 1; y <= 5; y++) b.set(x, y, z, y == 1 || y == 5 ? k.capital : k.pillar);
        }
        for (int i = 0; i < 4; i++) r.thing(this.s.dark + "_stairs", false);
        for (int i = 0; i < 3; i++) r.plant();
        r.wardrobe();
        r.wardrobe();
        r.barrels("shop_cloth");
        r.thing("water_cauldron[level=3]", false);
        r.work(Job.MERCHANT, 5, 12, 20);
        r.torches(6);
        for (int i = 0; i < 4; i++) b.lamp(12 + (i % 2 == 0 ? 0 : i == 1 ? 3 : -3), 11, 12 + (i % 2 == 1 ? 0 : i == 0 ? 3 : -3), this.s.lamp, 5);
        this.site.building(lot).is("baths");
        return true;
    }

    // ---- the great shrine of the old gods

    static final int ROUND = 33;

    /** a ring of pillars under the sky around a hall with a dome */
    void shrine(Lot lot) {
        Look k = this.k;
        Brush b = lot.brush();
        int c = 16;
        for (int x = 0; x < ROUND; x++) for (int z = 0; z < ROUND; z++) {
            double r = Math.hypot(x - c, z - c);
            if (r > 16.4) continue;
            b.set(x, 0, z, r > 15.4 ? Kit.of(k.capital) : r > 11.4 ? this.foot.at(x, 0, z) : Math.floorMod((int) (r * 1.01), 3) == 0 ? Kit.of(k.checker) : Kit.of(k.marble));
            for (int y = 1; y <= 22; y++) b.air(x, y, z);
        }
        b.drum(c, c, 9.4, 10.4, 1, 11, this.wall);
        b.drum(c, c, 9.4, 10.4, 1, 1, this.foot);
        b.drum(c, c, 9.4, 10.9, 12, 12, k.capital);
        b.ball(c, 12, c, 10.4, 9.4, 10.4, 1, 13, this.site.mix(k.roof));
        b.drum(c, c, -1, 2.3, 20, 22, (_, _, _) -> Kit.AIR);
        b.drum(c, c, 2.3, 3.2, 21, 21, "gold_block");
        for (int i = 0; i < 16; i++) {
            double a = (i + 0.5) * Math.PI / 8;
            int x = c + (int) Math.round(Math.cos(a) * 14.4), z = c + (int) Math.round(Math.sin(a) * 14.4);
            for (int y = 1; y <= 9; y++) b.set(x, y, z, y == 1 || y == 9 ? k.capital : k.pillar);
            if (i % 2 == 0) b.lamp(c + (int) Math.round(Math.cos(a) * 12.4), 9, c + (int) Math.round(Math.sin(a) * 12.4), this.s.lamp, 1);
        }
        b.drum(c, c, 10.4, 15.4, 10, 10, (_, _, _) -> Kit.with(Kit.of(Kit.kin(k.roof, "slab")), "type", "bottom"));
        b.drum(c, c, 13.6, 15.4, 10, 10, k.capital);
        // four ways in, and high windows between them
        for (int i = 0; i < 4; i++) {
            Brush q = b.at(c, 0, c).turned(Rotation.values()[i]);
            for (int x = -1; x <= 1; x++) for (int y = 1; y <= (x == 0 ? 6 : 5); y++) for (int z = 9; z <= 11; z++) q.air(x, y, z);
            for (int side = -1; side <= 1; side += 2) for (int y = 1; y <= 6; y++) q.set(side * 2, y, 10, y == 6 ? k.capital : k.pillar);
            q.set(0, 8, 11, Kit.facing(Kit.of(this.s.banner + "_wall_banner"), Kit.S));
        }
        for (int i = 0; i < 12; i++) {
            double a = (i + 0.5) * Math.PI / 6;
            if (i % 3 == 1) continue;
            for (double t = 9.4; t <= 10.8; t += 0.3) for (int y = 5; y <= 9; y++) {
                int x = c + (int) Math.round(Math.cos(a) * t), z = c + (int) Math.round(Math.sin(a) * t);
                if (b.solid(x, y, z)) b.set(x, y, z, k.window);
            }
        }
        // the one who is honoured here, in the light of the open dome
        b.drum(c, c, -1, 3.4, 1, 1, k.marble);
        b.drum(c, c, -1, 2.2, 1, 1, k.capital);
        b.set(c, 2, c, Holy.block(this.site.faith, "statue", Kit.S, this.site.race));
        for (int i = 0; i < 4; i++) {
            Direction f = Kit.SIDES[i];
            b.set(c + f.getStepX() * 5, 1, c + f.getStepZ() * 5, Holy.block(this.site.faith, i % 2 == 0 ? "brazier" : "candelabra", Kit.S, this.site.race));
        }
        b.set(c, 1, c + 5, Holy.block(this.site.faith, "altar", Kit.S, this.site.race));
        b.set(c - 6, 1, c - 5, Holy.block(this.site.faith, "font", Kit.S, this.site.race));
        for (int side = -1; side <= 1; side += 2) for (int n = 0; n < 3; n++) b.set(c + side * (3 + n), 1, c + 7, Kit.facing(Kit.of(this.s.wood + "_stairs"), Kit.S));
        b.store(c + 6, 1, c - 5, "chest", Kit.S, "temple_old");
        b.store(c - 5, 1, c - 6, "chest", Kit.S, "temple_old");
        this.site.post(b.pos(c + 1, 1, c + 6), Job.PRIEST, 0, lot.house());
        this.site.post(b.pos(c - 3, 1, c - 5), Job.PRIEST, 5, lot.house());
        this.site.post(b.pos(c + 6, 1, c + 2), Job.PRIEST, 8, lot.house());
        this.site.building(lot).is("temple").whole().high(20);
    }
}
