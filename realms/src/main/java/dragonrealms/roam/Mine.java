package dragonrealms.roam;

import dragonrealms.bond.Chores;
import dragonrealms.bond.Ground;
import dragonrealms.bond.Stride;
import dragonrealms.people.Act;
import dragonrealms.people.Busy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;

import java.util.*;

/** Ore: first what one can walk to in a cave, and else a small gallery down to a vein, with torches, whose mouth is closed again in the end. */
final class Mine extends Work {
    private static final int WIDE = 24, DEEP = 34;
    private final BlockPos centre;
    private final List<int[]> sections = new ArrayList<>();
    /** ore that shows, and ore in the rock */
    private final List<BlockPos> open = new ArrayList<>(), deep = new ArrayList<>();
    private int tried, plans, deals;
    /** how often in a row whoever digs has not got to where the next gallery begins */
    int trapped;
    @Nullable
    Gallery gallery;
    /** the one who digs */
    @Nullable
    private Wanderer miner;

    Mine(Guide g) {
        super(g);
        this.centre = g.head.blockPosition();
        for (int x = this.centre.getX() - WIDE >> 4; x <= this.centre.getX() + WIDE >> 4; x++) for (int z = this.centre.getZ() - WIDE >> 4; z <= this.centre.getZ() + WIDE >> 4; z++)
            for (int y = this.centre.getY() + 12 >> 4; y >= Math.max(this.level.getMinSectionY(), this.centre.getY() - DEEP >> 4); y--) this.sections.add(new int[]{x, y, z});
    }

    @Override
    boolean counts(ItemStack stack) {
        return !junk(stack);
    }

    /** Not in the middle of a gallery that has to be closed. */
    @Override
    boolean pauses() {
        return this.gallery == null;
    }

    /** Ore that shows, and else the mouth of the gallery until there is some. */
    @Override
    void deal(Outing.One one, ServerPlayer player) {
        if (this.miner == null) return;
        this.open.sort(Comparator.comparingDouble(p -> p.distToCenterSqr(player.position())));
        for (int i = 0; i < Math.min(1, this.open.size()); i++) {
            BlockPos at = this.open.removeFirst();
            if (!this.ore(at) || Math.abs(at.getY() - player.getY()) > 7 || at.distToCenterSqr(player.position()) > 24 * 24 || !Land.free(this.level, at, this.g.party)) {
                if (this.ore(at)) this.open.addLast(at);
                continue;
            }
            Path path = this.miner.getNavigation().createPath(at, 2);
            if (path == null || path.getEndNode() == null || !path.canReach() && path.getEndNode().asBlockPos().distSqr(at) > 9) continue;
            one.base = at;
            one.blocks.addAll(vein(this.level, at, 6));
            this.open.removeAll(one.blocks);
            return;
        }
        if (this.gallery != null) one.spot = this.gallery.stand;
    }

    @Override
    void back(Outing.One one) {
        this.open.addAll(one.blocks);
    }

    @Override
    String state() {
        if (this.gallery != null) return this.gallery.step == 4 ? "mine.close" : this.gallery.theirs != null ? "mine.yours" : "mine.gallery";
        return this.miner != null && this.miner.doing() instanceof Vein ? "mine" : this.waits() && !this.g.outing().idle() ? "mine.yours" : "mine.look";
    }

