package dragondungeons.world;

import dragondungeons.Content;
import dragondungeons.block.TrapBlock;
import dragondungeons.world.Dungeon.Task;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws a dungeon: a round, square or eight-sided room on every floor, and around them a passage with the ramp to the next one.
 * The way in is in the south and the way out in the north, a little to one side; that side changes with every floor.
 */
final class Architect {
    private final Dungeon dungeon;
    private final Plan p;
    private final int room, outer, top, bottom;

    private Architect(Dungeon dungeon, Plan plan) {
        this.dungeon = dungeon;
        this.p = plan;
        this.room = dungeon.room;
        this.outer = dungeon.outer();
        this.top = (dungeon.climbs ? dungeon.floors : 1) * Dungeon.STEP;
        this.bottom = dungeon.climbs ? 0 : -(dungeon.floors - 1) * Dungeon.STEP;
    }

    static Plan draw(Dungeon dungeon, long seed) {
        int radius = reach(dungeon), up = above(dungeon), down = below(dungeon);
        Architect a = new Architect(dungeon, new Plan(radius, down, up, seed));
        a.shell();
        for (int i = 0; i < dungeon.floors; i++) a.floor(i);
        for (int i = 0; i < dungeon.floors - 1; i++) a.ramp(i);
        if (!dungeon.climbs) a.hall();
        a.outside();
        for (int i = -1; i < dungeon.floors - 1; i++) a.lights(i);
        for (int i = 0; i < dungeon.floors; i++) a.doors(i);
        a.lobby();
        return a.p;
    }

    static int reach(Dungeon d) {
        return d.outer() + switch (d) {
            case BURIED_PYRAMID -> 12;
            case CINDER_FORGE -> 11;
            default -> 7;
        };
    }

    static int above(Dungeon d) {
        return d.climbs ? d.floors * Dungeon.STEP + 24 : 38;
    }

    static int below(Dungeon d) {
        return d.climbs ? d.place == Dungeon.Place.END ? 14 : 4 : (d.floors - 1) * Dungeon.STEP + 2;
    }

    private int far(int x, int z) {
        return (int) Math.round(this.dungeon.shape.far(x, z));
    }

    // ---- the building

    private void shell() {
        for (int x = -this.outer; x <= this.outer; x++) for (int z = -this.outer; z <= this.outer; z++) {
            int f = this.far(x, z);
            if (f > this.outer) continue;
            for (int y = this.bottom - 1; y <= this.top; y++) {
                Style.Blocks3 b = this.dungeon.style(this.dungeon.at(y)).blocks();
                int level = Math.floorMod(y, Dungeon.STEP);
                boolean ring = f > this.room + 1 && f < this.outer, wall = f == this.room + 1 || f == this.outer || ring && x == 0;
                BlockState state;
                if (f == this.outer && level != 0) state = this.face(x, y, z);
                else if (y == this.bottom - 1 || y == this.top) state = this.p.mix(b.walls()).at(x, y, z);
                else if (wall) state = (level == 0 || level == 8) && !ring ? b.trim().defaultBlockState() : this.p.mix(b.walls()).at(x, y, z);
                else if (ring) state = y == this.bottom ? this.p.mix(b.floors()).at(x, y, z) : Plan.AIR;
                else state = level == 0 ? this.p.mix(b.floors()).at(x, y, z) : Plan.AIR;
                this.p.set(x, y, z, state);
            }
        }
    }

    /** the wall outside; the tower is of one stone that gets darker towards the clouds */
    private BlockState face(int x, int y, int z) {
        if (this.dungeon != Dungeon.COLOSSUS_TOWER) return this.p.mix(this.dungeon.style(this.dungeon.at(y)).blocks().walls()).at(x, y, z);
        double high = y / (double) this.top + (this.p.noise(x * 0.23, y * 0.11, z * 0.23) - 0.5) * 0.5;
        return high > 0.62 ? this.p.mix(Style.CRYPT.blocks().walls()).at(x, y, z) : high > 0.4 ? this.p.mix(TUFF).at(x, y, z) : this.p.mix(Style.TOWER.blocks().walls()).at(x, y, z);
    }

    private static final java.util.List<BlockState> TUFF = java.util.List.of(Blocks.TUFF_BRICKS.defaultBlockState(), Blocks.TUFF_BRICKS.defaultBlockState(), Blocks.CHISELED_TUFF_BRICKS.defaultBlockState());

    /** @return from 0 in the north to 1 in the south */
    private static double turn(int x, int z) {
        return Math.atan2(Math.abs(x), -z) / Math.PI;
    }

