package dragonrealms.date;

import dragonrealms.bond.Ground;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Where two or more can sit down together: a table with chairs that is there already, one that is laid for the evening, or a blanket on the grass. */
final class Venue {
    enum Sort {STANDS, LAID, BLANKET, SKY, BARE}

    /** @param at where the feet are; yaw: where who sits looks; out: where they stand up */
    record Seat(Vec3 at, float yaw, Vec3 out) {
        Vec3 look() {
            return Vec3.directionFromRotation(0, this.yaw);
        }
    }

    final Sort sort;
    /** the first two look at each other, or at the same sky */
    final List<Seat> seats;
    /** the middle of the table, at the height of its top; of a blanket, on the ground */
    final Vec3 middle;
    /** the blocks that are the table */
    final List<BlockPos> tables;
    /** whether something stands in the middle of the table already */
    final boolean decked;

    private Venue(Sort sort, List<Seat> seats, Vec3 middle, List<BlockPos> tables, boolean decked) {
        this.sort = sort;
        this.seats = seats;
        this.middle = middle;
        this.tables = tables;
        this.decked = decked;
    }

    boolean ground() {
        return this.sort == Sort.BLANKET || this.sort == Sort.SKY || this.sort == Sort.BARE;
    }

    BlockPos pos() {
        return BlockPos.containing(this.middle);
    }

    /** A table for so many, there already or with room for one. */
    @Nullable
    static Venue table(ServerLevel level, BlockPos around, int radius, int people) {
        Venue there = stands(level, around, radius, people);
        return there != null ? there : laid(level, around, radius, people);
    }

    /** Of all the places where one can eat, the one with a table that is free, and never a stall in the street if there is another one. */
    static BlockPos tavern(ServerLevel level, List<BlockPos> all, double far) {
        for (BlockPos p : all.subList(0, Math.min(8, all.size()))) if (level.isLoaded(p) && p.closerThan(all.getFirst(), far) && !level.canSeeSky(p.above(2)) && stands(level, p, 9, 2) != null) return p;
        return all.getFirst();
    }

    // ---- furniture

    /** Where somebody on these stairs looks, or null if they are no chair. */
    @Nullable
    private static Direction chair(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (!(state.getBlock() instanceof StairBlock) || state.getValue(StairBlock.HALF) != Half.BOTTOM || !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) return null;
        return state.getValue(StairBlock.FACING).getOpposite();
    }

    private static double top(ServerLevel level, BlockPos at) {
        var shape = level.getBlockState(at).getCollisionShape(level, at);
        return shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
    }

    private static boolean table(ServerLevel level, BlockPos at) {
        double top = top(level, at), over = top(level, at.above());
        return top > 0.7 && top <= 1.01 && over < 0.7;
    }

