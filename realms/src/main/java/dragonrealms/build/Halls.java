package dragonrealms.build;

import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Lot;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;

/** The hall of the dwarves: a mountain with a gate, and behind it pillars, forges and fire. */
final class Halls {
    private static final int HALF = 21, BACK = 34;

    private Halls() {
    }

    /** the side of the square where the hills are highest */
    private static Direction side(Site site) {
        Direction best = Direction.NORTH;
        double most = -1e9;
        for (Direction f : Kit.SIDES) {
            double sum = 0;
            for (int i = -2; i <= 2; i++) for (int r = 24; r <= 48; r += 8) sum += site.land.raw(f.getStepX() * r + f.getStepZ() * i * 8, f.getStepZ() * r + f.getStepX() * i * 8);
            if (sum > most) {
                most = sum;
                best = f;
            }
        }
        return best;
    }

    /** Takes the ground of the mountain. @return where its road ends, before the gate */
    static BlockPos place(Site site) {
        Direction f = side(site);
        Brush b = brush(site, f);
        for (int x = -HALF; x <= HALF; x++) for (int z = -BACK; z <= 1; z++) if (height(site, b, x, z) > 0 || z > -4 && Math.abs(x) < 11) site.land.pad(b.px(x, z), b.pz(x, z), b.oy, Land.HOUSE);
        site.land.flatten(b.px(0, 5), b.pz(0, 5), 4, b.oy, 9);
        for (int x = -2; x <= 2; x++) for (int z = 2; z <= 5; z++) site.land.pad(b.px(x, z), b.pz(x, z), b.oy, Land.STREET);
        return b.pos(0, 0, 6);
    }

    /** its zero is the threshold of the gate, and the mountain lies behind it */
    private static Brush brush(Site site, Direction f) {
        Rotation turn = switch (f) {
            case NORTH -> Rotation.NONE;
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            default -> Rotation.COUNTERCLOCKWISE_90;
        };
        int r = 19, x = f.getStepX() * r, z = f.getStepZ() * r;
        return new Brush(site.plan, x, Math.clamp(Math.round(site.land.soft(x, z)), -4, 5), z, turn);
    }

    private static int height(Site site, Brush b, int x, int z) {
        double u = x / (double) HALF, v = (z + 15.0) / 18, d = 1 - u * u - v * v;
        double own = d <= 0 ? 0 : 23 * Math.pow(d, 0.6) + (site.plan.noise(b.px(x, z) * 0.13, 4, b.pz(x, z) * 0.13) - 0.45) * 9;
        double there = site.land.raw(b.px(x, z), b.pz(x, z)) - b.oy;
        return (int) Math.round(d <= -0.12 ? 0 : Math.max(own, d > 0 ? there : 0));
    }