    private void ramp(int floor) {
        int side = Dungeon.side(floor), from = this.dungeon.height(floor), way = this.dungeon.climbs ? 1 : -1;
        Style style = this.dungeon.style(floor);
        Style.Blocks3 b = style.blocks();
        Plan.Paint walls = this.p.mix(b.walls()), floors = this.p.mix(b.floors());
        boolean lowest = this.dungeon.climbs ? floor == 0 : floor >= this.dungeon.floors - 3;
        for (int x = -this.outer; x <= this.outer; x++) for (int z = -this.outer; z <= this.outer; z++) {
            int f = this.far(x, z);
            if (x * side <= 0 || f <= this.room + 1 || f >= this.outer) continue;
            double t = Math.clamp(turn(x, z) * 1.24 - 0.12, 0, 1), high = from + way * Dungeon.STEP * t;
            int halves = (int) Math.round(high * 2), y = Math.floorDiv(halves, 2);
            this.p.set(x, y, z, floors.at(x, y, z));
            if ((halves & 1) != 0) this.p.set(x, y + 1, z, Plan.slab(b.slab(), false));
            this.p.set(x, y - 1, z, walls.at(x, y - 1, z));
            if (lowest) for (int q = y - 2; q > this.bottom - 1 && (this.dungeon.climbs || !(this.p.get(x, q, z) != null && !this.p.get(x, q, z).isAir())); q--) this.p.set(x, q, z, walls.at(x, q, z));
        }
    }

    /** The passage behind the front door needs a floor of its own: below it another ramp goes down. */
    private void hall() {
        Style.Blocks3 b = this.dungeon.style(0).blocks();
        Plan.Paint walls = this.p.mix(b.walls()), floors = this.p.mix(b.floors());
        for (int x = -this.outer; x <= this.outer; x++) for (int z = -this.outer; z <= this.outer; z++) {
            int f = this.far(x, z);
            if (x * Dungeon.side(0) >= 0 || f <= this.room + 1 || f >= this.outer) continue;
            this.p.set(x, 0, z, floors.at(x, 0, z));
            this.p.set(x, -1, z, walls.at(x, -1, z));
        }
    }

    /** Lights set in both walls of the passage, over the steps. @param floor its ramp, or -1 for the hall behind the front door */
    private void lights(int floor) {
        int side = floor < 0 ? -Dungeon.side(0) : Dungeon.side(floor);
        Block lamp = this.dungeon.style(Math.max(0, floor)).souls ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT;
        for (int i = 0; i <= 9; i++) {
            double a = Math.PI * (0.06 + i * 0.098), t = Math.clamp(a / Math.PI * 1.24 - 0.12, 0, 1);
            int y = floor < 0 ? 0 : (int) Math.round(this.dungeon.height(floor) + (this.dungeon.climbs ? 1 : -1) * Dungeon.STEP * t);
            for (int wall : new int[]{this.room + 1, this.outer}) for (double r = this.room - 1; r < this.outer * 1.5; r += 0.3) {
                int x = (int) Math.round(Math.sin(a) * r) * side, z = (int) Math.round(-Math.cos(a) * r);
                if (this.far(x, z) != wall || x == 0) continue;
                if ((i & 1) == (wall == this.outer ? 0 : 1)) this.p.set(x, y + 3, z, lamp);
                break;
            }
        }
    }

    private void doors(int floor) {
        int y = this.dungeon.height(floor), out = Dungeon.side(floor) * 3, in = -out;
        Style.Blocks3 b = this.dungeon.style(floor).blocks();
        for (int end = -1; end <= 1; end += 2) {
            if (end < 0 && floor == this.dungeon.floors - 1) continue;
            int middle = end < 0 ? out : in;
            for (int x = middle - 2; x <= middle + 2; x++) for (int z = 1; z <= this.outer; z++) {
                if (this.far(x, z) != this.room + 1) continue;
                boolean open = Math.abs(x - middle) <= 1;
                for (int q = 1; q <= 5; q++) this.p.set(x, y + q, z * end, open && q < 5 ? end < 0 ? Content.BARRIER.get().defaultBlockState() : Plan.AIR : b.trim().defaultBlockState());
                if (open) this.p.set(x, y, z * end, b.trim());
            }
        }
    }

    /** the front door, and a stone that takes who has been further there again */
    private void lobby() {
        int door = -Dungeon.side(0) * 3, reach = this.p.radius;
        Style.Blocks3 b = this.dungeon.style(0).blocks();
        for (int z = this.room + 2; z <= reach; z++) for (int x = door - 2; x <= door + 2; x++) {
            boolean inside = this.far(x, z) < this.outer, open = Math.abs(x - door) <= 1;
            if (inside) continue;
            if (open) {
                this.p.set(x, 0, z, b.trim());
                for (int y = 1; y <= 4; y++) this.p.set(x, y, z, Plan.AIR);
            } else if (this.far(x, z) <= this.outer + 1 || this.p.solid(x, 2, z)) for (int y = 0; y <= 5; y++) this.p.set(x, y, z, b.trim());
            if ((this.far(x, z) <= this.outer + 1 || this.p.solid(x, 6, z)) && open) this.p.set(x, 5, z, b.trim());
        }
        int side = -Dungeon.side(0), away = this.room + 4;
        for (int i = 0; i < 40; i++) {   // some steps inside, against the wall
            double a = Math.PI * (0.62 - i * 0.004);
            int x = (int) Math.round(Math.sin(a) * away) * side, z = (int) Math.round(-Math.cos(a) * away);
            if (this.far(x, z) != this.outer - 1) continue;
            this.p.set(x, 0, z, b.jewel());
            this.p.set(x, 1, z, Content.WAYSTONE.get());
            this.p.set(x, 2, z, Plan.AIR);
            break;
        }
    }