    @Nullable
    private static Seat seat(ServerLevel level, BlockPos at, Direction look, double floor) {
        if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(at).deflate(0.1), LivingEntity::isAlive).isEmpty()) return null;
        Vec3 out = null;
        for (Direction d : new Direction[]{look.getClockWise(), look.getCounterClockWise(), look.getOpposite()}) if (out == null && Ground.stands(level, at.relative(d))) out = Vec3.atBottomCenterOf(at.relative(d));
        if (out == null) return null;
        return new Seat(new Vec3(at.getX() + 0.5 + look.getStepX() * 0.12, floor, at.getZ() + 0.5 + look.getStepZ() * 0.12), look.toYRot(), out);
    }

    @Nullable
    private static Venue stands(ServerLevel level, BlockPos around, int radius, int people) {
        Venue best = null;
        double most = -1.0E9;
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-radius, -2, -radius), around.offset(radius, 3, radius))) {
            if (!level.isLoaded(p)) continue;
            Direction look = chair(level, p);
            if (look == null || look.getAxisDirection() == Direction.AxisDirection.NEGATIVE) continue;
            BlockPos one = p.immutable(), middle = one.relative(look), two = one.relative(look, 2);
            if (!table(level, middle) || chair(level, two) != look.getOpposite()) continue;
            Seat a = seat(level, one, look, one.getY()), b = seat(level, two, look.getOpposite(), one.getY());
            if (a == null || b == null) continue;
            List<Seat> seats = new ArrayList<>(List.of(a, b));
            List<BlockPos> tables = new ArrayList<>(List.of(middle));
            Direction side = look.getClockWise();
            for (int way : new int[]{1, -1}) for (int i = 1; i < 4; i++) {
                BlockPos next = middle.relative(side, i * way);
                if (!table(level, next)) break;
                tables.add(next);
                for (Direction d : new Direction[]{look.getOpposite(), look}) if (chair(level, next.relative(d)) == d.getOpposite()) {
                    Seat more = seat(level, next.relative(d), d.getOpposite(), one.getY());
                    if (more != null) seats.add(more);
                }
            }
            if (seats.size() < people) continue;
            double score = -Math.sqrt(one.distSqr(around)) + (seats.size() - people) * 0.8 + level.getRandom().nextDouble() * 3;
            // a cake on it leaves no room for plates
            BlockState on = level.getBlockState(middle.above());
            if (on.is(Blocks.CAKE)) score -= 6;
            if (score <= most) continue;
            most = score;
            best = new Venue(Sort.STANDS, seats, new Vec3(middle.getX() + 0.5, middle.getY() + top(level, middle), middle.getZ() + 0.5), tables, !on.isAir());
        }
        return best;
    }

    // ---- a table that is brought

    private static boolean climbs(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        return state.is(BlockTags.CLIMBABLE) || state.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock && level.getBlockState(at.below()).is(BlockTags.CLIMBABLE);
    }

    /** Where one gets to on foot from there, also through doors: rooms are small, and in the end there is always the street before the house. */
    static List<BlockPos> floor(ServerLevel level, BlockPos from, int radius, int most) {
        List<BlockPos> all = new ArrayList<>();
        BlockPos start = null;
        for (BlockPos p : BlockPos.withinManhattan(from, 4)) if (start == null && level.isLoaded(p) && Ground.stands(level, p)) start = p.immutable();
        if (start == null) return all;
        Set<BlockPos> seen = new HashSet<>(Set.of(start));
        java.util.ArrayDeque<BlockPos> next = new java.util.ArrayDeque<>(List.of(start));
        while (!next.isEmpty() && all.size() < most) {
            BlockPos at = next.poll();
            boolean ladder = climbs(level, at);
            if (!ladder && !(level.getBlockState(at).getBlock() instanceof DoorBlock)) all.add(at);
            if (ladder) for (BlockPos up : new BlockPos[]{at.above(), at.below()}) if (level.isLoaded(up) && (climbs(level, up) || Ground.stands(level, up)) && seen.add(up)) next.add(up);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = at.relative(d);
                if (Math.abs(side.getX() - from.getX()) > radius || Math.abs(side.getZ() - from.getZ()) > radius || !level.isLoaded(side) || !seen.add(side)) continue;
                if (level.getBlockState(side).getBlock() instanceof DoorBlock || climbs(level, side)) {
                    next.add(side);
                    continue;
                }
                for (int dy : new int[]{0, 1, -1}) if (Ground.stands(level, side.above(dy))) {
                    next.add(side.above(dy));
                    seen.add(side.above(dy));
                    break;
                }
            }
        }
        return all;
    }

    @Nullable
    private static Venue laid(ServerLevel level, BlockPos around, int radius, int people) {
        List<BlockPos> floor = floor(level, around, radius + 4, 520);
        Set<BlockPos> set = new HashSet<>(floor);
        Venue best = null;
        double most = -1.0E9;
        int wide = people > 2 ? 2 : 1;
        for (BlockPos c : floor) for (Direction look : new Direction[]{Direction.EAST, Direction.SOUTH}) {
            Direction side = look.getClockWise();
            boolean fits = true;
            for (int i = 0; i < wide && fits; i++) for (int d = -1; d <= 1 && fits; d++) fits = set.contains(c.relative(side, i).relative(look, d));
            if (!fits) continue;
            int free = 0;
            boolean door = false;
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                if (set.contains(c.offset(x, 0, z))) free++;
                if (Math.abs(x) < 3 && level.getBlockState(c.offset(x, 0, z)).getBlock() instanceof DoorBlock) door = true;
            }
            double far = Math.sqrt(c.distSqr(around)), score = free * 0.5 - Math.abs(far - 3) * 0.7 - (door ? 9 : 0) - (far < 1.5 ? 5 : 0) - (level.canSeeSky(c) ? 5 : 0) + level.getRandom().nextDouble();
            if (score <= most) continue;
            List<Seat> seats = new ArrayList<>();
            for (int i = 0; i < wide; i++) {
                BlockPos t = c.relative(side, i);
                for (Direction d : new Direction[]{look.getOpposite(), look}) {
                    BlockPos s = t.relative(d);
                    Seat seat = seat(level, s, d.getOpposite(), s.getY());
                    if (seat != null) seats.add(seat);
                }
            }
            if (wide > 1) for (int end : new int[]{-1, wide}) {
                BlockPos s = c.relative(side, end);
                Seat seat = set.contains(s) ? seat(level, s, end < 0 ? side : side.getOpposite(), s.getY()) : null;
                if (seat != null) seats.add(seat);
            }
            if (seats.size() < people) continue;
            List<BlockPos> tables = new ArrayList<>();
            for (int i = 0; i < wide; i++) tables.add(c.relative(side, i).immutable());
            most = score;
            best = new Venue(Sort.LAID, seats, new Vec3(c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5), tables, false);
        }
        return best;
    }

    // ---- under the sky

    /** Three by three of level ground that nobody has built. */
    private static boolean meadow(ServerLevel level, BlockPos c) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockPos p = c.offset(x, 0, z);
            BlockState under = level.getBlockState(p.below());
            if (!Ground.stands(level, p) || !(under.is(BlockTags.SUBSTRATE_OVERWORLD) || under.is(BlockTags.GRASS_BLOCKS) || under.is(BlockTags.SAND) || under.is(BlockTags.SNOW) || under.is(BlockTags.BASE_STONE_OVERWORLD)) || !level.canSeeSky(p)) return false;
        }
        return true;
    }

    /** A blanket there. @param look where both look, or NaN if they sit opposite to each other */
    @Nullable
    static Venue blanket(ServerLevel level, BlockPos c, float look) {
        if (!meadow(level, c)) return null;
        Vec3 middle = Vec3.atBottomCenterOf(c);
        boolean sky = !Float.isNaN(look);
        Vec3 way = Vec3.directionFromRotation(0, sky ? look : 0);
        List<Seat> seats = new ArrayList<>();
        if (sky) {
            // side by side: the one of the player is at the left of the other one
            Vec3 right = Vec3.directionFromRotation(0, look + 90).scale(0.42);
            seats.add(new Seat(middle.subtract(right), look, middle.subtract(right.scale(2.4))));
            seats.add(new Seat(middle.add(right), look, middle.add(right.scale(2.4))));
        } else {
            seats.add(new Seat(middle.subtract(way.scale(0.95)), 0, middle.subtract(way.scale(1.2))));
            seats.add(new Seat(middle.add(way.scale(0.95)), 180, middle.add(way.scale(1.2))));
        }
        return new Venue(sky ? Sort.SKY : Sort.BLANKET, seats, middle, List.of(), false);
    }

    /** Side by side on the floor just where two stand, looking the same way; or null if there is no room for both. @param yaw where they look */
    @Nullable
    static Venue bare(ServerLevel level, Vec3 one, float yaw) {
        for (float turn : new float[]{0, 90, -90, 180}) {
            Vec3 right = Vec3.directionFromRotation(0, yaw + turn + 90).scale(0.86);
            Vec3 a = Ground.floor(level, one, 1), b = Ground.floor(level, one.add(right), 1);
            if (a == null || b == null || Math.abs(a.y - b.y) > 0.3 || !Ground.stands(level, BlockPos.containing(b.add(0, 0.1, 0)))) continue;
            List<Seat> seats = List.of(new Seat(a, yaw + turn, a), new Seat(b, yaw + turn, b));
            return new Venue(Sort.BARE, seats, a.add(b).scale(0.5), List.of(), false);
        }
        return null;
    }

    /** Some beautiful place in the open that is not far away: high up, by the water, among flowers. @param sky to look at the sky from there, and at which hour */
    @Nullable
    static Venue view(ServerLevel level, BlockPos from, boolean sky, int hour) {
        Venue best = null;
        double most = -1.0E9;
        var dice = level.getRandom();
        int found = 0;
        for (int i = 0; i < 700 && found < 36; i++) {
            double a = dice.nextDouble() * Math.PI * 2, r = 12 + dice.nextDouble() * 62;
            int x = from.getX() + (int) (Math.cos(a) * r), z = from.getZ() + (int) (Math.sin(a) * r);
            if (!level.isLoaded(new BlockPos(x, from.getY(), z))) continue;
            BlockPos c = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(c.getY() - from.getY()) > 22 || !meadow(level, c)) continue;
            found++;
            // the sun goes down in the west; at night whatever lies open
            float look = 90;
            double open = -1.0E9;
            for (int d = 0; d < 8; d++) {
                float yaw = d * 45;
                if (sky && hour < 13400 && Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw - 90)) > 46) continue;
                Vec3 way = Vec3.directionFromRotation(0, yaw);
                double worth = d == 2 && hour < 13400 ? 6 : 0;
                for (int far = 6; far <= 30; far += 8) {
                    int vx = x + (int) (way.x * far), vz = z + (int) (way.z * far);
                    if (!level.isLoaded(new BlockPos(vx, c.getY(), vz))) continue;
                    int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING, vx, vz);
                    worth += Math.clamp(c.getY() - h, -6, 5);
                    if (level.getFluidState(new BlockPos(vx, h - 1, vz)).is(net.minecraft.tags.FluidTags.WATER)) worth += 4;
                }
                if (worth > open) {
                    open = worth;
                    look = yaw;
                }
            }
            double score = open - r * 0.06;
            // no grass through the blanket
            for (int k = 0; k < 9; k++) if (!level.getBlockState(c.offset(k % 3 - 1, 0, k / 3 - 1)).isAir()) score -= 1.6;
            for (int k = 0; k < 8; k++) if (level.getBlockState(c.offset(dice.nextInt(9) - 4, 0, dice.nextInt(9) - 4)).is(BlockTags.FLOWERS)) score += 2;
            if (score <= most) continue;
            Venue v = blanket(level, c, sky ? look : Float.NaN);
            if (v == null) continue;
            most = score;
            best = v;
        }
        return best;
    }

    /** Close by, wherever there is room for a blanket. */
    @Nullable
    static Venue near(ServerLevel level, BlockPos from, float look) {
        for (BlockPos p : BlockPos.withinManhattan(from, 9)) {
            Venue v = level.isLoaded(p) ? blanket(level, p.immutable(), look) : null;
            if (v != null) return v;
        }
        return null;
    }

    // ---- laying it

    /** What belongs to the place itself and stays until the end. */
    void lay(ServerLevel level, Props props, boolean love) {
        switch (this.sort) {
            case BARE -> {
            }
            case STANDS -> {
                if (!this.decked) this.candle(props, love);
            }
            case LAID -> {
                for (BlockPos t : this.tables) {
                    Vec3 c = Vec3.atBottomCenterOf(t);
                    boolean one = this.tables.size() == 1;
                    props.block(c.add(0, 0.87, 0), Blocks.DARK_OAK_SLAB.defaultBlockState(), one ? 1.16F : 1, 0.25F, 1.16F, this.tableYaw(), 0);
                    props.block(c.add(0, 0.995, 0), (love ? Blocks.WOOL.red() : Blocks.WOOL.white()).defaultBlockState(), one ? 0.44F : 1.001F, 0.012F, one ? 1.17F : 0.44F, this.tableYaw(), 0);
                    props.block(c, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(), 0.2F, 0.87F, 0.2F, 0, 0);
                    props.block(c, Blocks.DARK_OAK_SLAB.defaultBlockState(), 0.6F, 0.14F, 0.6F, 0, 0);
                }
                for (Seat s : this.seats) props.block(new Vec3(Math.floor(s.at.x) + 0.5, s.at.y, Math.floor(s.at.z) + 0.5), Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.fromYRot(s.yaw).getOpposite()), 0.92F, 1, 0.92F, 0, 0);
                this.candle(props, love);
            }
            case BLANKET, SKY -> {
                float yaw = this.seats.getFirst().yaw;
                Vec3 right = Vec3.directionFromRotation(0, yaw + 90), ahead = Vec3.directionFromRotation(0, yaw);
                for (int x = -2; x < 2; x++) for (int z = -2; z < 2; z++)
                    props.block(this.middle.add(right.scale((x + 0.5) * 0.62)).add(ahead.scale((z + 0.5) * 0.66)), ((x + z & 1) == 0 ? Blocks.WOOL.red() : Blocks.WOOL.white()).defaultBlockState(), 0.62F, 0.03F, 0.66F, yaw, 0);
                Vec3 corner = this.middle.add(right.scale(this.sort == Sort.SKY ? -1.05 : 0.95)).add(ahead.scale(this.sort == Sort.SKY ? 0.5 : 0.1));
                props.block(corner.add(0, 0.03, 0), Blocks.LANTERN.defaultBlockState(), 0.8F, 0.8F, 0.8F, 20, 15);
                props.block(this.middle.subtract(right.scale(this.sort == Sort.SKY ? 1.0 : 0.95)).add(ahead.scale(-0.1)).add(0, 0.03, 0), Blocks.BARREL.defaultBlockState(), 0.36F, 0.3F, 0.28F, yaw + 24, 0);
            }
        }
        if (this.sort == Sort.BLANKET) {
            props.item(this.middle.add(0.25, 0.05, 0.12), new ItemStack(Items.BREAD), 0.34F, 30, true);
            props.item(this.middle.add(-0.3, 0.05, -0.2), new ItemStack(Items.APPLE), 0.26F, -50, true);
            props.item(this.middle.add(-0.12, 0.052, 0.26), new ItemStack(Items.SWEET_BERRIES), 0.28F, 70, true);
        }
    }

    private float tableYaw() {
        return Math.abs(this.seats.getFirst().look().x) > 0.5 ? 90 : 0;
    }

    private void candle(Props props, boolean love) {
        props.block(this.middle, Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.CANDLES, 3).setValue(net.minecraft.world.level.block.CandleBlock.LIT, true), 0.8F, 0.8F, 0.8F, 25, 15);
        if (love && this.sort == Sort.LAID) {
            Vec3 side = Vec3.directionFromRotation(0, this.seats.getFirst().yaw + 90).scale(0.36);
            props.block(this.middle.add(side), Blocks.POTTED_POPPY.defaultBlockState(), 0.62F, 0.62F, 0.62F, 0, 0);
        }
    }

    /** Where the plate of a seat goes. */
    Vec3 plate(int seat) {
        Seat s = this.seats.get(seat);
        if (this.sort == Sort.SKY) return s.at.add(s.look().scale(0.85));
        if (this.sort == Sort.BLANKET) return s.at.add(s.look().scale(0.62)).add(0, 0.03, 0);
        return new Vec3(s.at.x, this.middle.y, s.at.z).add(s.look().scale(0.56));
    }
}
