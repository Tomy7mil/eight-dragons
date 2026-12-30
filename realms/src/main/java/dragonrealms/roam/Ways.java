package dragonrealms.roam;

import dragonrealms.bond.Ground;
import dragonrealms.bond.Stride;
import dragonrealms.people.Busy;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** How a party finds the way over open land: straight on from one place in sight to the next, and round what cannot be crossed. */
final class Ways {
    private Ways() {
    }

    /** The ground of a column under the open sky, or the water on it; null where nothing is loaded or one cannot stand. */
    @Nullable
    static BlockPos ground(ServerLevel level, double x, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 9; i++) {
            // a tree in the way: beside it
            int bx = (int) Math.floor(x) + (i == 0 ? 0 : new int[]{1, -1, 0, 0, 1, -1, 1, -1}[i - 1]), bz = (int) Math.floor(z) + (i == 0 ? 0 : new int[]{0, 0, 1, -1, 1, -1, -1, 1}[i - 1]);
            p.set(bx, 0, bz);
            if (!level.isLoaded(p)) return null;
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p);
            // the trunk or a branch: there is ground further down, as a rule
            if (level.getBlockState(at.below()).is(BlockTags.LOGS)) {
                if (i < 5) continue;
                BlockPos.MutableBlockPos down = at.mutable();
                for (int n = 0; n < 26 && !Ground.stands(level, down); n++) down.move(0, -1, 0);
                if (!Ground.stands(level, down) || !Ground.earth(level.getBlockState(down.below()))) continue;
                return down.immutable();
            }
            if (level.getFluidState(at.below()).is(FluidTags.WATER)) return at.below();
            if (Ground.stands(level, at)) return at;
        }
        return null;
    }

    /** Water as far as is known: what is not loaded is taken for land. */
    static boolean wet(ServerLevel level, double x, double z) {
        BlockPos at = BlockPos.containing(x, 0, z);
        return level.isLoaded(at) && !level.getFluidState(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at).below()).isEmpty();
    }

    /** Places for so many around one. */
    static List<Vec3> spread(ServerLevel level, BlockPos at, int many) {
        List<Vec3> all = new ArrayList<>();
        List<BlockPos> floor = Ground.around(level, at, 4, 40);
        for (int i = 0; i < many; i++) {
            BlockPos p = floor.isEmpty() ? at : floor.get(Math.min(floor.size() - 1, i * 5));
            all.add(new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5));
        }
        return all;
    }

    static double flat(Vec3 a, Vec3 b) {
        return Math.hypot(a.x - b.x, a.z - b.z);
    }

    static double flat(Vec3 a, BlockPos b) {
        return Math.hypot(a.x - b.getX() - 0.5, a.z - b.getZ() - 0.5);
    }

    /** From here to there on foot, however far it is. Whoever goes first does it, and the others follow. */
    static final class March implements Doing {
        private static final int STEP = 17;
        final BlockPos to;
        private final double pace;
        private final int close;
        @Nullable
        private Vec3 next;
        private int since, fails, looks;
        private double best, aside;
        /** along the shore, always to the same side: 1 or -1, and how many steps already */
        private int side, shore;
        /** no way at all, for too long */
        boolean lost;

        March(BlockPos to, double pace, int close) {
            this.to = to;
            this.pace = pace;
            this.close = close;
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            int t = w.tickCount;
            Vec3 here = w.position();
            double far = flat(here, this.to);
            if (far <= this.close) {
                w.stride.stop();
                return false;
            }
            if (this.next == null || flat(here, this.next) < 2.5) {
                this.next = this.step(level, here, far);
                this.since = t;
                this.best = 1.0E9;
                if (this.next == null) {
                    if (++this.looks > 20) this.lost = true;
                    return !this.lost;
                }
                this.looks = 0;
            }
            double left = this.next.distanceTo(here);
            if (left < this.best - 0.4) {
                this.best = left;
                this.since = t;
                if (this.fails > 0 && t % 200 == 0) this.fails--;
            } else if (t - this.since > 70) {
                // not a step closer: from another side, and out of sight simply there
                this.fails++;
                if (this.fails % 3 == 0 && this.hop(level, w)) {
                    this.next = null;
                    return true;
                }
                if (this.fails > 9) {
                    this.lost = true;
                    return false;
                }
                this.aside = (level.getRandom().nextBoolean() ? 1 : -1) * (0.5 + this.fails % 4 * 0.45);
                this.next = null;
                return true;
            }
            w.stride.go(this.next, this.pace, 1);
            return true;
        }

        @Override
        public Busy busy(Wanderer w) {
            return w.guide() != null && w.guide().party.stage == Party.Stage.WORK ? Busy.WALK : Busy.LEAD;
        }

        @Nullable
        private Vec3 step(ServerLevel level, Vec3 here, double far) {
            Vec3 way = new Vec3(this.to.getX() + 0.5 - here.x, 0, this.to.getZ() + 0.5 - here.z).normalize();
            BlockPos wet = null;
            // between houses the way goes along the ground, not over the roofs
            boolean streets = dragonrealms.realm.Realms.of(level).at(here) != null;
            // straight on if there is dry land, or else a bit to one side
            for (int i = 0; i < 9; i++) {
                double turn = this.aside + (i + 1) / 2 * 0.3 * (i % 2 == 0 ? 1 : -1), length = Math.min(far, i < 7 ? STEP : 9);
                Vec3 there = here.add(way.yRot((float) turn).scale(length));
                BlockPos at;
                if (streets) {
                    Vec3 floor = level.isLoaded(BlockPos.containing(there)) ? Ground.floor(level, there, 4) : null;
                    at = floor == null || !level.canSeeSky(BlockPos.containing(floor)) ? null : BlockPos.containing(floor.x, floor.y + 0.1, floor.z);
                } else at = ground(level, there.x, there.z);
                if (at == null) continue;
                if (level.getFluidState(at).is(FluidTags.WATER)) {
                    if (wet == null) wet = at;
                    continue;
                }
                // cliffs are for goats
                if (Math.abs(at.getY() - here.y) > length * 0.8 && i < 7) continue;
                this.aside *= 0.5;
                return Vec3.atBottomCenterOf(at);
            }
            this.aside = 0;
            if (wet == null) return null;
            // across it if there is another bank in sight, and else round it, as long as that leads anywhere
            if (this.shore < 14 && !this.bank(level, here, way, far)) {
                if (this.side == 0) this.side = level.getRandom().nextBoolean() ? 1 : -1;
                for (int turned = 0; turned < 2; turned++) {
                    for (double turn = 1.35; turn < 2.3; turn += 0.3) {
                        Vec3 there = here.add(way.yRot((float) (turn * this.side)).scale(STEP));
                        BlockPos at = ground(level, there.x, there.z);
                        if (at == null || level.getFluidState(at).is(FluidTags.WATER) || Math.abs(at.getY() - here.y) > STEP * 0.8) continue;
                        this.shore++;
                        return Vec3.atBottomCenterOf(at);
                    }
                    this.side = -this.side;
                }
            }
            this.shore = Math.max(0, this.shore - 2);
            return Vec3.atBottomCenterOf(wet);
        }

        /** Whether the water ends before one gets tired, straight ahead. */
        private boolean bank(ServerLevel level, Vec3 here, Vec3 way, double far) {
            for (double d = STEP; d < 42; d += 4) {
                Vec3 there = here.add(way.scale(d));
                if (d > far || level.isLoaded(BlockPos.containing(there)) && !wet(level, there.x, there.z)) return true;
            }
            return false;
        }

        /** Nobody looks: everybody some steps further on. */
        private boolean hop(ServerLevel level, Wanderer w) {
            Guide guide = w.guide();
            if (guide == null || this.next == null || !dragonrealms.people.Folks.unseen(level, this.next)) return false;
            for (Wanderer one : guide.folk) if (one.isAlive() && one.distanceToSqr(w) < 400 && !one.unseen(level)) return false;
            BlockPos at = BlockPos.containing(this.next);
            if (!Ground.stands(level, at)) return false;
            List<Vec3> places = spread(level, at, guide.folk.size());
            for (int i = 0; i < guide.folk.size(); i++) {
                Wanderer one = guide.folk.get(i);
                if (one.down() || one.battle.on() || one.chores.busy()) continue;
                one.stride.stop();
                one.snapTo(places.get(i).x, places.get(i).y, places.get(i).z, one.getYRot(), 0);
                one.setDeltaMovement(Vec3.ZERO);
                one.resetFallDistance();
            }
            this.fails = 0;
            return true;
        }

        @Override
        public void end(Wanderer who) {
            who.stride.stop();
        }
    }

    /** To a place close by, looking for the way once in a while. */
    static final class Goes implements Doing {
        private final Vec3 to;
        private final double close, pace;
        private int since = -1;
        boolean there;

        Goes(Vec3 to, double close, double pace) {
            this.to = to;
            this.close = close;
            this.pace = pace;
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (this.since < 0) this.since = w.tickCount;
            if (w.position().distanceToSqr(this.to) <= this.close * this.close) {
                w.stride.stop();
                this.there = true;
                return false;
            }
            if (w.tickCount - this.since > 400 || w.tickCount - this.since > 60 && w.stride.idle() && w.tickCount % 40 == 0) return false;
            w.stride.go(this.to, this.pace, this.close > 1.5 ? 1 : 0);
            return true;
        }

        @Override
        public Busy busy(Wanderer w) {
            return Busy.WALK;
        }

        @Override
        public void end(Wanderer who) {
            who.stride.stop();
        }
    }

    static final double EASY = Stride.WALK * 0.82;
}