    // ---- the rooms

    private void floor(int floor) {
        int y = this.dungeon.height(floor);
        Style style = this.dungeon.style(floor);
        Style.Blocks3 b = style.blocks();
        Task task = this.dungeon.task(floor);
        boolean rest = task == Task.REST;
        // a drawing on the floor
        int pattern = this.p.dice.nextInt(4);
        for (int x = -this.room; x <= this.room; x++) for (int z = -this.room; z <= this.room; z++) {
            int f = this.far(x, z);
            if (f > this.room) continue;
            boolean line = switch (pattern) {
                case 0 -> f == 10 || f == 5;
                case 1 -> f == 10 || (x == 0 || z == 0) && f > 3;
                case 2 -> f == 10 || Math.abs(x) == Math.abs(z) && f > 3;
                default -> f == 10 || Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 0 || f == 4;
            };
            if (line) this.p.set(x, y, z, b.trim());
            // the vault: a step under the ceiling along the wall
            if (f == this.room) this.p.set(x, y + 8, z, b.trim());
            if (f == this.room - 1) this.p.set(x, y + 8, z, Plan.slab(b.slab(), true));
        }
        this.dais(y, b, rest);
        int pillars = this.pillars(y, style, task);
        this.lamps(y, style, rest);
        if (rest) this.garden(y, style);
        else {
            if (task == Task.CRYSTALS) for (int i = 0; i < 4; i++) {
                int x = i < 2 ? 6 : -6, z = (i & 1) == 0 ? 6 : -6;
                this.p.set(x, y + 1, z, b.trim());
                for (Direction d : Direction.Plane.HORIZONTAL) this.p.set(x + d.getStepX(), y + 1, z + d.getStepZ(), Plan.stairs(b.stairs(), d.getOpposite(), false));
            }
            if (style == Style.FORGE || style == Style.ABYSS) this.pools(y, style);
            this.furnish(y, style, pillars);
            this.traps(y, style, floor);
        }
    }