    static void draw(Site site) {
        Brush b = brush(site, side(site));
        Paint rock = site.mix("stone*4,andesite,tuff,cobblestone"), wall = site.mix("deepslate_bricks*3,cracked_deepslate_bricks,deepslate_tiles"), floor = site.mix("polished_deepslate*2,deepslate_tiles");
        // the mountain
        for (int x = -HALF; x <= HALF; x++) for (int z = -BACK; z <= 0; z++) {
            int h = height(site, b, x, z);
            for (int y = 1; y <= h; y++) {
                boolean top = y == h, soft = top && site.plan.noise(b.px(x, z) * 0.2, 7, b.pz(x, z) * 0.2) > 0.42;
                b.set(x, y, z, soft ? Kit.of("grass_block") : top ? Kit.of("stone") : rock.at(x, y, z));
            }
            if (h > 0) b.set(x, 0, z, rock.at(x, 0, z));
        }
        // the face of the gate
        for (int x = -10; x <= 10; x++) for (int z = -3; z <= 1; z++) {
            int tall = 17 - Math.max(0, Math.abs(x) - 5);
            boolean pillar = Math.abs(x) == 4 || Math.abs(x) == 10, proud = z == 1;
            if (proud && !pillar && Math.abs(x) != 5) continue;
            for (int y = 0; y <= tall + (pillar ? 1 : 0); y++) b.set(x, y, z, pillar ? Kit.of(y == 0 || y > tall ? "chiseled_deepslate" : "polished_deepslate") : proud ? wall.at(x, y, z) : y % 6 == 5 ? Kit.of("polished_andesite") : wall.at(x, y, z));
        }
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 8 - Math.abs(x) / 2; y++) for (int z = -3; z <= 1; z++) b.air(x, y, z);
        for (int side = -1; side <= 1; side += 2) {
            for (int y = 1; y <= 8; y++) b.set(side * 3, y, 1, "polished_deepslate");
            b.set(side * 7, 1, 2, "chiseled_deepslate");
            b.set(side * 7, 2, 2, "campfire[lit=true]");
            for (int y = 9; y <= 12; y++) b.set(side * 7, y, 1, y == 12 ? Kit.facing(Kit.of("orange_wall_banner"), Kit.S) : Kit.AIR);
            // a dwarf of stone with his axe
            Brush s = b.at(side * 8, 0, 3);
            s.box(-1, 0, 0, 1, 1, 1, "polished_andesite");
            s.box(-1, 2, 0, 1, 5, 1, "stone_bricks");
            s.box(-1, 6, 0, 1, 7, 1, "smooth_stone");
            s.set(0, 5, 2, "smooth_stone");
            s.set(0, 6, 2, "stone_brick_stairs[facing=north,half=top]");
            for (int y = 2; y <= 7; y++) s.set(-side * 2, y, 1, "stone_brick_wall");
            s.set(-side * 2, 8, 1, "iron_block");
            s.set(-side * 3, 8, 1, "stone_brick_stairs[facing=east]");
            s.set(-side * 3, 7, 1, "iron_bars");
            for (int x = -2; x <= 3; x++) for (int z = 0; z <= 2; z++) site.land.pad(s.px(x, z), s.pz(x, z), b.oy, Land.PROP);
        }
        // a hammer in light over the gate
        for (int x = -2; x <= 2; x++) for (int y = 13; y <= 14; y++) b.set(x, y, 0, "shroomlight");
        for (int y = 10; y <= 12; y++) b.set(0, y, 0, "shroomlight");
        for (int x = -3; x <= 3; x++) for (int y = 10; y <= 15; y++) b.set(x, y, 1, b.get(x, y, 0) != null && Kit.of("shroomlight").equals(b.get(x, y, 0)) ? "orange_stained_glass" : "deepslate_tiles");
        // the hall
        int z0 = -26, z1 = -4;
        for (int x = -9; x <= 9; x++) for (int z = z0; z <= z1; z++) {
            boolean rim = Math.abs(x) == 9 || z == z0 || z == z1 && Math.abs(x) > 2;
            int tall = 10 - Math.max(0, Math.abs(x) - 5);
            for (int y = 0; y <= tall + 1; y++) b.set(x, y, z, y == 0 ? floor.at(x, y, z) : rim || y == tall + 1 ? wall.at(x, y, z) : Kit.AIR);
            if (Math.abs(x) <= 1 && !rim) b.set(x, 0, z, "polished_andesite");
            if (Math.abs(x) == 2 && !rim) b.set(x, 0, z, Math.floorMod(z, 4) == 0 ? "waxed_cut_copper" : "polished_blackstone");
            if (Math.abs(x) <= 1 && z > z0 + 4 && z < z1) b.set(x, 1, z, x == 0 ? "orange_carpet" : "gray_carpet");
            if (Math.abs(x) == 7 && !rim && z > z0 + 6 && z < z1 - 1 && Math.floorMod(z, 6) != 4) {
                // fire runs at both sides, under bars
                b.set(x, -1, z, "deepslate_bricks");
                b.set(x, 0, z, "lava");
                b.set(x, 1, z, "iron_bars");
            }
        }
        for (int z = z0 + 5; z <= z1 - 3; z += 5) for (int side = -1; side <= 1; side += 2) {
            for (int y = 1; y <= 10; y++) b.set(side * 5, y, z, y == 1 || y == 9 ? "chiseled_deepslate" : "polished_deepslate");
            for (Direction f : Kit.SIDES) {
                b.stairs(side * 5 + f.getStepX(), 1, z + f.getStepZ(), "deepslate_bricks", f.getOpposite(), false);
                b.stairs(side * 5 + f.getStepX(), 10, z + f.getStepZ(), "deepslate_bricks", f.getOpposite(), true);
            }
            b.lamp(side * 3, 10, z, "lantern", 3);
            // a ring of light in gold around every pillar
            b.set(side * 5, 5, z, "shroomlight");
            for (Direction f : Kit.SIDES) {
                b.set(side * 5 + f.getStepX(), 5, z + f.getStepZ(), Kit.of("dark_oak_trapdoor[open=true,facing=" + f.getSerializedName() + "]"));
                b.set(side * 5 + f.getStepX(), 7, z + f.getStepZ(), Kit.facing(Kit.of(f == Kit.S || f == Kit.N ? "orange_wall_banner" : "black_wall_banner"), f));
            }
            b.set(side * 5, 4, z, "waxed_chiseled_copper");
            b.set(side * 5, 6, z, "waxed_chiseled_copper");
        }
        int house = site.houses++;
        site.doors.add(b.pos(0, 1, 2));
        Lot lot = new Lot(b.at(-HALF, 0, -BACK), HALF * 2 + 1, BACK + 2, house, site.dice);
        Building known = site.building(lot).is("town_hall").high(14);
        known.door = b.pos(0, 1, 2);
        for (int side = -1; side <= 1; side += 2) known.part(Access.PRIVATE, "house", HALF + side * 10, 0, BACK + z0, HALF + side * 16, 5, BACK + z1);
        // the seat of the lord on three steps, and forges beside it
        for (int x = -3; x <= 3; x++) for (int z = z0 + 1; z <= z0 + 4; z++) {
            int up = Math.min(3 - Math.abs(x) + (z == z0 + 1 ? 1 : 0), z0 + 4 - z + 1);
            if (up <= 0 || Math.abs(x) == 3) continue;
            for (int y = 1; y <= Math.min(2, up); y++) b.set(x, y, z, y == Math.min(2, up) && z > z0 + 2 ? Kit.facing(Kit.of("polished_deepslate_stairs"), Kit.N) : Kit.of("polished_deepslate"));
        }
        b.set(0, 3, z0 + 1, "polished_blackstone_stairs[facing=north]");
        for (int side = -1; side <= 1; side += 2) b.set(side, 3, z0 + 1, "gold_block");
        // a great window of fire behind the seat, in the form of an anvil
        for (int x = -4; x <= 4; x++) for (int y = 3; y <= 9; y++) {
            boolean anvil = y >= 7 && Math.abs(x) <= 4 - (y == 9 ? 1 : 0) || y >= 5 && Math.abs(x) <= 1 || y <= 4 && Math.abs(x) <= 3 - (y - 3);
            if (!anvil) continue;
            b.set(x, y, z0, "orange_stained_glass");
            b.set(x, y, z0 - 1, "shroomlight");
        }
        for (int side = -1; side <= 1; side += 2) {
            b.set(side * 3, 1, z0 + 2, "chiseled_deepslate");
            b.set(side * 3, 2, z0 + 2, "campfire[lit=true]");
        }
        site.post(b.pos(0, 3, z0 + 2), Job.LORD, 0, house);
        for (int side = -1; side <= 1; side += 2) {
            b.set(side * 8, 1, z0 + 1, "lava_cauldron");
            b.set(side * 7, 1, z0 + 1, "blast_furnace[facing=south,lit=true]");
            b.set(side * 6, 1, z0 + 1, "deepslate_bricks");
            b.set(side * 8, 1, z0 + 2, side > 0 ? "blast_furnace[facing=west,lit=true]" : "blast_furnace[facing=east,lit=true]");
            b.set(side * 6, 1, z0 + 4, "anvil[facing=west]");
            site.post(b.pos(side * 7, 1, z0 + 3), Job.SMITH, 1 + (side + 1) / 2, house);
        }
        b.store(-5, 1, z0 + 1, "chest", Kit.S, "shop_smith");
        b.store(5, 1, z0 + 1, "chest", Kit.S, "rich_house");
        // a long table down the middle
        for (int side = -1; side <= 1; side += 2) for (int z = z0 + 9; z <= z0 + 15; z++) {
            b.set(side * 3, 1, z, "spruce_slab[type=top]");
            if (z % 3 == 0) b.set(side * 3, 2, z, "candle[lit=true,candles=3]");
            b.stairs(side * 2, 1, z, "spruce_planks", side > 0 ? Kit.W : Kit.E, false);
        }
        site.post(b.pos(0, 1, z0 + 12), Job.COOK, 5, house);
        site.post(b.pos(4, 1, z1 - 1), Job.GUARD, 3, house);
        site.post(b.pos(-4, 1, z1 - 1), Job.GUARD, 4, house);
        // rooms in the rock, two at each side
        for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 2; k++) {
            int cz = z0 + 9 + k * 9, x0 = side * 10, x1 = side * 15, lo = Math.min(x0, x1), hi = Math.max(x0, x1);
            Room room = new Room(site, site.style, lot, 1, 3);
            for (int x = lo - 1; x <= hi + 1; x++) for (int z = cz - 3; z <= cz + 3; z++) for (int y = 0; y <= 4; y++) {
                boolean in = x >= lo && x <= hi && Math.abs(z - cz) <= 2 && y > 0 && y < 4;
                if (in) b.air(x, y, z);
                else if (Math.abs(x) > 9 || y == 0) b.set(x, y, z, y == 0 ? Kit.of("spruce_planks") : wall.at(x, y, z));
            }
            room.open(lo + HALF, cz - 2 + BACK, hi + HALF, cz + 2 + BACK);
            b.door(side * 9, 1, cz, "spruce_door", side > 0 ? Kit.W : Kit.E, false);
            for (int y = 0; y <= 1; y++) b.set(side * 7, y, cz, y == 0 ? Kit.of("polished_deepslate") : Kit.AIR);
            room.keep(side * 10 + HALF, cz + BACK);
            room.bedroom(2);
            room.lamps(1);
        }
    }
}
