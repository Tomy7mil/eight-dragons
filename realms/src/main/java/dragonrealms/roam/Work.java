package dragonrealms.roam;

import dragonrealms.bond.Chores;
import dragonrealms.bond.Ground;
import dragonrealms.bond.Stride;
import dragonrealms.people.Act;
import dragonrealms.people.Busy;
import dragonrealms.realm.Job;
import dragonrealms.realm.Livelihood;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** What a party has come for, done with the hands, out in the open: finds what there is around, and gives everyone a part of it. */
abstract class Work {
    final Guide g;
    final ServerLevel level;

    Work(Guide g) {
        this.g = g;
        this.level = g.level;
    }

    /** Twice in a second. @return false when there is nothing left to do here */
    abstract boolean think();

    /** Whether it can be left as it is until tomorrow. */
    boolean pauses() {
        return true;
    }

    /** Whether this is what they have come for. */
    boolean counts(ItemStack stack) {
        return true;
    }

    void close() {
    }

    // ---- with players

    /** What a player can do here now, out of what the others would do otherwise. */
    void deal(Outing.One one, ServerPlayer player) {
    }

    /** That player does not do it after all. */
    void back(Outing.One one) {
    }

    /** In a word, for the panel: what they are at. */
    String state() {
        return this.g.party.purpose.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Whether nobody has the hands full. */
    boolean quiet() {
        return this.g.folk.stream().noneMatch(w -> w.chores.busy() || w.battle.on() || w.doing() instanceof Fell);
    }

    /** Whether players still have things to do that have been given to them. */
    boolean waits() {
        return this.g.easy() && this.g.outing().left() > 0;
    }

    /** Whoever has worked and has company gets the breath back. */
    void rest() {
        if (!this.g.easy()) return;
        for (Wanderer w : this.g.folk) if (w.idle() && w.tickCount < w.tired && dragonrealms.people.Folks.visitor(w) == null) w.begin(new Rests(w.tired - w.tickCount));
    }

    static void tire(Wanderer w, int least) {
        if (w.guide() != null && w.guide().easy()) w.tired = w.tickCount + least + w.getRandom().nextInt(least);
    }

    /** What can be done at all where nobody may touch the world. */
    static Purpose able(ServerLevel level, Purpose purpose, RandomSource dice) {
        if (Land.allowed(level) || purpose != Purpose.WOOD && purpose != Purpose.MINE && purpose != Purpose.GATHER) return purpose;
        return dice.nextInt(3) == 0 ? Purpose.EXPLORE : Purpose.HUNT;
    }

    /** Where there is more of it, as far as one can see from here; null if nobody knows. */
    @Nullable
    static BlockPos better(Guide g, Purpose purpose) {
        ServerLevel level = g.level;
        BlockPos here = g.head == null ? BlockPos.containing(g.party.at) : g.head.blockPosition();
        RandomSource dice = level.getRandom();
        if (purpose == Purpose.HUNT) {
            Animal best = null;
            List<Animal> all = level.getEntitiesOfClass(Animal.class, new net.minecraft.world.phys.AABB(here).inflate(90, 30, 90), a -> Hunt.game(a) && a.isAlive());
            for (Animal a : all) if ((best == null || a.distanceToSqr(Vec3.atCenterOf(here)) < best.distanceToSqr(Vec3.atCenterOf(here))) && all.stream().filter(o -> o.getType() == a.getType() && o.distanceToSqr(a) < 900).count() >= 3 && Land.free(level, a.blockPosition(), g.party)) best = a;
            return best == null ? null : best.blockPosition();
        }
        List<BlockPos> good = new ArrayList<>();
        java.util.Map<BlockPos, Integer> worth = new java.util.HashMap<>();
        for (int i = 0; i < 26; i++) {
            double turn = dice.nextDouble() * Math.PI * 2, far = 34 + dice.nextInt(58);
            BlockPos at = Ways.ground(level, here.getX() + Math.cos(turn) * far, here.getZ() + Math.sin(turn) * far);
            if (at == null || !level.getFluidState(at).isEmpty() || Math.abs(at.getY() - here.getY()) > 26) continue;
            int n = 1;
            if (purpose != Purpose.MINE) for (int x = -12; x <= 12; x += 3) for (int z = -12; z <= 12; z += 3) {
                BlockPos p = new BlockPos(at.getX() + x, 0, at.getZ() + z);
                if (!level.isLoaded(p)) continue;
                BlockPos top = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p);
                if (purpose == Purpose.WOOD ? level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()) > top.getY() + 1 : purpose == Purpose.GATHER && Gather.herb(level.getBlockState(top))) n++;
            }
            else n += Math.max(0, 80 - at.getY() / 4);
            if (n < (purpose == Purpose.WOOD ? 8 : purpose == Purpose.GATHER ? 4 : 1)) continue;
            good.add(at);
            worth.put(at, n);
        }
        good.sort(Comparator.comparingInt(p -> -worth.get(p)));
        for (int i = 0; i < Math.min(5, good.size()); i++) if (purpose == Purpose.EXPLORE || purpose == Purpose.DELVE || Land.free(level, good.get(i), g.party)) return good.get(i);
        return null;
    }

    /** What they have in the hands now, and what will count in a moment. */
    int coming() {
        return 0;
    }

    /** Nobody goes home while a player is still at what has been given to them. */
    boolean enough() {
        return this.g.party.tally(Party.Tally.GOT) >= this.g.party.need && !(this.waits() && !this.g.outing().idle());
    }

    /** Nothing here: some steps further on, a few times. @return false if they give it up */
    boolean elsewhere() {
        if (this.g.moves++ >= (this.g.easy() ? 5 : 3)) return false;
        this.close();
        this.g.stop();
        BlockPos better = better(this.g, this.g.party.purpose);
        if (this.g.easy() && this.g.head != null) dragonrealms.people.Said.tell(this.g.head, Speech.any(this.g.head, Land.free(this.level, this.g.head.blockPosition(), this.g.party) ? "elsewhere" : "elsewhere.owned"));
        this.g.party.site = better != null ? better : this.g.onward(44);
        this.g.party.stage(Party.Stage.GO, this.level.getGameTime());
        this.g.work = null;
        return true;
    }

    // ---- which

    static int need(Purpose purpose, int many) {
        return switch (purpose) {
            case WOOD -> 14 + 8 * many;
            case MINE -> 7 + 4 * many;
            case HUNT -> 5 + 3 * many;
            case GATHER -> 8 + 4 * many;
            case DELVE, EXPLORE -> 3;
            default -> 1;
        };
    }

    /** What the people of a place go out for: mostly for what they live from. */
    static Purpose fits(Realm home, RandomSource dice) {
        Purpose main = switch (Livelihood.of(home)) {
            case FARMING, HOLY, ARCANE -> Purpose.GATHER;
            case HERDING, HUNTING -> Purpose.HUNT;
            case LUMBER, CRAFT -> Purpose.WOOD;
            case MINING -> Purpose.MINE;
            case TRADE -> Purpose.EXPLORE;
            case ARMS -> Purpose.DELVE;
        };
        return dice.nextInt(5) < 2 ? main : Purpose.values()[dice.nextInt(6)];
    }

    /** What adventurers feel like, by what they are. */
    static Purpose calls(ServerLevel level, Party p, RandomSource dice) {
        Job job = p.folk.get(dice.nextInt(p.folk.size())).guise.job();
        if (dice.nextInt(4) == 0) return Purpose.values()[dice.nextInt(6)];
        return switch (job) {
            case MINER, SMITH -> Purpose.MINE;
            case HUNTER, TAMER -> Purpose.HUNT;
            case GUARD, KNIGHT -> dice.nextBoolean() ? Purpose.DELVE : Purpose.HUNT;
            case MAGE, PRIEST -> dice.nextBoolean() ? Purpose.GATHER : Purpose.DELVE;
            case FARMER, COOK -> dice.nextBoolean() ? Purpose.GATHER : Purpose.WOOD;
            default -> Purpose.EXPLORE;
        };
    }

    static Work of(Guide g) {
        return switch (g.party.purpose) {
            case WOOD -> new Wood(g);
            case MINE -> new Mine(g);
            case HUNT -> new Hunt(g);
            case GATHER -> new Gather(g);
            default -> new Look(g);
        };
    }

    // ---- trees

    static final class Wood extends Work {
        private static final int WIDE = 27;
        private final BlockPos centre;
        private int looked;
        private final List<BlockPos> trees = new ArrayList<>();
        private int bad;
        private boolean first = true;

        Wood(Guide g) {
            super(g);
            this.centre = g.head.blockPosition();
        }

        @Override
        boolean counts(ItemStack stack) {
            return stack.is(net.minecraft.tags.ItemTags.LOGS);
        }

        /** Lets the eye go over the tops of the trees: leaves that grew by themselves, and a trunk under them. */
        private boolean look() {
            int side = WIDE * 2 + 1, all = side * side;
            for (int n = 0; n < 750 && this.looked < all; n++, this.looked++) {
                int x = this.centre.getX() + this.looked % side - WIDE, z = this.centre.getZ() + this.looked / side - WIDE;
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, 0, z);
                if (!this.level.isLoaded(p)) continue;
                p.setY(this.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1);
                BlockState top = this.level.getBlockState(p);
                if (!top.is(BlockTags.LOGS)) continue;
                while (this.level.getBlockState(p).is(BlockTags.LOGS)) p.move(0, -1, 0);
                // the foot of the trunk stands on earth
                if (!Ground.earth(this.level.getBlockState(p)) || Math.abs(p.getY() - this.centre.getY()) > 12) continue;
                this.trees.add(p.above().immutable());
            }
            return this.looked >= all;
        }

        @Override
        boolean think() {
            if (!this.look()) return true;
            if (this.first && !Land.free(this.level, this.centre, this.g.party) && !Land.free(this.level, this.centre.offset(14, 0, 14), this.g.party)) return this.elsewhere();
            this.first = false;
            boolean busy = this.g.folk.stream().anyMatch(w -> w.doing() instanceof Fell || w.chores.busy());
            if (this.enough()) return busy;
            this.rest();
            if (this.g.easy()) {
                this.g.outing().deal(this);
                // the rest of it is for the players
                if (this.g.outing().spares() && this.g.outing().left() > 0) {
                    if (this.trees.isEmpty() && !busy && this.g.outing().idle()) return this.elsewhere();
                    return true;
                }
            }
            if (this.trees.isEmpty()) return busy || this.waits() && !this.g.outing().idle() || this.elsewhere();
            int workers = 0, able = this.g.standing();
            for (Wanderer w : this.g.folk) if (w.doing() instanceof Fell) workers++;
            // one keeps the eyes open
            int most = able >= 3 ? able - 1 : able;
            for (int i = 0; i < 2 && workers < most && !this.trees.isEmpty(); i++) {
                BlockPos from = this.g.head.blockPosition();
                this.trees.sort(Comparator.comparingDouble(t -> t.distSqr(from)));
                BlockPos base = this.trees.removeFirst();
                List<BlockPos> logs = tree(this.level, base);
                if (logs.isEmpty() || !Land.allowed(this.level) || !Land.free(this.level, base, this.g.party)) {
                    if (++this.bad > 14) return busy || this.elsewhere();
                    continue;
                }
                Wanderer w = this.g.free(Vec3.atCenterOf(base));
                if (w == null) {
                    this.trees.addFirst(base);
                    break;
                }
                w.begin(new Fell(base, logs));
                workers++;
            }
            return true;
        }

        @Override
        void deal(Outing.One one, ServerPlayer player) {
            this.trees.sort(Comparator.comparingDouble(t -> t.distToCenterSqr(player.position())));
            for (int i = 0; i < Math.min(3, this.trees.size()); i++) {
                BlockPos base = this.trees.get(i);
                if (base.distToCenterSqr(player.position()) > 30 * 30) return;
                List<BlockPos> logs = tree(this.level, base);
                if (logs.isEmpty() || !Land.allowed(this.level) || !Land.free(this.level, base, this.g.party)) continue;
                this.trees.remove(i);
                one.base = base;
                for (BlockPos at : logs) (at.getY() <= base.getY() + 4 ? one.blocks : one.top).add(at);
                return;
            }
        }

        @Override
        void back(Outing.One one) {
            if (one.base != null && !one.begun) this.trees.add(one.base);
        }

        @Override
        int coming() {
            int n = 0;
            for (Wanderer w : this.g.folk) if (w.doing() instanceof Fell f) n += f.logs.size();
            return n;
        }

        @Override
        String state() {
            return this.looked < (WIDE * 2 + 1) * (WIDE * 2 + 1) || this.quiet() && !this.enough() && this.trees.isEmpty() ? "wood.look" : this.quiet() && this.waits() ? "wood.yours" : "wood";
        }

        /** All the wood of one tree, from the foot up; nothing if it is too big, or if nobody can say that it grew by itself. */
        private static List<BlockPos> tree(ServerLevel level, BlockPos base) {
            Block kind = level.getBlockState(base).getBlock();
            if (!level.getBlockState(base).is(BlockTags.LOGS)) return List.of();
            java.util.Set<BlockPos> seen = new java.util.HashSet<>(List.of(base));
            java.util.ArrayDeque<BlockPos> next = new java.util.ArrayDeque<>(List.of(base));
            List<BlockPos> logs = new ArrayList<>();
            int leaves = 0;
            while (!next.isEmpty()) {
                BlockPos at = next.poll();
                logs.add(at);
                if (logs.size() > 34 || at.getY() - base.getY() > 13 || Math.abs(at.getX() - base.getX()) > 6 || Math.abs(at.getZ() - base.getZ()) > 6) return List.of();
                for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                    BlockState state = level.getBlockState(p);
                    if (state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock && !state.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT)) leaves++;
                    if (state.is(kind) && seen.add(p.immutable())) next.add(p.immutable());
                }
            }
            if (leaves < 8) return List.of();
            logs.sort(Comparator.comparingInt(BlockPos::getY));
            return logs;
        }
    }

    /** One tree: the axe as far as one reaches, the rest comes down by itself, and a young one goes where the old one stood. */
    static final class Fell implements Doing {
        private final BlockPos base;
        private final List<BlockPos> logs, feet = new ArrayList<>();
        private List<BlockPos> leaves;
        private final int all;
        private boolean begun, planted;
        private Block kind = Blocks.OAK_LOG;
        private int since;

        Fell(BlockPos base, List<BlockPos> logs) {
            this.base = base;
            this.logs = new ArrayList<>(logs);
            this.all = logs.size();
            for (BlockPos p : logs) if (p.getY() == base.getY()) this.feet.add(p);
        }

        @Override
        public boolean fragile() {
            return false;
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (!this.begun) {
                this.begun = true;
                this.kind = level.getBlockState(this.base).getBlock();
                w.chores.take(Chores.Task.WOOD, this.logs);
                if (w.getRandom().nextInt(3) == 0) w.say("roam.dragon_realms.fell");
                return true;
            }
            this.logs.removeIf(p -> !level.getBlockState(p).is(BlockTags.LOGS));
            if (this.leaves == null) {
                // nobody has got at it at all: let it stand
                if (this.logs.size() == this.all) return false;
                if (!this.logs.isEmpty()) {
                    if (w.tickCount % 3 != 0) return true;
                    BlockPos p = this.logs.removeFirst();
                    for (ItemStack drop : Block.getDrops(level.getBlockState(p), level, p, null, w, w.getMainHandItem())) {
                        w.gained(Chores.Task.WOOD, drop);
                        w.chores.keep(drop);
                    }
                    level.destroyBlock(p, false, w);
                    return true;
                }
                this.leaves = new ArrayList<>();
                for (BlockPos p : BlockPos.betweenClosed(this.base.offset(-5, 1, -5), this.base.offset(5, 13, 5))) if (level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) this.leaves.add(p.immutable());
                java.util.Collections.shuffle(this.leaves);
                this.since = w.tickCount;
                Guide.learn(w, dragonrealms.saga.Craft.WOOD, 3);
            }
            if (!this.feet.isEmpty()) {
                BlockPos p = this.feet.getFirst();
                if (Vec3.atCenterOf(p).distanceToSqr(w.position()) > 9 && w.tickCount - this.since < 120) {
                    w.stride.go(Vec3.atBottomCenterOf(p), Stride.WALK, 1);
                    return true;
                }
                w.stride.stop();
                if (w.tickCount % 12 != 0) return true;
                this.feet.removeFirst();
                BlockState young = sapling(this.kind);
                if (young != null && level.getBlockState(p).canBeReplaced() && young.canSurvive(level, p) && level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(p).deflate(0.2)).isEmpty()) {
                    level.setBlock(p, young, 3);
                    level.playSound(null, p, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.7F, 0.9F);
                    w.swingForAttack(InteractionHand.MAIN_HAND);
                    w.act(Act.PICK_UP);
                }
                return true;
            }
            w.act(Act.IDLE);
            this.planted = true;
            // the leaves do not hang in the air for long
            for (int i = 0; i < 2 && !this.leaves.isEmpty(); i++) {
                BlockPos p = this.leaves.removeLast();
                BlockState state = level.getBlockState(p);
                if (state.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock && level.isLoaded(p)) state.randomTick(level, p, level.getRandom());
            }
            return !this.leaves.isEmpty() && w.tickCount - this.since < 160;
        }

        @Override
        public Busy busy(Wanderer w) {
            return this.leaves == null ? Busy.FELL : this.planted ? Busy.REST : Busy.PLANT;
        }

        @Override
        public void end(Wanderer w) {
            tire(w, 140);
        }

        @Nullable
        static BlockState sapling(Block log) {
            var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(log);
            for (String end : new String[]{"_sapling", "_propagule"}) {
                var found = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id.withPath(id.getPath().replace("_log", end).replace("_wood", end)));
                if (found.isPresent() && found.get().value() != log) return found.get().value().defaultBlockState();
            }
            return null;
        }
    }

    // ---- meat

    /** What lies there because one of the party has killed it: nobody else's. */
    static void fetch(Guide g, List<ItemEntity> prizes) {
        prizes.removeIf(e -> e.isRemoved() || !e.isAlive());
        if (prizes.isEmpty()) return;
        ItemEntity e = prizes.getFirst();
        if (g.folk.stream().anyMatch(w -> w.doing() instanceof Fetch f && f.what == e)) return;
        Wanderer w = g.free(e.position());
        if (w == null || w.chores.full()) return;
        prizes.removeFirst();
        prizes.addLast(e);
        w.begin(new Fetch(e, prizes));
    }

    private record Fetch(ItemEntity what, List<ItemEntity> all) implements Doing {
        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (this.what.isRemoved()) return false;
            if (this.what.distanceToSqr(w) > 2.4) {
                if (w.tickCount % 160 == 0 || w.distanceToSqr(this.what) > 40 * 40) {
                    this.all.remove(this.what);
                    return false;
                }
                w.stride.go(this.what.position(), Stride.WALK * 1.15, 0);
                return true;
            }
            ItemStack stack = this.what.getItem();
            w.take(this.what, stack.getCount());
            w.gained(Chores.Task.LOOT, stack.copy());
            if (!Kit.better(w, stack.copy())) w.chores.keep(stack.copy());
            this.what.discard();
            this.all.remove(this.what);
            return false;
        }

        @Override
        public Busy busy(Wanderer w) {
            return Busy.FETCH;
        }
    }

    static final class Hunt extends Work {
        private int none;

        /** a chase: after what, since when, and how well it was then */
        private record Chase(int prey, int since, float health) {
        }

        private final java.util.Map<Wanderer, Chase> chases = new java.util.HashMap<>();
        /** those that nobody gets at: down a hole, up a cliff, across the water */
        private final java.util.Set<Integer> lost = new java.util.HashSet<>();

        /** Whoever has been after the same one for half a minute without so much as a scratch lets it go. */
        private void giveUp() {
            for (Wanderer w : this.g.folk) {
                if (!(w.battle.target() instanceof Animal a) || a.getTarget() != null) {
                    this.chases.remove(w);
                    continue;
                }
                Chase now = this.chases.get(w);
                if (now == null || now.prey != a.getId() || a.getHealth() < now.health) this.chases.put(w, new Chase(a.getId(), w.tickCount, a.getHealth()));
                else if (w.tickCount - now.since > 600) {
                    this.lost.add(a.getId());
                    this.chases.remove(w);
                    w.battle.stop();
                }
            }
        }

        Hunt(Guide g) {
            super(g);
        }

        @Override
        boolean counts(ItemStack stack) {
            return meat(stack);
        }

        @Override
        void deal(Outing.One one, ServerPlayer player) {
            Animal prey = this.prey(player, 40);
            if (prey != null) one.prey = prey.getId();
        }

        @Override
        String state() {
            return this.g.folk.stream().anyMatch(w -> w.battle.on()) || !this.g.prizes.isEmpty() ? "hunt" : this.quiet() && this.waits() && !this.g.outing().idle() ? "hunt.yours" : "hunt.look";
        }

        /** The closest one that can be spared, and that nobody else is after. */
        @Nullable
        private Animal prey(net.minecraft.world.entity.LivingEntity from, double range) {
            List<Animal> around = this.level.getEntitiesOfClass(Animal.class, from.getBoundingBox().inflate(range, 12, range), a -> game(a) && a.isAlive());
            Animal prey = null;
            for (Animal a : around) {
                // never the last ones of a kind
                if (this.lost.contains(a.getId()) || around.stream().filter(o -> o.getType() == a.getType()).count() < 3 || this.g.easy() && this.g.outing().taken(a.getId()) || this.g.folk.stream().anyMatch(w -> w.battle.target() == a)) continue;
                if (prey == null || a.distanceToSqr(from) < prey.distanceToSqr(from)) prey = a;
            }
            return prey == null || !Land.free(this.level, prey.blockPosition(), this.g.party) ? null : prey;
        }

        static boolean meat(ItemStack stack) {
            return stack.has(net.minecraft.core.component.DataComponents.FOOD) || stack.is(Items.LEATHER) || stack.is(Items.FEATHER) || stack.is(Items.RABBIT_HIDE);
        }

        @Override
        boolean think() {
            if (this.enough()) return !this.g.prizes.isEmpty() && this.none++ < 40;
            if (!this.g.prizes.isEmpty()) return true;
            this.giveUp();
            this.rest();
            if (this.g.easy()) {
                this.g.outing().deal(this);
                if (this.g.outing().spares() && this.g.outing().left() > 0) {
                    if (this.g.outing().idle() && this.none++ > 8) return this.elsewhere();
                    return true;
                }
            }
            Animal prey = this.prey(this.g.head, 34);
            if (prey == null) {
                if (this.waits() && !this.g.outing().idle() || this.none++ < 6) return true;
                return this.elsewhere();
            }
            this.none = 0;
            Wanderer w = this.g.free(prey.position());
            if (w == null) return true;
            w.battle.order(prey);
            Wanderer other = this.g.folk.size() > 2 ? this.g.free(prey.position()) : null;
            if (other != null && other != w) other.battle.order(prey);
            tire(w, 140);
            if (w.getRandom().nextInt(3) == 0) w.say("roam.dragon_realms.hunt");
            return true;
        }

        /** Wild, grown and of nobody. */
        static boolean game(Animal a) {
            if (a.isBaby() || a.hasCustomName() || a.isLeashed() || a.isPassenger() || a.isVehicle() || a instanceof OwnableEntity) return false;
            var type = a.getType();
            return type == net.minecraft.world.entity.EntityTypes.COW || type == net.minecraft.world.entity.EntityTypes.PIG || type == net.minecraft.world.entity.EntityTypes.SHEEP || type == net.minecraft.world.entity.EntityTypes.CHICKEN || type == net.minecraft.world.entity.EntityTypes.RABBIT;
        }
    }

    // ---- herbs, fruit and fish

    static final class Gather extends Work {
        private static final int WIDE = 20;
        private final BlockPos centre;
        private int looked;
        private final List<BlockPos> plants = new ArrayList<>();
        @Nullable
        private Shore shore;
        private boolean fished;

        Gather(Guide g) {
            super(g);
            this.centre = g.head.blockPosition();
        }

        @Override
        void deal(Outing.One one, ServerPlayer player) {
            this.plants.sort(Comparator.comparingDouble(t -> t.distToCenterSqr(player.position())));
            for (int plain = 0; plain < 2 && one.blocks.isEmpty(); plain++) for (int i = 0; i < this.plants.size() && one.blocks.size() < 3; i++) {
                BlockPos at = this.plants.get(i);
                BlockState state = this.level.getBlockState(at);
                if (at.distToCenterSqr(player.position()) > 26 * 26) break;
                // flowers and mushrooms first, then grass; thorns are for the others
                if (!herb(state) || plain == 0 && (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN)) || state.is(Blocks.SWEET_BERRY_BUSH) || !Land.allowed(this.level) || !Land.free(this.level, at, this.g.party)) continue;
                if (one.base == null) one.base = at;
                one.blocks.add(at);
                this.plants.remove(i--);
            }
        }

        @Override
        void back(Outing.One one) {
            this.plants.addAll(one.blocks);
        }

        @Override
        String state() {
            return this.looked < (WIDE * 2 + 1) * (WIDE * 2 + 1) || this.plants.isEmpty() && this.g.folk.stream().noneMatch(w -> w.doing() instanceof Pick) ? "gather.look" : "gather";
        }

        static boolean herb(BlockState state) {
            return state.is(BlockTags.SMALL_FLOWERS) || state.is(Blocks.BROWN_MUSHROOM) || state.is(Blocks.RED_MUSHROOM) || state.is(Blocks.SWEET_BERRY_BUSH) && state.getValue(SweetBerryBushBlock.AGE) >= 2 || state.is(Blocks.PUMPKIN) || state.is(Blocks.MELON) || state.is(Blocks.FERN) || state.is(Blocks.SHORT_GRASS) && state.hashCode() % 2 == 0;
        }

        private boolean look() {
            int side = WIDE * 2 + 1, all = side * side;
            for (int n = 0; n < 600 && this.looked < all; n++, this.looked++) {
                int x = this.centre.getX() + this.looked % side - WIDE, z = this.centre.getZ() + this.looked / side - WIDE;
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, 0, z);
                if (!this.level.isLoaded(p)) continue;
                p.setY(this.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
                if (Math.abs(p.getY() - this.centre.getY()) > 9) continue;
                BlockState state = this.level.getBlockState(p);
                if (herb(state) && (!state.is(Blocks.SHORT_GRASS) && !state.is(Blocks.FERN) || (x * 7 + z * 13) % 5 == 0)) this.plants.add(p.immutable());
                else if (this.shore == null && (x + z) % 3 == 0 && state.isAir() && this.level.getFluidState(p.below()).is(FluidTags.WATER)) this.shore = Shore.at(this.level, p.below());
                else if (herb(this.level.getBlockState(p.below())) && !this.level.getBlockState(p.below()).is(BlockTags.SMALL_FLOWERS)) this.plants.add(p.below().immutable());
            }
            return this.looked >= all;
        }

        @Override
        boolean think() {
            if (!this.look()) return true;
            boolean busy = this.g.folk.stream().anyMatch(w -> w.doing() != null && !(w.doing() instanceof Rests) || w.chores.busy());
            if (this.enough()) return busy;
            this.rest();
            if (this.g.easy()) {
                this.g.outing().deal(this);
                if (this.g.outing().spares() && this.g.outing().left() > 0) {
                    if (this.g.outing().idle() && !busy) return this.elsewhere();
                    return true;
                }
            }
            if (this.shore != null && !this.fished && this.g.folk.size() > 1) {
                Wanderer w = this.g.free(Vec3.atCenterOf(this.shore.stand));
                if (w != null) {
                    this.fished = true;
                    w.begin(new Fish(this.shore));
                }
            }
            if (this.plants.isEmpty()) return busy || this.waits() && !this.g.outing().idle() || this.shore != null && !this.fished || this.elsewhere();
            for (int i = 0; i < 2 && !this.plants.isEmpty(); i++) {
                BlockPos from = this.g.head.blockPosition();
                this.plants.sort(Comparator.comparingDouble(t -> t.distSqr(from)));
                BlockPos at = this.plants.removeFirst();
                if (!Land.allowed(this.level) || !Land.free(this.level, at, this.g.party)) {
                    this.plants.removeIf(p -> p.distSqr(at) < 36);
                    continue;
                }
                Wanderer w = this.g.free(Vec3.atCenterOf(at));
                if (w == null) {
                    this.plants.addFirst(at);
                    break;
                }
                w.begin(new Pick(at));
            }
            return true;
        }
    }

    /** One plant: bends down and takes it; berries leave the bush where it is. */
    private static final class Pick implements Doing {
        private final BlockPos at;
        private int since, there;

        Pick(BlockPos at) {
            this.at = at;
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (this.since == 0) this.since = w.tickCount;
            BlockState state = level.getBlockState(this.at);
            if (!Gather.herb(state) || w.tickCount - this.since > 300) return false;
            if (this.there == 0) {
                if (Vec3.atCenterOf(this.at).distanceToSqr(w.position()) > 4) {
                    w.stride.go(Vec3.atBottomCenterOf(this.at), Stride.WALK, 1);
                    return true;
                }
                w.stride.stop();
                this.there = w.tickCount;
                w.act(Act.PICK_UP);
            }
            w.turn(Vec3.atCenterOf(this.at), 30);
            int t = w.tickCount - this.there;
            if (t < 16) return true;
            if (t == 16) {
                if (state.is(Blocks.SWEET_BERRY_BUSH)) {
                    ItemStack berries = new ItemStack(Items.SWEET_BERRIES, 2 + w.getRandom().nextInt(2));
                    w.gained(Chores.Task.CROPS, berries);
                    w.chores.keep(berries);
                    level.setBlock(this.at, state.setValue(SweetBerryBushBlock.AGE, 1), 2);
                    level.playSound(null, this.at, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, 0.9F);
                } else {
                    List<ItemStack> drops = Block.getDrops(state, level, this.at, null, w, ItemStack.EMPTY);
                    if (drops.isEmpty()) w.gained(Chores.Task.CROPS, new ItemStack(Items.SHORT_GRASS));
                    for (ItemStack drop : drops) {
                        w.gained(Chores.Task.CROPS, drop);
                        w.chores.keep(drop);
                    }
                    level.destroyBlock(this.at, false, w);
                }
            }
            return t < 26;
        }

        @Override
        public Busy busy(Wanderer w) {
            return Busy.PICK;
        }

        @Override
        public void end(Wanderer who) {
            if (this.there > 0) tire(who, 55);
            who.act(Act.IDLE);
        }
    }

    /** Dry ground beside enough water. */
    record Shore(BlockPos stand, BlockPos water) {
        @Nullable
        static Shore at(ServerLevel level, BlockPos water) {
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos stand = water.relative(d).above();
                if (!Ground.stands(level, stand)) continue;
                int wet = 0;
                for (int i = 0; i < 5; i++) for (int s = -1; s <= 1; s++) if (level.getFluidState(water.relative(d.getOpposite(), i).relative(d.getClockWise(), s)).is(FluidTags.WATER)) wet++;
                if (wet >= 11) return new Shore(stand, water.relative(d.getOpposite(), 3));
            }
            return null;
        }
    }

    /** A line in the water, and patience. */
    private static final class Fish implements Doing {
        private final Shore shore;
        private final Ways.Goes way;
        private int since, bites, caught;
        private boolean there;

        Fish(Shore shore) {
            this.shore = shore;
            this.way = new Ways.Goes(Vec3.atBottomCenterOf(shore.stand), 0.9, Stride.WALK);
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (!this.there) {
                if (this.way.tick(level, w)) return true;
                if (!this.way.there) return false;
                this.there = true;
                this.since = w.tickCount;
                this.bites = w.tickCount + 120 + w.getRandom().nextInt(200);
                w.prop = new ItemStack(Items.FISHING_ROD);
                w.dress();
                w.swingForAttack(InteractionHand.MAIN_HAND);
                w.playSound(SoundEvents.FISHING_BOBBER_THROW, 0.5F, 0.6F);
            }
            Vec3 bob = Vec3.atCenterOf(this.shore.water).add(0, 0.42, 0);
            w.turn(bob, 15);
            w.getLookControl().setLookAt(bob);
            int left = this.bites - w.tickCount;
            if (w.tickCount % 12 == 0) level.sendParticles(ParticleTypes.BUBBLE, bob.x, bob.y, bob.z, 1, 0.05, 0, 0.05, 0);
            if (left < 40 && left > 0 && w.tickCount % 3 == 0) level.sendParticles(ParticleTypes.FISHING, bob.x + Math.cos(left) * left * 0.05, bob.y, bob.z + Math.sin(left) * left * 0.05, 1, 0, 0, 0, 0);
            if (left > 0) return true;
            level.sendParticles(ParticleTypes.SPLASH, bob.x, bob.y, bob.z, 14, 0.2, 0.1, 0.2, 0.1);
            level.playSound(null, this.shore.water, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.4F, 1);
            w.swingForAttack(InteractionHand.MAIN_HAND);
            ItemStack fish = new ItemStack(w.getRandom().nextInt(4) == 0 ? Items.SALMON : Items.COD);
            w.gained(Chores.Task.CROPS, fish);
            w.chores.keep(fish);
            this.bites = w.tickCount + 160 + w.getRandom().nextInt(220);
            if (w.getRandom().nextInt(3) == 0) w.say("roam.dragon_realms.fish");
            return ++this.caught < 5 && w.tickCount - this.since < 1800;
        }

        @Override
        public Busy busy(Wanderer w) {
            return this.there ? Busy.FISH : Busy.WALK;
        }

        @Override
        public void end(Wanderer who) {
            who.prop = null;
            who.dress();
            who.act(Act.IDLE);
        }
    }

    // ---- to see what there is

    static final class Look extends Work {
        private final List<BlockPos> points = new ArrayList<>();
        private boolean ruins;
        private Ways.@Nullable March way;
        private int stands;

        Look(Guide g) {
            super(g);
            if (g.party.purpose == Purpose.DELVE) this.ruin();
            double turn = this.level.getRandom().nextDouble() * Math.PI * 2;
            BlockPos here = g.head.blockPosition();
            while (this.points.size() < g.party.need - g.party.tally(Party.Tally.GOT) - (g.easy() ? g.outing().left() : 0)) {
                turn += 1.4 + this.level.getRandom().nextDouble();
                double far = 26 + this.level.getRandom().nextInt(26);
                BlockPos at = null;
                // the highest of some places: from there one sees more
                for (int i = 0; i < 5; i++) {
                    BlockPos p = Ways.ground(this.level, here.getX() + Math.cos(turn + i * 0.2) * far, here.getZ() + Math.sin(turn + i * 0.2) * far);
                    if (p != null && (at == null || p.getY() > at.getY())) at = p;
                }
                this.points.add(at == null ? here : at);
            }
        }

        /** Somewhere high for the eyes of a player: from there one sees what the others do not. */
        @Override
        void deal(Outing.One one, ServerPlayer player) {
            if (this.stands == 0 && !this.points.isEmpty()) return;
            BlockPos best = null;
            for (int i = 0; i < 12; i++) {
                double turn = this.level.getRandom().nextDouble() * Math.PI * 2, far = 9 + this.level.getRandom().nextInt(10);
                BlockPos at = Ways.ground(this.level, this.g.head.getX() + Math.cos(turn) * far, this.g.head.getZ() + Math.sin(turn) * far);
                if (at == null || !this.level.getFluidState(at).isEmpty() || Math.abs(at.getY() - this.g.head.getY()) > 11 || at.distToCenterSqr(player.position()) < 25) continue;
                if (best == null || at.getY() > best.getY()) best = at;
            }
            one.spot = best;
        }

        @Override
        String state() {
            return this.g.party.purpose == Purpose.DELVE ? this.stands > 0 ? "delve" : "delve.look" : this.stands > 0 ? "explore" : "explore.look";
        }

        /** What is left of others, if there is anything close by: only to look at it. */
        private void ruin() {
            BlockPos here = this.g.head.blockPosition();
            for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
                LevelChunk chunk = this.level.getChunkSource().getChunkNow((here.getX() >> 4) + x, (here.getZ() >> 4) + z);
                if (chunk == null) continue;
                for (StructureStart start : chunk.getAllStarts().values()) {
                    if (start.getPieces().isEmpty() || this.points.size() >= 2) continue;
                    BlockPos middle = start.getBoundingBox().getCenter();
                    if (dragonrealms.realm.Realms.of(this.level).at(Vec3.atCenterOf(middle)) != null) continue;
                    var box = start.getBoundingBox();
                    // in front of it, not on the roof
                    BlockPos at = Ways.ground(this.level, middle.getX() + (box.getXSpan() / 2 + 3) * Integer.signum(here.getX() - middle.getX()), middle.getZ());
                    if (at == null) continue;
                    this.points.add(at);
                    this.ruins = true;
                }
            }
        }

        @Override
        boolean think() {
            if (this.enough()) return false;
            if (this.g.easy()) this.g.outing().deal(this);
            if (this.points.isEmpty()) return this.waits();
            Wanderer head = this.g.head;
            BlockPos to = this.points.getFirst();
            if (this.stands == 0) {
                if (this.way == null || head.doing() != this.way) {
                    if (this.way != null && (this.way.lost || Ways.flat(head.position(), to) <= 5)) {
                        this.stands = 1;
                        this.way = null;
                        for (Wanderer w : this.g.folk) if (w.idle()) w.begin(new Stands(w == head && this.g.party.purpose == Purpose.EXPLORE ? Act.WRITE : Act.LOOK, 90 + w.getRandom().nextInt(40)));
                        this.g.speak(this.ruins && this.points.size() > 1 ? "ruin" : "view");
                        return true;
                    }
                    if (!this.g.together() || !head.idle()) return true;
                    this.way = new Ways.March(to, Ways.EASY, 4);
                    head.begin(this.way);
                }
                return true;
            }
            // who has company looks longer
            if (this.stands++ < (this.g.easy() ? 60 : 14)) {
                if (this.g.easy() && this.stands < 56) for (Wanderer w : this.g.folk) if (w.idle()) w.begin(new Stands(w.getRandom().nextBoolean() ? Act.LOOK : Act.POINT, 70));
                return true;
            }
            this.stands = 0;
            this.points.removeFirst();
            this.g.party.count(Party.Tally.GOT, 1);
            for (Wanderer w : this.g.folk) Guide.learn(w, dragonrealms.saga.Craft.ROAD, 5);
            if (this.level.getRandom().nextInt(3) == 0) this.g.party.load(find(this.level.getRandom(), this.g.party.purpose));
            return true;
        }
    }

    /** What one finds on the way if one looks. */
    static ItemStack find(RandomSource dice, Purpose purpose) {
        return dragonheroes.Growth.thing(switch (dice.nextInt(purpose == Purpose.DELVE ? 9 : 6)) {
            case 0 -> "gold_nugget*7";
            case 1 -> "bone*4";
            case 2 -> "arrow*9";
            case 3 -> "string*4";
            case 4 -> "amethyst_shard*3";
            case 5 -> "emerald*2";
            case 6 -> "iron_ingot*4";
            case 7 -> "dragon_dungeons:dungeon_shard|gold_ingot*2";
            default -> "lapis_lazuli*6";
        });
    }

    /** Stands there for a while and does something with the arms. */
    record Stands(Act act, int[] left) implements Doing {
        Stands(Act act, int ticks) {
            this(act, new int[]{ticks});
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (!w.stride.idle()) w.stride.stop();
            w.act(this.act);
            if (this.left[0] % 30 == 0) w.setYRot(w.getYRot() + (w.getRandom().nextFloat() - 0.5F) * 80);
            return --this.left[0] > 0;
        }

        @Override
        public Busy busy(Wanderer w) {
            return switch (this.act) {
                case LOOK, WRITE, POINT -> Busy.LOOK;
                case GUARD -> Busy.WATCH;
                case WAVE, TALK -> Busy.TALK;
                default -> Busy.NOTHING;
            };
        }

        @Override
        public void end(Wanderer who) {
            who.act(Act.IDLE);
        }
    }

    /** Wipes the forehead, looks around, says something to whoever stands close. */
    static final class Rests implements Doing {
        private int left;
        private Act act = Act.IDLE;

        Rests(int ticks) {
            this.left = ticks;
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (!w.stride.idle()) w.stride.stop();
            if (this.left % 60 == 0 || this.act == Act.IDLE) {
                this.act = new Act[]{Act.LOOK, Act.TALK, Act.LISTEN, Act.LAUGH, Act.LOOK}[w.getRandom().nextInt(5)];
                Wanderer other = null;
                if (w.guide() != null) for (Wanderer o : w.guide().folk) if (o != w && o.distanceToSqr(w) < 36) other = o;
                net.minecraft.world.entity.LivingEntity to = other;
                if (to == null) for (ServerPlayer player : level.players()) if (player.distanceToSqr(w) < 49) to = player;
                if (to == null) this.act = Act.LOOK;
                else {
                    w.getLookControl().setLookAt(to, 30, 30);
                    w.setYRot(w.yawTo(to.position()));
                }
            }
            w.act(this.act);
            return --this.left > 0;
        }

        @Override
        public Busy busy(Wanderer w) {
            return Busy.REST;
        }

        @Override
        public void end(Wanderer who) {
            who.act(Act.IDLE);
        }
    }

    /** Earth and stones: nothing that one goes out for. */
    static boolean junk(ItemStack stack) {
        if (stack.is(Items.FLINT)) return true;
        if (!(stack.getItem() instanceof BlockItem item)) return false;
        BlockState state = item.getBlock().defaultBlockState();
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || Ground.earth(state) || state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL) || state.is(BlockTags.TERRACOTTA) || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().startsWith("cobble") || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().endsWith("sandstone");
    }
}