    /** the seal stands on a step in the middle */
    private void dais(int y, Style.Blocks3 b, boolean rest) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            int m = Math.max(Math.abs(x), Math.abs(z));
            if (m == 2 && Math.abs(x) + Math.abs(z) == 4) continue;
            if (rest && m == 2) this.p.set(x, y, z, b.jewel());
            else if (m == 2) this.p.set(x, y + 1, z, Plan.slab(b.slab(), false));
            else this.p.set(x, y + 1, z, x == 0 && z == 0 ? b.jewel().defaultBlockState() : b.trim().defaultBlockState());
        }
        this.p.set(0, y + 2, 0, Content.SEAL.get());
    }

    private int pillars(int y, Style style, Task task) {
        // never in front of the doors, nor where the crystals stand
        int n = task == Task.CRYSTALS ? 4 : new int[]{4, 6, 8, 0}[this.p.dice.nextInt(4)];
        double turn = n == 4 && task != Task.CRYSTALS ? Math.PI / 4 : 0, away = turn > 0 ? 7.5 : 9;
        Style.Blocks3 b = style.blocks();
        for (int i = 0; i < n; i++) {
            double a = turn + i * Math.PI * 2 / n;
            int x = (int) Math.round(Math.cos(a) * away), z = (int) Math.round(Math.sin(a) * away);
            if (Math.abs(x) <= 5 && Math.abs(z) >= 8 && n == 6) continue;
            for (int q = 1; q <= 8; q++) this.p.set(x, y + q, z, style.pillar(Direction.Axis.Y));
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int px = x + d.getStepX(), pz = z + d.getStepZ();
                if (n == 4 || n == 6) this.p.set(px, y + 1, pz, Plan.stairs(b.stairs(), d.getOpposite(), false));
                this.p.set(px, y + 8, pz, Plan.stairs(b.stairs(), d.getOpposite(), true));
            }
            if (this.p.dice.nextInt(3) == 0) this.p.set(x, y + 5, z, b.jewel());
        }
        return n;
    }

    private void lamps(int y, Style style, boolean rest) {
        int[][] spots = this.p.dice.nextBoolean() ? new int[][]{{4, 4}, {-4, 4}, {4, -4}, {-4, -4}} : new int[][]{{6, 0}, {-6, 0}, {0, 6}, {0, -6}};
        for (int[] s : spots) {
            int length = 1 + this.p.dice.nextInt(2);
            for (int i = 0; i < length; i++) this.p.set(s[0], y + 8 - i, s[1], Blocks.IRON_CHAIN);
            this.p.set(s[0], y + 8 - length, s[1], style.hanging());
        }
        // and eight set in the wall, away from the doors
        Block lamp = style.souls ? Blocks.SEA_LANTERN : Blocks.SHROOMLIGHT;
        for (int i = 0; i < 8; i++) {
            double t = Math.PI * (0.2 + (i % 4) * 0.2) + (i < 4 ? 0 : Math.PI);
            for (double r = this.room - 1; r < this.room * 1.6; r += 0.3) {
                int x = (int) Math.round(Math.sin(t) * r), z = (int) Math.round(-Math.cos(t) * r);
                if (this.far(x, z) != this.room + 1) continue;
                this.p.set(x, y + 5, z, lamp);
                break;
            }
        }
        for (int i = 0; i < 4; i++) {
            Direction d = Direction.from2DDataValue(i);
            int f = this.room - 2, x = d.getStepX() * f, z = d.getStepZ() * f;
            if (rest || d.getAxis() == Direction.Axis.X) this.p.set(x, y + 1, z, style.blocks().lantern());
        }
    }

    private boolean free(int x, int y, int z) {
        return !this.p.solid(x, y, z) && this.p.solid(x, y - 1, z) && this.far(x, z) <= this.room && !(Math.abs(x) <= 5 && Math.abs(z) >= this.room - 5) && !(Math.abs(x) <= 1 && z >= -7 && z <= 0);
    }

    /** things along the wall, each style its own */
    private void furnish(int y, Style style, int pillars) {
        for (int i = 0; i < 46; i++) {
            var at = this.p.any(this.room * 0.62, this.room + 0.4);
            int x = at.getX(), z = at.getZ();
            if (this.dungeon.shape == Dungeon.Shape.SQUARE && this.p.dice.nextBoolean()) x = Math.clamp((int) (x * 1.4), -this.room, this.room);
            if (!this.free(x, y + 1, z)) continue;
            int luck = this.p.dice.nextInt(10);
            Direction face = Math.abs(x) > Math.abs(z) ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH;
            switch (style) {
                case CRYPT -> {
                    if (luck < 2) this.tomb(x, y + 1, z);
                    else if (luck < 5) this.p.set(x, y + 1, z, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 1 + this.p.dice.nextInt(4)).setValue(CandleBlock.LIT, true));
                    else if (luck < 7) this.p.set(x, y + 1, z, Blocks.SKELETON_SKULL.defaultBlockState());
                    else if (luck < 8) this.p.set(x, y + 1, z, Blocks.COBWEB);
                    else this.p.set(x, y + 1, z, Blocks.DECORATED_POT);
                }
                case FROST -> {
                    if (luck < 2) for (int q = 0, h = 2 + this.p.dice.nextInt(4); q < h; q++) this.p.set(x, y + 1 + q, z, q > h - 2 ? Blocks.ICE : Blocks.PACKED_ICE);
                    else this.p.set(x, y + 1, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + this.p.dice.nextInt(5)));
                }
                case ROOTS -> {
                    if (luck < 2) this.bush(x, y + 1, z);
                    else this.p.set(x, y + 1, z, luck < 6 ? Blocks.MOSS_CARPET : luck < 8 ? Blocks.AZALEA : Blocks.BROWN_MUSHROOM);
                }
                case SAND -> {
                    if (luck < 4) this.p.set(x, y + 1, z, Blocks.DECORATED_POT);
                    else if (luck < 5) for (int q = 0; q < 3; q++) this.p.set(x, y + 1 + q, z, q == 2 ? Blocks.GOLD_BLOCK : Blocks.CHISELED_SANDSTONE);
                    else if (luck < 7) this.p.set(x, y + 1, z, Blocks.SANDSTONE_WALL);
                    else this.p.set(x, y + 1, z, Plan.slab(Blocks.SMOOTH_SANDSTONE_SLAB, false));
                }
                case FORGE -> {
                    if (luck < 2) this.p.set(x, y + 1, z, Blocks.LAVA_CAULDRON);
                    else if (luck < 4) this.p.set(x, y + 1, z, Blocks.ANVIL);
                    else if (luck < 6) this.p.set(x, y + 1, z, Blocks.BLAST_FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.BlastFurnaceBlock.FACING, face));
                    else if (luck < 8) for (int q = 0; q < 3; q++) this.p.set(x, y + 8 - q, z, Blocks.IRON_CHAIN);
                    else this.p.set(x, y, z, Blocks.MAGMA_BLOCK);
                }
                case VOID -> {
                    if (luck < 3) this.p.set(x, y + 1, z, Blocks.END_ROD);
                    else if (luck < 5) for (int q = 0, h = 1 + this.p.dice.nextInt(4); q < h; q++) this.p.set(x, y + 1 + q, z, Blocks.OBSIDIAN);
                    else if (luck < 7) this.p.set(x, y + 5 + this.p.dice.nextInt(3), z, Blocks.CRYING_OBSIDIAN);
                    else this.p.set(x, y, z, Blocks.CRYING_OBSIDIAN);
                }
                case ABYSS -> {
                    if (luck < 4) this.p.set(x, y, z, Blocks.SEA_LANTERN);
                    else if (luck < 6) this.p.set(x, y + 1, z, Blocks.WET_SPONGE);
                    else for (int q = 0, h = 1 + this.p.dice.nextInt(3); q < h; q++) this.p.set(x, y + 1 + q, z, this.coral());
                }
                case TOWER -> {
                    if (luck < 4) for (int q = 0, h = 2 + this.p.dice.nextInt(3); q < h; q++) this.p.set(x, y + 1 + q, z, Blocks.BOOKSHELF);
                    else if (luck < 6) this.p.set(x, y + 1, z, Blocks.BARREL);
                    else if (luck < 7) this.p.set(x, y + 1, z, Blocks.LECTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LecternBlock.FACING, face));
                    else if (luck < 8) this.p.set(x, y + 1, z, Blocks.BANNER.pick(DyeColor.RED).defaultBlockState().setValue(BannerBlock.ROTATION, face.get2DDataValue() * 4));
                    else this.p.set(x, y + 1, z, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
                }
                case ECHO -> {
                    if (luck < 3) this.p.set(x, y + 1, z, Blocks.SCULK);
                    else if (luck < 5) this.p.set(x, y + 1, z, Blocks.BELL);
                    else if (luck < 7) for (int q = 0, h = 1 + this.p.dice.nextInt(3); q < h; q++) this.p.set(x, y + 1 + q, z, q == h - 1 ? style.blocks().jewel() : style.blocks().pillar());
                    else if (luck < 9) this.p.set(x, y + 1, z, Blocks.DECORATED_POT);
                    else this.p.set(x, y + 1, z, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
                }
            }
        }
        for (int i = 0; i < 26; i++) {   // what hangs from the ceiling
            var at = this.p.any(3, this.room - 2);
            int x = at.getX(), z = at.getZ();
            if (this.p.solid(x, y + 8, z)) continue;
            switch (style) {
                case FROST -> {
                    for (int q = 0, h = 1 + this.p.dice.nextInt(2); q < h; q++) this.p.set(x, y + 8 - q, z, Blocks.PACKED_ICE);
                }
                case ROOTS -> this.p.set(x, y + 8, z, this.p.dice.nextInt(4) == 0 ? Blocks.SPORE_BLOSSOM : Blocks.HANGING_ROOTS);
                case CRYPT -> {
                    if (i % 3 == 0) this.p.set(x, y + 8, z, Blocks.COBWEB);
                }
                case FORGE -> {
                    if (i % 4 == 0) for (int q = 0; q < 2; q++) this.p.set(x, y + 8 - q, z, Blocks.IRON_CHAIN);
                }
                case ECHO -> {
                    if (i % 3 == 0) for (int q = 0, h = 1 + this.p.dice.nextInt(3); q < h; q++) this.p.set(x, y + 8 - q, z, q == h - 1 && i % 2 == 0 ? style.hanging() : Blocks.IRON_CHAIN.defaultBlockState());
                }
                default -> {
                }
            }
        }
    }

    /** lava or water sunk into the floor, with a stone rim; what is under it holds it */
    private void pools(int y, Style style) {
        for (int i = 0; i < 4; i++) {
            if (this.p.dice.nextInt(3) == 0) continue;
            int cx = i < 2 ? i == 0 ? 8 : -8 : 0, cz = i < 2 ? this.p.dice.nextInt(5) - 2 : i == 2 ? 9 : -9;
            if (i >= 2) cx = this.p.dice.nextInt(3) - 1;
            for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 2; z <= cz + 2; z++) {
                double r = Math.hypot(x - cx, z - cz);
                if (r > 2.3 || this.far(x, z) >= this.room || Math.abs(x) <= 5 && Math.abs(x) >= 2 && Math.abs(z) >= 6 || this.p.solid(x, y + 1, z)) continue;
                boolean deep = r < 1.6;
                this.p.set(x, y, z, deep ? style == Style.FORGE ? Blocks.LAVA : Blocks.WATER : style.blocks().trim());
                if (deep) {
                    this.p.set(x, y - 1, z, style.blocks().trim());
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        BlockState there = this.p.get(x + d.getStepX(), y, z + d.getStepZ());
                        if (there == null || there.isAir()) this.p.set(x + d.getStepX(), y, z + d.getStepZ(), style.blocks().trim());
                    }
                }
            }
        }
    }

    private Block coral() {
        return new Block[]{Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK}[this.p.dice.nextInt(5)];
    }

    private void tomb(int x, int y, int z) {
        boolean along = this.p.dice.nextBoolean();
        for (int i = 0; i < 2; i++) {
            int px = x + (along ? i : 0), pz = z + (along ? 0 : i);
            if (!this.free(px, y, pz)) return;
            this.p.set(px, y, pz, Blocks.POLISHED_DEEPSLATE);
            this.p.set(px, y + 1, pz, Plan.slab(Blocks.DEEPSLATE_TILE_SLAB, false));
        }
    }

    private void bush(int x, int y, int z) {
        BlockState leaves = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) if ((a == 0 || c == 0) && this.free(x + a, y, z + c)) this.p.set(x + a, y, z + c, leaves);
        this.p.set(x, y + 1, z, leaves);
    }

    private void traps(int y, Style style, int floor) {
        int n = Math.min(26, 5 + floor * 2);
        TrapBlock trap = style == Style.FORGE || style == Style.VOID ? Content.VENT.get() : Content.SPIKES.get();
        for (int i = 0; i < n; i++) {
            var at = this.p.any(3.6, this.room - 1);
            if (this.free(at.getX(), y + 1, at.getZ()) && this.p.get(at.getX(), y + 1, at.getZ()).isAir()) this.p.set(at.getX(), y, at.getZ(), trap);
        }
    }

    /** nobody fights here: water around the seal, fire, grass, and a stone to go down */
    private void garden(int y, Style style) {
        for (int x = -this.room; x <= this.room; x++) for (int z = -this.room; z <= this.room; z++) {
            int f = this.far(x, z);
            if (f >= 7 && f <= this.room && Math.abs(x) > 4 && this.p.get(x, y, z) != null && !this.p.solid(x, y + 1, z)) {
                this.p.set(x, y, z, style == Style.FROST ? Blocks.SNOW_BLOCK : Blocks.GRASS_BLOCK);
                int luck = this.p.dice.nextInt(9);
                if (style != Style.FROST && luck < 4) this.p.set(x, y + 1, z, luck == 0 ? Blocks.POPPY : luck == 1 ? Blocks.AZURE_BLUET : luck == 2 ? Blocks.OXEYE_DAISY : Blocks.SHORT_GRASS);
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            this.p.set(s * 5, y + 1, 4, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
            this.p.set(s * 5, y + 1, 6, Plan.slab(Blocks.SPRUCE_SLAB, false));
            this.p.set(s * 7, y + 1, 4, Plan.slab(Blocks.SPRUCE_SLAB, false));
        }
        this.p.set(6, y + 1, 0, Content.WAYSTONE.get());
        this.p.set(-6, y + 1, 0, Blocks.ANVIL);
        this.p.set(-6, y + 1, -2, Blocks.CRAFTING_TABLE);
        this.p.set(-6, y + 1, 2, Blocks.SMOKER);
        this.p.set(6, y + 1, -3, Blocks.BREWING_STAND);
    }

    // ---- what is seen from far away

    private void outside() {
        Style.Blocks3 first = this.dungeon.style(0).blocks();
        for (int i = 0; i < 8; i++) this.buttress(i);
        this.windows();
        switch (this.dungeon) {
            case COLOSSUS_TOWER -> {
                this.crown(Blocks.DARK_OAK_PLANKS, Blocks.GOLD_BLOCK, 20);
                this.battlements(this.top, this.outer + 2, Style.CRYPT.blocks());
            }
            case FROZEN_KEEP -> {
                this.crown(Blocks.BLUE_ICE, Blocks.SEA_LANTERN, 22);
                this.battlements(this.top, this.outer + 2, first);
            }
            case VOID_SPIRE -> {
                this.crown(Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN, 23);
                this.rock();
            }
            case SUNKEN_BELFRY -> this.belfry(first);
            case CATACOMBS -> this.mausoleum(first);
            case ROOT_WARREN -> this.tree();
            case BURIED_PYRAMID -> this.pyramid();
            case CINDER_FORGE -> this.volcano();
            case ABYSSAL_SANCTUARY -> this.p.ball(0, this.top, 0, this.outer + 0.4, 14, 1.4, this.top, (x, y, z) -> Math.floorMod(x + z + y, 5) == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : Math.floorMod(x * 3 + y, 4) == 0 ? Blocks.DARK_PRISMARINE.defaultBlockState() : Blocks.STAINED_GLASS.pick(DyeColor.CYAN).defaultBlockState());
        }
    }

    /** a hall without walls for a bell that is as high as a house */
    private void belfry(Style.Blocks3 b) {
        this.battlements(this.top, this.outer + 2, b);
        int high = 15;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + Math.PI / 8;
            int x = (int) Math.round(Math.cos(a) * (this.outer - 2)), z = (int) Math.round(Math.sin(a) * (this.outer - 2));
            this.p.box(x - 1, this.top + 1, z - 1, x + 1, this.top + high, z + 1, (px, y, pz) -> px == x && pz == z || Math.floorMod(y, 5) == 0 ? b.trim().defaultBlockState() : b.pillar().defaultBlockState());
            this.p.set(x, this.top + 4, z, b.jewel());
        }
        for (int r = this.outer, y = this.top + high; r > 1; r -= 3, y += 2) {
            int ring = r;
            this.p.drum(0, 0, Math.max(0, r - 4), r, y, y + 1, (x, h, z) -> this.p.mix(b.walls()).at(x, h, z));
            if (ring == this.outer) this.p.drum(0, 0, r - 1, r + 1, y, y, Plan.plain(b.trim()));
        }
        // the bell: gold that has gone green in places, a rim, and what hangs in it
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState(), old = Blocks.CHISELED_TUFF_BRICKS.defaultBlockState();
        double[] wide = {6.4, 5.8, 5.2, 4.8, 4.5, 4.2, 3.6, 2.6};
        for (int i = 0; i < wide.length; i++) {
            double r = wide[i];
            this.p.drum(0, 0, i == wide.length - 1 ? 0 : r - 1.1, r, this.top + 3 + i, this.top + 3 + i, (x, y, z) -> this.p.noise(x * 0.4, y * 0.4, z * 0.4) > 0.68 ? old : gold);
        }
        for (int y = this.top + 3; y < this.top + 11; y++) this.p.set(0, y, 0, y < this.top + 5 ? b.jewel() : Blocks.IRON_CHAIN);
        for (int y = this.top + 11; y < this.top + high + 9; y++) this.p.set(0, y, 0, Blocks.IRON_CHAIN);
    }

    private void windows() {
        int from = this.dungeon.climbs ? 0 : 0, to = this.dungeon.climbs ? this.dungeon.floors : 1;
        for (int floor = from; floor < to; floor++) {
            int y = floor * Dungeon.STEP;
            Block glass = this.dungeon.style(floor).blocks().glass();
            for (int i = 0; i < 16; i++) {
                double a = (i + 0.5) * Math.PI / 8;
                for (double r = this.outer + 3; r > this.room; r -= 0.4) {
                    int x = (int) Math.round(Math.cos(a) * r * 1.3), z = (int) Math.round(Math.sin(a) * r * 1.3);
                    if (this.far(x, z) != this.outer) continue;
                    for (int q = 3; q <= 6; q++) this.p.set(x, y + q, z, glass);
                    break;
                }
            }
        }
    }

    private void buttress(int i) {
        if (!this.dungeon.climbs) return;
        double a = i * Math.PI / 4 + Math.PI / 8;
        for (int y = -2; y <= this.top + 2; y++) {
            Style style = this.dungeon.style(this.dungeon.at(y));
            double reach = 1.2 + (y < 12 ? (12 - y) * 0.22 : 0) + (y > this.top - 8 ? (y - this.top + 8) * 0.18 : 0);
            for (double r = this.outer - 1; r <= this.outer + 1 + reach; r += 0.5) for (int w = -1; w <= 1; w++) {
                double px = Math.cos(a) * r - Math.sin(a) * w, pz = Math.sin(a) * r + Math.cos(a) * w, s = this.outer / Math.max(1, this.dungeon.shape.far(Math.cos(a) * this.outer, Math.sin(a) * this.outer));
                int x = (int) Math.round(px * s), z = (int) Math.round(pz * s);
                if (this.far(x, z) > this.outer) this.p.set(x, y, z, Math.floorMod(y, Dungeon.STEP) == 0 ? style.blocks().trim().defaultBlockState() : this.face(x, y, z));
            }
        }
    }

    private void battlements(int y, int radius, Style.Blocks3 b) {
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            int f = this.far(x, z);
            if (f > radius) continue;
            this.p.set(x, y, z, this.p.mix(b.walls()).at(x, y, z));
            if (f == radius) {
                this.p.set(x, y - 1, z, b.trim());
                this.p.set(x, y + 1, z, this.p.mix(b.walls()).at(x, y + 1, z));
                if (Math.floorMod(x + z, 4) < 2) this.p.set(x, y + 2, z, b.trim());
            }
        }
    }

    /** a roof with a point */
    private void crown(Block roof, Block jewel, int h) {
        double wide = this.outer - 1;
        for (int y = 0; y < h; y++) {
            double r = wide * Math.pow(1 - y / (double) h, 1.15);
            for (int x = -this.outer; x <= this.outer; x++) for (int z = -this.outer; z <= this.outer; z++) {
                double f = this.dungeon.shape.far(x, z);
                if (f <= r + 0.4 && (f > r - 2 || y == 0)) this.p.set(x, this.top + 1 + y, z, Math.abs(x) == Math.abs(z) || x == 0 || z == 0 ? jewel : roof);
            }
        }
        for (int y = h; y < h + 2; y++) this.p.set(0, this.top + 1 + y, 0, jewel);
    }

    /** the island that a tower of the End stands on */
    private void rock() {
        for (int x = -this.outer - 4; x <= this.outer + 4; x++) for (int z = -this.outer - 4; z <= this.outer + 4; z++) {
            double f = Math.hypot(x, z), deep = (1 - f / (this.outer + 4.5)) * 15 * (0.7 + 0.6 * this.p.noise(x * 0.2, 0, z * 0.2));
            for (int y = 0; y < deep; y++) if (y > 0 || this.far(x, z) > this.outer) this.p.set(x, -y, z, Blocks.END_STONE);
        }
    }

    private void mausoleum(Style.Blocks3 b) {
        for (int i = 0; i <= this.outer; i++) {   // a roof of four slopes
            int r = this.outer + 1 - i, y = this.top + i / 2;
            if (r < 0) break;
            this.p.walls(-r, y, -r, r, y, r, Plan.plain(i % 2 == 0 ? Blocks.DEEPSLATE_TILES : Blocks.COBBLED_DEEPSLATE));
        }
        for (int i = 0; i < 34; i++) {            // the graves around it
            var at = this.p.any(this.outer + 3, this.p.radius);
            if (Math.abs(at.getX()) <= this.outer + 1 && Math.abs(at.getZ()) <= this.outer + 1) continue;
            this.p.set(at.getX(), 1, at.getZ(), i % 3 == 0 ? Blocks.MOSSY_COBBLESTONE_WALL : Blocks.COBBLED_DEEPSLATE_WALL);
        }
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) for (int y = 0; y < 12; y++) this.p.set(sx * (this.outer + 1), y, sz * (this.outer + 1), y == 11 ? Blocks.SOUL_LANTERN : b.trim());
    }

    /** the warren lies under a giant dead tree */
    private void tree() {
        Plan.Paint bark = (x, y, z) -> (this.p.noise(x * 0.3, y * 0.12, z * 0.3) < 0.36 ? Blocks.MOSS_BLOCK : Blocks.MANGROVE_WOOD).defaultBlockState();
        for (int x = -this.outer - 6; x <= this.outer + 6; x++) for (int z = -this.outer - 6; z <= this.outer + 6; z++) {
            double f = Math.hypot(x, z), a = Math.atan2(z, x), ridge = Math.pow(Math.abs(Math.cos(a * 3.5)), 6) * 6;
            for (int y = 0; y <= 30; y++) {
                double r = this.outer + 1 + ridge * Math.max(0, 1 - y / 9.0) - Math.max(0, y - 6) * 0.42;
                if (f <= r && (f > this.outer - 0.5 || y > this.top && f > r - 2.2)) this.p.set(x, y, z, bark.at(x, y, z));
            }
        }
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9 + 0.3, up = 24 + this.p.dice.nextInt(9);
            this.p.line(Math.cos(a) * 6, 20, Math.sin(a) * 6, Math.cos(a) * 19, up, Math.sin(a) * 19, 1.1, bark);
            BlockState leaves = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), dark = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            this.p.ball(Math.cos(a) * 17, up, Math.sin(a) * 17, 5.4, 3.6, 0, 14, (x, y, z) -> this.p.noise(x * 0.5, y * 0.5, z * 0.5) < 0.4 ? leaves : dark);
        }
    }

    private void pyramid() {
        int wide = this.p.radius;
        Plan.Paint stone = (x, y, z) -> Math.floorMod(y, 5) == 4 ? Blocks.CUT_SANDSTONE.defaultBlockState() : this.p.noise(x * 0.2, y * 0.3, z * 0.2) < 0.3 ? Blocks.SANDSTONE.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        for (int y = 0; y <= wide; y++) {
            int r = wide - y;
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                int f = Math.max(Math.abs(x), Math.abs(z));
                if (f > this.outer || y > this.top && f > r - 3) this.p.set(x, y, z, y >= wide - 3 ? Blocks.GOLD_BLOCK.defaultBlockState() : stone.at(x, y, z));
            }
        }
        int door = -Dungeon.side(0) * 3;
        for (int s = -1; s <= 1; s += 2) for (int y = 0; y < 11; y++) for (int w = 0; w < 2; w++) this.p.box(door + s * (3 + w), y, wide - 4, door + s * (3 + w), y, wide - 1, y == 10 ? Plan.plain(Blocks.GOLD_BLOCK) : Plan.plain(Blocks.CUT_RED_SANDSTONE));
    }

    private void volcano() {
        int wide = this.p.radius;
        Plan.Paint rock = (x, y, z) -> {
            double n = this.p.rough(x * 0.16, y * 0.16, z * 0.16);
            return (n < 0.3 ? Blocks.MAGMA_BLOCK : n < 0.5 ? Blocks.BASALT : n < 0.72 ? Blocks.BLACKSTONE : Blocks.SMOOTH_BASALT).defaultBlockState();
        };
        for (int x = -wide; x <= wide; x++) for (int z = -wide; z <= wide; z++) {
            double f = Math.hypot(x, z), h = Math.clamp((wide - f) * 1.25 + this.p.noise(x * 0.18, 0, z * 0.18) * 5 - 2, 0, 27);
            for (int y = 0; y <= h; y++) {
                if (this.far(x, z) <= this.outer && y <= this.top) continue;
                if (y > this.top + 1 && f < 8 && y > h - 3) continue;
                this.p.set(x, y, z, rock.at(x, y, z));
            }
            if (f < 7) this.p.set(x, 25, z, Blocks.LAVA);
        }
    }
}