    private boolean look() {
        for (int n = 0; n < 8 && !this.sections.isEmpty(); n++) {
            int[] s = this.sections.removeLast();
            LevelChunk chunk = this.level.getChunkSource().getChunkNow(s[0], s[2]);
            if (chunk == null) continue;
            LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(s[1]));
            if (section.hasOnlyAir() || !section.maybeHas(b -> b.is(Tags.BlockItems.ORES.block()))) continue;
            BlockPos corner = SectionPos.of(s[0], s[1], s[2]).origin();
            for (int i = 0; i < 4096; i++) {
                if (!section.getBlockState(i & 15, i >> 8, i >> 4 & 15).is(Tags.BlockItems.ORES.block())) continue;
                BlockPos at = corner.offset(i & 15, i >> 8, i >> 4 & 15);
                boolean shows = false;
                for (Direction d : Direction.values()) shows |= this.level.getBlockState(at.relative(d)).isAir();
                (shows ? this.open : this.deep).add(at);
            }
        }
        if (!this.sections.isEmpty()) return false;
        if (this.tried == 0) {
            Comparator<BlockPos> close = Comparator.comparingDouble(p -> p.distSqr(this.centre));
            this.open.sort(close);
            this.deep.sort(close);
        }
        return true;
    }

    @Override
    boolean think() {
        if (!this.look()) return true;
        this.miner = this.g.head;
        if (this.miner == null) return false;
        // the way to it has to be looked for: not in every moment
        if (this.g.easy() && (this.deals++ & 3) == 0) this.g.outing().deal(this);
        if (this.gallery != null && this.gallery.over) this.gallery = null;
        if (this.miner.doing() instanceof Vein || this.gallery != null) {
            // the others wait at the mouth, or pick up what there is to pick up
            if (this.gallery != null && !(this.miner.doing() instanceof Gallery)) {
                if (this.miner.idle()) this.miner.begin(this.gallery);
            }
            if (this.gallery != null) for (Wanderer w : this.g.folk) if (w != this.miner && w.idle() && w.distanceToSqr(this.miner) < 22 * 22) {
                Vec3 at = this.gallery.outside(this.level, w.slot);
                w.begin(Ways.flat(w.position(), at) > 2 || Math.abs(w.getY() - at.y) > 3 ? new Ways.Goes(at, 1.2, Stride.WALK) : new Stands(w.getRandom().nextInt(3) == 0 ? Act.LOOK : Act.GUARD, 120));
            }
            return true;
        }
        if (this.miner.chores.busy() || this.miner.doing() != null) return true;
        if (this.enough()) {
            this.light(false);
            return false;
        }
        this.rest();
        if (this.g.easy() && this.g.outing().spares() && this.waits() && !this.g.outing().idle()) return true;
        if (!Land.allowed(this.level) || this.tried == 0 && this.plans == 0 && !Land.free(this.level, this.centre, this.g.party)) return this.elsewhere();
        // what one can see and reach
        while (!this.open.isEmpty() && this.tried < 14) {
            BlockPos at = this.open.removeFirst();
            if (!this.ore(at)) continue;
            this.tried++;
            if (!Land.free(this.level, at, this.g.party)) return true;
            Path path = this.miner.getNavigation().createPath(at, 2);
            if (path == null || path.getEndNode() == null || !path.canReach() && path.getEndNode().asBlockPos().distSqr(at) > 12) return true;
            this.miner.begin(new Vein(vein(this.level, at, 12)));
            this.light(true);
            this.g.speak("ore");
            return true;
        }
        // or a gallery to what lies in the rock
        for (int n = 0; n < 1 && !this.deep.isEmpty() && this.plans < 60; n++) {
            BlockPos at = this.deep.removeFirst();
            if (!this.ore(at) || at.getY() > this.centre.getY() + 10) continue;
            this.plans++;
            this.gallery = Gallery.plan(this, at);
            if (this.gallery == null) continue;
            this.light(true);
            this.g.speak("gallery");
            this.miner.begin(this.gallery);
            return true;
        }
        if (!this.deep.isEmpty() && this.plans < 60) return true;
        this.light(false);
        return this.elsewhere();
    }

    private boolean ore(BlockPos at) {
        return this.level.getBlockState(at).is(Tags.BlockItems.ORES.block());
    }

    private void light(boolean on) {
        if (this.miner != null && this.miner.bond() != null) this.miner.bond().lights = on;
    }

    @Override
    void close() {
        this.light(false);
        if (this.gallery != null) this.gallery.shut(this.level);
    }

    /** One block of a mouth is put back, unless somebody stands in it or a player is still down there. @return true when it is done */
    static boolean closes(ServerLevel level, Party.Litter l) {
        if (l.is().isAir()) for (ServerPlayer p : level.players()) if (!p.isSpectator() && p.blockPosition().closerThan(l.at(), 18) && p.getY() < l.at().getY() + 1.5 && !level.canSeeSky(BlockPos.containing(p.getEyePosition()))) return false;
        return Camp.remove(level, l);
    }

    /** Mouths that could not be closed because somebody stood in them: as soon as they are free. */
    static void sweeps(Guide g) {
        if (g.party.litter.isEmpty() || g.camp != null || g.work instanceof Mine m && m.gallery != null) return;
        g.party.litter.removeIf(l -> l.is().isAir() && g.level.isLoaded(l.at()) && closes(g.level, l));
    }

    /** What belongs together. */
    static List<BlockPos> vein(ServerLevel level, BlockPos from, int most) {
        Block kind = level.getBlockState(from).getBlock();
        List<BlockPos> all = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(List.of(from));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(from));
        while (!next.isEmpty() && all.size() < most) {
            BlockPos at = next.poll();
            all.add(at);
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) if (level.getBlockState(p).is(kind) && seen.add(p.immutable())) next.add(p.immutable());
        }
        return all;
    }

    /** Ore that is there for the taking. */
    private static final class Vein implements Doing {
        private final List<BlockPos> blocks;
        private boolean begun;

        Vein(List<BlockPos> blocks) {
            this.blocks = blocks;
        }

        @Override
        public boolean fragile() {
            return false;
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (this.begun) {
                Guide.learn(w, dragonrealms.saga.Craft.MINING, 3);
                return false;
            }
            this.begun = true;
            w.chores.take(Chores.Task.ORE, this.blocks);
            return true;
        }

        @Override
        public Busy busy(Wanderer w) {
            return Busy.MINE;
        }
    }

    /**
     * A way down into the rock, two blocks high and one wide, straight to the vein. Whoever digs it does not dig under water nor under sand,
     * and in the end the mouth is filled again as it was, so that nobody falls into it.
     */
    static final class Gallery implements Doing {
        private final Mine mine;
        private final BlockPos stand, ore;
        private final List<BlockPos> dig;
        /** the first steps of it, from the inside to the outside, as they were */
        private final List<Party.Litter> mouth;
        private int step, since;
        boolean over;
        /** the player who takes the ore out, now that the way is open */
        Outing.@Nullable One theirs;
        private boolean offered;
        /** how much of it was left the last time */
        private int were;
        private final BlockPos inside;

        private Gallery(Mine mine, BlockPos stand, BlockPos ore, BlockPos inside, List<BlockPos> dig, List<Party.Litter> mouth) {
            this.mine = mine;
            this.stand = stand;
            this.ore = ore;
            this.inside = inside;
            this.dig = dig;
            this.mouth = mouth;
        }

        @Override
        public boolean fragile() {
            return false;
        }

        @Nullable
        static Gallery plan(Mine mine, BlockPos ore) {
            ServerLevel level = mine.level;
            Gallery best = null;
            for (Direction d : Direction.Plane.HORIZONTAL) for (int k = 4; k <= 15; k++) {
                if (best != null && best.dig.size() <= k * 2) break;
                int x = ore.getX() + d.getStepX() * k, z = ore.getZ() + d.getStepZ() * k;
                if (!level.isLoaded(new BlockPos(x, 0, z))) break;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), drop = y - ore.getY();
                if (drop < 0 || drop > k - 2 || Math.abs(y - mine.centre.getY()) > 14) continue;
                BlockPos stand = new BlockPos(x, y, z);
                if (!Ground.stands(level, stand)) continue;
                Gallery one = along(mine, stand, ore, d.getOpposite(), k, drop);
                if (one != null && (best == null || one.dig.size() < best.dig.size())) best = one;
            }
            return best == null || !Land.free(level, ore, mine.g.party) || !Land.free(level, best.stand, mine.g.party) ? null : best;
        }

        @Nullable
        private static Gallery along(Mine mine, BlockPos stand, BlockPos ore, Direction way, int length, int drop) {
            ServerLevel level = mine.level;
            List<BlockPos> dig = new ArrayList<>();
            List<List<Party.Litter>> first = new ArrayList<>();
            BlockPos last = stand;
            for (int i = 1; i < length; i++) {
                BlockPos feet = stand.relative(way, i).below(Math.min(i, drop));
                int high = i <= drop ? 2 : 1;
                if (!solid(level, feet.below())) return null;
                List<Party.Litter> old = new ArrayList<>();
                for (int up = high; up >= 0; up--) {
                    BlockPos p = feet.above(up);
                    BlockState state = level.getBlockState(p);
                    if (state.isAir()) continue;
                    if (!soft(level, p, state)) return null;
                    dig.add(p);
                    if (up < 2 || i <= 3) old.addFirst(new Party.Litter(p, state, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
                }
                // what is over the head stays there
                if (level.getBlockState(feet.above(high + 1)).getBlock() instanceof FallingBlock) return null;
                if (!old.isEmpty() && first.size() < 4) first.add(old);
                last = feet;
            }
            if (dig.size() < 4 || dig.size() > 44) return null;
            List<Party.Litter> mouth = new ArrayList<>();
            for (List<Party.Litter> part : first.reversed()) mouth.addAll(part);
            return new Gallery(mine, stand, ore, last, dig, mouth);
        }

        private static boolean solid(ServerLevel level, BlockPos at) {
            BlockState state = level.getBlockState(at);
            return state.isFaceSturdy(level, at, Direction.UP) && state.getFluidState().isEmpty();
        }

        /** Something that can be dug with a pick, and no water nor lava behind it. */
        private static boolean soft(ServerLevel level, BlockPos at, BlockState state) {
            float hard = state.getDestroySpeed(level, at);
            if (hard < 0 || hard > 5 || state.hasBlockEntity() || Land.made(state) || state.getBlock() instanceof FallingBlock || state.is(BlockTags.LOGS) || state.getBlock() instanceof LeavesBlock) return false;
            for (Direction d : Direction.values()) if (!level.getFluidState(at.relative(d)).isEmpty()) return false;
            return true;
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (this.since == 0) this.since = w.tickCount;
            switch (this.step) {
                case 0 -> {
                    if (w.distanceToSqr(Vec3.atBottomCenterOf(this.stand)) > 2) {
                        if (w.tickCount - this.since > 300) {
                            // in a hole without a way out: the second time there simply is one
                            if (this.mine.trapped++ == 0 && !w.unseen(level)) return this.gives();
                            this.mine.trapped = 0;
                            w.stride.stop();
                            w.snapTo(this.stand.getX() + 0.5, this.stand.getY(), this.stand.getZ() + 0.5, w.getYRot(), 0);
                            w.setDeltaMovement(Vec3.ZERO);
                            return true;
                        }
                        w.stride.go(Vec3.atBottomCenterOf(this.stand), Stride.WALK, 0);
                        return true;
                    }
                    // whatever happens to them, the mouth is closed one day
                    this.mine.g.party.litter.addAll(this.mouth);
                    w.chores.take(Chores.Task.DIG, this.dig);
                    this.step = 1;
                }
                // the chores have come to an end: is it open?
                case 1 -> {
                    int left = 0;
                    for (BlockPos p : this.dig) if (!level.getBlockState(p).isAir()) left++;
                    if (left <= 2 && level.getBlockState(this.ore).is(Tags.BlockItems.ORES.block())) {
                        // somebody who has come along to dig gets to dig
                        Outing.One one = this.offered || !this.mine.g.easy() ? null : this.mine.g.outing().digs();
                        this.offered = true;
                        if (one != null) {
                            one.clear();
                            one.base = this.ore;
                            one.blocks.addAll(vein(level, this.ore, 12));
                            this.theirs = one;
                            this.step = 5;
                            this.since = w.tickCount;
                            w.say("roam.dragon_realms.vein.yours");
                            return true;
                        }
                        w.chores.take(Chores.Task.ORE, vein(level, this.ore, 12));
                    }
                    Guide.learn(w, dragonrealms.saga.Craft.MINING, 4);
                    this.step = 2;
                }
                case 2 -> {
                    // more of it that shows now
                    List<BlockPos> more = new ArrayList<>();
                    for (BlockPos p : BlockPos.betweenClosed(this.inside.offset(-3, -2, -3), this.inside.offset(3, 3, 3))) if (level.getBlockState(p).is(Tags.BlockItems.ORES.block()) && more.isEmpty()) {
                        boolean shows = false;
                        for (Direction d : Direction.values()) shows |= level.getBlockState(p.relative(d)).isAir();
                        if (shows) more.addAll(vein(level, p.immutable(), 10));
                    }
                    if (!more.isEmpty()) w.chores.take(Chores.Task.ORE, more);
                    this.step = 3;
                    this.since = w.tickCount;
                }
                case 3 -> {
                    if (w.distanceToSqr(Vec3.atBottomCenterOf(this.stand)) > 2.2) {
                        if (w.tickCount - this.since > 400) {
                            // there is no way out: then through the air, if nobody looks
                            if (w.unseen(level)) w.snapTo(this.stand.getX() + 0.5, this.stand.getY(), this.stand.getZ() + 0.5);
                            else return this.gives();
                        }
                        w.stride.go(Vec3.atBottomCenterOf(this.stand), Stride.WALK, 0);
                        return true;
                    }
                    w.stride.stop();
                    this.step = 4;
                    this.since = w.tickCount;
                }
                default -> {
                    if (this.step == 5) {
                        // out of the way, and patience
                        Vec3 out = this.outside(level, 0);
                        if (w.distanceToSqr(out) > 2.5 && w.tickCount - this.since < 300) w.stride.go(out, Stride.WALK, 0);
                        else {
                            if (!w.stride.idle()) w.stride.stop();
                            w.act(Act.LOOK);
                        }
                        boolean inside = !level.getEntitiesOfClass(LivingEntity.class, new AABB(this.stand).minmax(new AABB(this.inside)), e -> e instanceof ServerPlayer).isEmpty();
                        // whoever is at it has the time that it takes; whoever only stands there does not keep everybody
                        int size = this.theirs == null ? 0 : this.theirs.blocks.size();
                        if (size != this.were) this.since = w.tickCount;
                        this.were = size;
                        boolean late = w.tickCount - this.since > (inside ? 1800 : 1200);
                        if ((this.theirs == null || this.theirs.blocks.isEmpty()) && !inside || late) {
                            if (late && this.theirs != null) this.theirs.clear();
                            this.theirs = null;
                            w.act(Act.IDLE);
                            this.step = late ? 1 : 2;
                        }
                        return true;
                    }
                    if (this.mouth.isEmpty()) return this.gives();
                    if (w.tickCount % 9 != 0) return true;
                    Party.Litter l = this.mouth.getFirst();
                    // somebody is still in there
                    if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(l.at()).minmax(new AABB(this.inside)).inflate(0.4), e -> e != w).isEmpty()) return w.tickCount - this.since < 500 || this.gives();
                    this.mouth.removeFirst();
                    this.mine.g.party.litter.remove(l);
                    if (level.getBlockState(l.at()).canBeReplaced()) {
                        level.setBlock(l.at(), l.was(), 3);
                        l.was().getSounds(level).placeSound().ifPresent(h -> level.playSound(null, l.at(), h.value(), SoundSource.BLOCKS, 0.8F, 0.8F));
                    }
                    w.turn(Vec3.atCenterOf(l.at()), 40);
                    w.getLookControl().setLookAt(Vec3.atCenterOf(l.at()));
                    w.act(Act.IDLE);
                    w.swingForAttack(InteractionHand.MAIN_HAND);
                }
            }
            return true;
        }

        @Override
        public Busy busy(Wanderer w) {
            return this.step == 0 ? Busy.WALK : this.step <= 2 ? Busy.DIG : this.step == 4 ? Busy.CLOSE : this.step == 5 ? Busy.WAIT : Busy.MINE;
        }

        BlockPos stand() {
            return this.stand;
        }

        /** Where the others wait, out of the way of whoever has to close it. */
        Vec3 outside(ServerLevel level, int slot) {
            Vec3 out = Vec3.atCenterOf(this.stand).subtract(Vec3.atCenterOf(this.inside)).horizontal().normalize(), at = Vec3.atBottomCenterOf(this.stand).add(out.yRot((slot % 2 == 0 ? 0.7F : -0.7F)).scale(3.5 + slot * 0.7));
            Vec3 floor = Ground.floor(level, at, 4);
            return floor == null ? Vec3.atBottomCenterOf(this.stand).add(out.scale(2)) : floor;
        }

        private boolean gives() {
            this.shut(this.mine.level);
            this.over = true;
            return false;
        }

        /** They go and nobody has time for it any more: closed at once. */
        void shut(ServerLevel level) {
            if (this.step > 0) for (Party.Litter l : this.mouth) if (level.isLoaded(l.at())) {
                if (closes(level, l)) this.mine.g.party.litter.remove(l);
            }
            this.mouth.clear();
            this.over = true;
        }
    }
}
