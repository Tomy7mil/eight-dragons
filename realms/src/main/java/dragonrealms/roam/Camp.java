package dragonrealms.roam;

import dragonrealms.bond.Ground;
import dragonrealms.bond.Stride;
import dragonrealms.people.Act;
import dragonrealms.people.Busy;
import dragonrealms.people.Folks;
import dragonrealms.saga.Craft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A night out in the open: a fire, a tent and beds of straw; supper and stories, one who keeps watch, and in the morning nothing is left of it. */
final class Camp {
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private enum Phase {FIND, BUILD, EVENING, NIGHT, STRIKE}

    private final Guide g;
    private final ServerLevel level;
    private Phase phase = Phase.FIND;
    private int tries, stories = 60, since;
    /** the middle of it, and nothing of all this if there is no room or no leave for it */
    private BlockPos middle;
    private boolean bare;
    private final List<List<Party.Litter>> todo = new ArrayList<>();
    /** where the heads lie, and where one can sit */
    private final List<BlockPos> beds = new ArrayList<>(), seats = new ArrayList<>();
    private final Map<Wanderer, BlockPos> own = new HashMap<>();
    /** beds of the players who go along */
    private final Map<java.util.UUID, BlockPos> guests = new HashMap<>();
    /** they want to stay here although the sun is still up */
    boolean asked;

    Camp(Guide g) {
        this.g = g;
        this.level = g.level;
        this.middle = g.head == null ? BlockPos.containing(g.party.at) : g.head.blockPosition();
        if (g.party.fire != null && this.level.getBlockState(g.party.fire).is(net.minecraft.tags.BlockTags.CAMPFIRES)) {
            // it stands since before anybody came by
            this.middle = g.party.fire;
            for (Party.Litter l : g.party.litter) this.remember(l);
            this.phase = Phase.EVENING;
        }
    }

    /** From dusk on nobody goes any further. */
    static boolean late(ServerLevel level) {
        int hour = Folks.hour(level);
        return !level.dimensionType().hasFixedTime() && hour >= 12300 && hour < 22900;
    }

    // ---- for the players who go along

    String state() {
        return switch (this.phase) {
            case FIND -> "find";
            case BUILD -> "build";
            case EVENING -> "evening";
            case NIGHT -> "night";
            case STRIKE -> "strike";
        };
    }

    boolean evening() {
        return this.phase == Phase.EVENING;
    }

    @Nullable
    BlockPos fire() {
        return this.phase == Phase.FIND || this.bare ? null : this.middle;
    }

    /** The bed that has been made for a player, or null. */
    @Nullable
    BlockPos bed(java.util.UUID player) {
        BlockPos bed = this.guests.get(player);
        if (bed != null && this.level.getBlockState(bed).getBlock() instanceof AbstractBedBlock) return bed;
        this.guests.remove(player);
        for (BlockPos b : this.beds.reversed()) if (this.level.getBlockState(b).getBlock() instanceof AbstractBedBlock && !this.level.getBlockState(b).getValue(AbstractBedBlock.OCCUPIED) && !this.own.containsValue(b) && !this.guests.containsValue(b)) {
            this.guests.put(player, b);
            return b;
        }
        return null;
    }

    private void remember(Party.Litter l) {
        if (l.is().getBlock() instanceof AbstractBedBlock && l.is().getValue(AbstractBedBlock.PART) == BedPart.HEAD) this.beds.add(l.at());
        if (l.is().is(net.minecraft.tags.BlockTags.WOODEN_SLABS)) this.seats.add(l.at());
    }

    /** Takes one thing away again, if it is still the same one. */
    static boolean remove(ServerLevel level, Party.Litter l) {
        BlockState now = level.getBlockState(l.at());
        // whoever has broken it has done half of the work
        if (!now.is(l.is().getBlock()) && !(now.isAir() && l.was().getCollisionShape(level, l.at()).isEmpty())) return true;
        if (!l.was().getCollisionShape(level, l.at()).isEmpty() && !level.getEntitiesOfClass(LivingEntity.class, new AABB(l.at()).deflate(0.05)).isEmpty()) return false;
        if (now.getBlock() instanceof AbstractBedBlock) for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(l.at()).inflate(1), LivingEntity::isSleeping)) e.stopSleeping();
        level.setBlock(l.at(), l.was(), QUIET);
        return true;
    }

    // ---- every tick

    void tick() {
    }

    /** Somebody attacks: up, all of you. */
    void alarm() {
        for (Wanderer w : this.g.folk) if (w.isSleeping()) w.begin(null);
    }

    /** Twice in a second. @return false when they are ready to go on */
    boolean think() {
        if (this.asked && late(this.level)) this.asked = false;
        if (this.phase == Phase.EVENING || this.phase == Phase.NIGHT) for (java.util.UUID id : this.g.party.fellows.keySet()) this.bed(id);
        if (this.phase != Phase.STRIKE && !late(this.level) && !this.asked && this.phase != Phase.FIND) {
            this.phase = Phase.STRIKE;
            this.since = 0;
            for (Wanderer w : this.g.folk) w.begin(null);
            this.g.speak("morning");
            this.todo.clear();
            // the last thing first, and the fire at the very end
            Map<BlockPos, Party.Litter> left = new java.util.LinkedHashMap<>();
            for (Party.Litter l : this.g.party.litter.reversed()) if (!l.is().isAir()) left.put(l.at(), l);
            while (!left.isEmpty()) {
                Party.Litter l = left.values().iterator().next();
                left.remove(l.at());
                List<Party.Litter> part = new ArrayList<>(List.of(l));
                if (l.is().getBlock() instanceof AbstractBedBlock) {
                    Party.Litter other = left.remove(l.at().relative(AbstractBedBlock.getConnectedDirection(l.is())));
                    if (other != null) part.add(other);
                }
                this.todo.add(part);
            }
        }
        switch (this.phase) {
            case FIND -> {
                if (!late(this.level) && !this.asked) return false;
                this.find();
            }
            case BUILD -> {
                this.build(true);
                if (this.todo.isEmpty() || ++this.since > 240) {
                    this.phase = Phase.EVENING;
                    this.g.stop();
                    this.g.speak("camp");
                }
            }
            case EVENING -> this.sitting();
            case NIGHT -> this.night();
            case STRIKE -> {
                this.build(false);
                if (this.todo.isEmpty() || ++this.since > 160) {
                    // whatever nobody has got to by now
                    for (Party.Litter l : List.copyOf(this.g.party.litter)) if (!l.is().isAir()) this.gone(l);
                    this.g.party.litter.removeIf(l -> !l.is().isAir());
                    this.g.party.litter.removeIf(l -> remove(this.level, l));
                    this.g.party.fire = null;
                    this.g.party.count(Party.Tally.NIGHTS, 1);
                    this.g.stop();
                    for (Wanderer w : this.g.folk) Guide.learn(w, Craft.ROAD, 6);
                    this.g.speak("on");
                    return false;
                }
            }
        }
        return true;
    }

    private void gone(Party.Litter l) {
        remove(this.level, l);
    }

    // ---- a good place

    private void find() {
        RandomSource dice = this.level.getRandom();
        if (this.g.head == null) return;
        BlockPos here = this.g.head.blockPosition();
        if (!Land.allowed(this.level) || ++this.tries > 9) {
            // no place for a tent: around a torch, on the ground
            this.bare = true;
            this.middle = here;
            this.phase = Phase.EVENING;
            this.g.stop();
            this.g.speak("bare");
            return;
        }
        List<List<Party.Litter>> best = null;
        BlockPos at = null;
        for (int i = 0; i < 7; i++) {
            int wide = 3 + this.tries * 2;
            BlockPos p = Ways.ground(this.level, here.getX() + dice.nextInt(wide * 2 + 1) - wide, here.getZ() + dice.nextInt(wide * 2 + 1) - wide);
            if (p == null || Math.abs(p.getY() - here.getY()) > 6 || !this.level.canSeeSky(p) || !this.level.getFluidState(p).isEmpty()) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                List<List<Party.Litter>> plan = this.plan(p, d);
                if (plan != null && (best == null || plan.size() > best.size())) {
                    best = plan;
                    at = p;
                }
            }
        }
        if (best == null || !Land.free(this.level, at, this.g.party)) return;
        this.middle = at;
        this.todo.addAll(best);
        this.g.party.fire = at;
        this.phase = Phase.BUILD;
        this.since = 0;
        // nobody has seen them come: it stands already
        boolean seen = !Folks.unseen(this.level, Vec3.atCenterOf(at)) || Parties.near(this.level, Vec3.atCenterOf(at)) < 40;
        if (!seen) {
            for (List<Party.Litter> part : this.todo) this.put(part);
            this.todo.clear();
        }
    }

    private static BlockState state(String id) {
        return BuiltInRegistries.BLOCK.get(Identifier.withDefaultNamespace(id)).map(h -> h.value().defaultBlockState()).orElse(Blocks.HAY_BLOCK.defaultBlockState());
    }

    /** The place where something goes, seen from the fire: to the right, up, and away from it. */
    private static BlockPos at(BlockPos fire, Direction away, int right, int up, int far) {
        return fire.relative(away, far).relative(away.getClockWise(), right).above(up);
    }

    /** All that goes together for each of them, in the order in which it is put up; null if there is not even room for the fire. */
    @Nullable
    private List<List<Party.Litter>> plan(BlockPos fire, Direction away) {
        List<List<Party.Litter>> all = new ArrayList<>();
        int need = this.g.folk.size() + this.g.party.fellows.size();
        List<Party.Litter> flame = this.part(new BlockPos[]{fire}, new BlockState[]{Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.FACING, away)});
        if (flame == null) return null;
        // room to go round it
        for (BlockPos p : BlockPos.betweenClosed(fire.offset(-1, 0, -1), fire.offset(1, 0, 1))) if (!this.level.getBlockState(p).getCollisionShape(this.level, p).isEmpty() || !this.level.getBlockState(p.below()).isFaceSturdy(this.level, p.below(), Direction.UP)) return null;
        all.add(flame);
        int beds = 0;
        List<Party.Litter> tent = need < 2 ? null : this.tent(fire, away);
        if (tent != null) {
            for (int side = -1; side <= 1; side += 2) {
                all.add(this.bed(at(fire, away, side, 0, 4), away));
                beds++;
            }
            for (Party.Litter l : tent) all.add(new ArrayList<>(List.of(l)));
        }
        Direction right = away.getClockWise();
        for (Direction d : new Direction[]{right, right.getOpposite(), away.getOpposite(), away}) for (int side = 0; side <= 2; side += 2) {
            if (beds >= need) break;
            if (d == away && tent != null) continue;
            List<Party.Litter> bed = this.bed(at(fire, d, side == 0 ? -1 : 1, 0, 3), d);
            if (bed == null) continue;
            all.add(bed);
            beds++;
        }
        for (int i = -1; i <= 0; i++) {
            BlockState seat = state("spruce_slab");
            for (Direction d : new Direction[]{right, right.getOpposite()}) {
                List<Party.Litter> one = this.part(new BlockPos[]{at(fire, d, i, 0, 2)}, new BlockState[]{seat});
                if (one != null && all.size() < 60) all.add(one);
            }
        }
        return beds == 0 ? null : all;
    }

    @Nullable
    private List<Party.Litter> bed(BlockPos foot, Direction head) {
        BlockState bed = state("straw_bed").setValue(HorizontalDirectionalBlock.FACING, head);
        return this.part(new BlockPos[]{foot, foot.relative(head)}, new BlockState[]{bed.setValue(AbstractBedBlock.PART, BedPart.FOOT), bed.setValue(AbstractBedBlock.PART, BedPart.HEAD)});
    }

    /** Cloth over a ridge, open towards the fire: room for two. */
    @Nullable
    private List<Party.Litter> tent(BlockPos fire, Direction away) {
        String cloth = new String[]{"white", "light_gray", "brown", "white", "green"}[Math.floorMod(this.g.party.id, 5)];
        Direction right = away.getClockWise();
        List<BlockPos> at = new ArrayList<>();
        List<BlockState> what = new ArrayList<>();
        for (int far = 6; far >= 4; far--) {
            for (int side = -1; side <= 1; side += 2) {
                BlockState slope = state(cloth + "_wool_stairs").setValue(HorizontalDirectionalBlock.FACING, side > 0 ? right.getOpposite() : right);
                at.add(at(fire, away, side * 2, 0, far));
                what.add(slope);
                at.add(at(fire, away, side, 1, far));
                what.add(slope);
            }
            at.add(at(fire, away, 0, 2, far));
            what.add(state(cloth + "_wool_slab"));
        }
        // the back
        at.add(at(fire, away, 0, 1, 6));
        what.add(state(cloth + "_wool"));
        at.add(at(fire, away, 0, 0, 6));
        what.add(state(cloth + "_wool"));
        // the beds go in first: their place has to be free as well
        for (int side = -1; side <= 1; side += 2) if (this.bed(at(fire, away, side, 0, 4), away) == null) return null;
        return this.part(at.toArray(BlockPos[]::new), what.toArray(BlockState[]::new));
    }

    /** @return null if one of the places is taken, or if there is nothing under it */
    @Nullable
    private List<Party.Litter> part(BlockPos[] at, BlockState[] what) {
        List<Party.Litter> all = new ArrayList<>();
        for (int i = 0; i < at.length; i++) {
            BlockState was = this.level.getBlockState(at[i]);
            boolean high = at[i].getY() > at[0].getY() || i > 0 && at.length > 2 && what[i].getBlock() instanceof SlabBlock;
            if (!was.isAir() && (!was.canBeReplaced() || !was.getFluidState().isEmpty())) return null;
            if (!high && !this.level.getBlockState(at[i].below()).isFaceSturdy(this.level, at[i].below(), Direction.UP)) return null;
            if (was.getBlock() instanceof DoublePlantBlock) {
                BlockPos top = at[i].above();
                all.add(new Party.Litter(top, this.level.getBlockState(top), Blocks.AIR.defaultBlockState()));
            }
            all.add(new Party.Litter(at[i].immutable(), was, what[i]));
        }
        return all;
    }

    private void put(List<Party.Litter> part) {
        for (Party.Litter l : part) {
            if (!this.level.getBlockState(l.at()).canBeReplaced() && !this.level.getBlockState(l.at()).isAir()) continue;
            // what is in it is what was there a moment ago
            Party.Litter now = new Party.Litter(l.at(), this.level.getBlockState(l.at()), l.is());
            this.level.setBlock(l.at(), l.is(), QUIET);
            this.g.party.litter.add(now);
            this.remember(now);
        }
    }

    // ---- up and down with it

    /** Everybody who has nothing to do takes the next thing. */
    private void build(boolean up) {
        for (Wanderer w : this.g.folk) {
            if (this.todo.isEmpty()) return;
            if (!w.idle() || Folks.visitor(w) != null) continue;
            w.begin(new Hands(this.todo.removeFirst(), up));
        }
    }

    private final class Hands implements Doing {
        private final List<Party.Litter> part;
        private final boolean up;
        private int since, there;
        private boolean done;

        Hands(List<Party.Litter> part, boolean up) {
            this.part = part;
            this.up = up;
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (this.since == 0) this.since = w.tickCount;
            Vec3 to = Vec3.atCenterOf(this.part.getLast().at());
            if (this.there == 0) {
                if (to.distanceToSqr(w.getEyePosition()) > 14 && w.tickCount - this.since < 90) {
                    w.stride.go(new Vec3(to.x, Camp.this.middle.getY(), to.z), Stride.WALK * 1.1, 2);
                    return true;
                }
                w.stride.stop();
                this.there = w.tickCount;
            }
            w.turn(to, 40);
            w.getLookControl().setLookAt(to);
            int t = w.tickCount - this.there;
            if (t < 5) return true;
            if (!this.done) {
                this.done = true;
                w.swingForAttack(InteractionHand.MAIN_HAND);
                if (this.up) {
                    // never on somebody's head
                    if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(this.part.getLast().at()).deflate(0.1), e -> !(e instanceof Wanderer)).isEmpty()) return false;
                    Camp.this.put(this.part);
                } else for (Party.Litter l : this.part) {
                    Camp.this.gone(l);
                    Camp.this.g.party.litter.remove(l);
                }
                Party.Litter l = this.part.getLast();
                l.is().getSounds(level).placeSound().ifPresent(h -> level.playSound(null, l.at(), h.value(), SoundSource.BLOCKS, 0.7F, this.up ? 1 : 0.8F));
            }
            return t < 11;
        }

        @Override
        public Busy busy(Wanderer w) {
            return this.up ? Busy.BUILD : Busy.STRIKE;
        }

        @Override
        public void end(Wanderer who) {
            // a fight came between: somebody else does it
            if (!this.done) Camp.this.todo.addFirst(this.part);
        }
    }

    // ---- by the fire

    private void sitting() {
        int hour = Folks.hour(this.level);
        for (Wanderer w : this.g.folk) if (w.idle() && Folks.visitor(w) == null && !this.g.meetings.busy(w)) w.begin(new Sits(this.place(w), this.what(w), 300 + w.getRandom().nextInt(500)));
        if (this.g.folk.size() > 1 && (this.stories -= 10) <= 0 && Parties.near(this.level, this.g.party.at) < 26) {
            this.stories = 260 + this.level.getRandom().nextInt(300);
            Wanderer a = this.g.folk.get(this.level.getRandom().nextInt(this.g.folk.size())), b = this.g.folk.get(this.level.getRandom().nextInt(this.g.folk.size()));
            if (a != b && a.awake() && b.awake()) this.g.meetings.chat(a, b, "fire");
        }
        // what is ready falls beside the fire
        if (!this.bare) for (var e : this.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(this.middle).inflate(1.5), e -> e.getItem().has(DataComponents.FOOD) && !(e.getOwner() instanceof net.minecraft.world.entity.player.Player) && !this.g.prizes.contains(e))) this.g.prizes.add(e);
        if (hour > 14200) {
            this.phase = Phase.NIGHT;
            this.g.speak("sleep");
            for (Wanderer w : this.g.folk) w.begin(null);
        }
    }

    /** On a seat if there is one left, and else on the ground around it. */
    private Vec3 place(Wanderer w) {
        int i = Math.max(0, this.g.folk.indexOf(w));
        if (i < this.seats.size()) return Vec3.atBottomCenterOf(this.seats.get(i)).add(0, 0.001, 0);
        double turn = i * 1.35 + 0.8;
        BlockPos p = BlockPos.containing(this.middle.getX() + 0.5 + Math.cos(turn) * 2.3, this.middle.getY() + 0.2, this.middle.getZ() + 0.5 + Math.sin(turn) * 2.3);
        Vec3 floor = Ground.floor(this.level, Vec3.atBottomCenterOf(p), 1);
        return (floor == null ? w.position() : floor).add(0, -0.42, 0);
    }

    private Act what(Wanderer w) {
        return switch (w.getRandom().nextInt(6)) {
            case 0, 1 -> Act.EAT;
            case 2 -> Act.DRINK;
            default -> Act.SIT;
        };
    }

    private final class Sits implements Doing {
        private final Vec3 at;
        private final Act act;
        private final int lasts;
        private int since, seated;
        private boolean cooked;

        Sits(Vec3 at, Act act, int lasts) {
            this.at = at;
            this.act = act;
            this.lasts = lasts;
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (this.since == 0) this.since = w.tickCount;
            Vec3 fire = Vec3.atCenterOf(Camp.this.middle);
            if (this.seated == 0) {
                Vec3 floor = new Vec3(this.at.x, Camp.this.middle.getY(), this.at.z);
                if (Ways.flat(w.position(), floor) > 0.9 && w.tickCount - this.since < 160) {
                    w.stride.go(floor, Stride.WALK * 0.8, Ways.flat(w.position(), floor) > 2 ? 1 : 0);
                    return true;
                }
                this.seated = w.tickCount;
                if (!this.cooked) this.cook(level, w);
                w.seat(this.at, w.yawTo(fire), this.act);
                if (this.act == Act.EAT) w.prop = new ItemStack(Items.BREAD);
                if (this.act == Act.DRINK) w.prop = dragonheroes.Growth.thing("dragon_realms:mug|minecraft:honey_bottle");
                if (w.prop != null) w.dress();
            }
            int t = w.tickCount - this.seated;
            w.setDeltaMovement(Vec3.ZERO);
            if (t % 50 == 7) {
                Wanderer other = Camp.this.g.folk.get(w.getRandom().nextInt(Camp.this.g.folk.size()));
                if (other != w && w.getRandom().nextInt(3) > 0) w.getLookControl().setLookAt(other, 15, 15);
                else w.getLookControl().setLookAt(fire.x, fire.y, fire.z, 10, 10);
            }
            if (this.act == Act.EAT && t % 34 == 20) w.playSound(net.minecraft.sounds.SoundEvents.GENERIC_EAT.value(), 0.3F, 1);
            if (w.tickCount % 60 == 0 && w.getHealth() < w.getMaxHealth()) w.heal(2);
            return t < this.lasts;
        }

        @Override
        public Busy busy(Wanderer w) {
            return this.seated == 0 ? Busy.WALK : this.act == Act.EAT || this.act == Act.DRINK ? Busy.EAT : Busy.FIRE;
        }

        /** Raw meat goes over the fire. */
        private void cook(ServerLevel level, Wanderer w) {
            this.cooked = true;
            if (w.bond() == null || !(level.getBlockEntity(Camp.this.middle) instanceof CampfireBlockEntity fire)) return;
            for (int i = 0; i < w.bond().pack.getContainerSize(); i++) {
                ItemStack raw = w.bond().pack.getItem(i);
                if (raw.isEmpty() || !raw.has(DataComponents.FOOD)) continue;
                for (int n = 0; n < 2 && !raw.isEmpty(); n++) if (!fire.placeFood(level, w, raw)) break;
            }
        }

        @Override
        public void end(Wanderer w) {
            if (this.seated > 0) {
                w.rise();
                Vec3 up = Ground.floor(level(w), new Vec3(w.getX(), Camp.this.middle.getY(), w.getZ()), 1);
                w.setPos(up == null ? new Vec3(w.getX(), Camp.this.middle.getY() + 0.5, w.getZ()) : up);
            }
            w.prop = null;
            w.dress();
        }

        private static ServerLevel level(Wanderer w) {
            return (ServerLevel) w.level();
        }
    }

    // ---- while the others sleep

    private void night() {
        int n = this.g.folk.size(), turn = Math.floorMod(Folks.hour(this.level) / 2300, Math.max(1, n));
        Wanderer guard = null;
        for (int i = 0; i < n && guard == null; i++) if (!this.g.folk.get((turn + i) % n).down()) guard = this.g.folk.get((turn + i) % n);
        if (n == 1) guard = null;
        this.own.keySet().removeIf(w -> !this.g.folk.contains(w));
        // another one's turn: out of the bed with him
        if (guard != null && guard.isSleeping()) guard.begin(null);
        for (Wanderer w : this.g.folk) {
            if (w == guard) {
                if (w.idle()) w.begin(new Watches());
                continue;
            }
            if (w.doing() instanceof Watches) w.begin(null);
            if (!w.idle() || Folks.visitor(w) != null || this.g.meetings.busy(w)) continue;
            BlockPos bed = this.own.get(w);
            if (bed == null || !(this.level.getBlockState(bed).getBlock() instanceof AbstractBedBlock)) {
                bed = null;
                for (BlockPos b : this.beds) if (this.level.getBlockState(b).getBlock() instanceof AbstractBedBlock && !this.level.getBlockState(b).getValue(AbstractBedBlock.OCCUPIED) && !this.own.containsValue(b) && !this.guests.containsValue(b)) {
                    bed = b;
                    break;
                }
                if (bed != null) this.own.put(w, bed);
            }
            // whoever has none dozes by the fire
            w.begin(bed == null ? new Sits(this.place(w), Act.SIT, 1200) : new Sleeps(bed));
        }
    }

    private static final class Sleeps implements Doing {
        private final BlockPos bed;
        private int since;

        Sleeps(BlockPos bed) {
            this.bed = bed;
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (this.since == 0) this.since = w.tickCount;
            if (w.isSleeping()) {
                w.getNavigation().stop();
                return late(level);
            }
            if (this.bed.distToCenterSqr(w.position()) > 5 && w.tickCount - this.since < 160) {
                w.stride.go(Vec3.atBottomCenterOf(this.bed), Stride.WALK * 0.8, 1);
                return true;
            }
            w.stride.stop();
            w.act(Act.IDLE);
            w.prop = ItemStack.EMPTY;
            w.dress();
            return w.startSleeping(this.bed);
        }

        @Override
        public void end(Wanderer w) {
            w.prop = null;
            if (w.isSleeping()) w.stopSleeping();
            w.dress();
        }
    }

    /** Round the camp, with a look into the dark at every corner. */
    private final class Watches implements Doing {
        private double turn = -1;
        private int rests;

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (this.turn < 0) this.turn = w.getRandom().nextDouble() * 6.28;
            if (this.rests > 0) {
                this.rests--;
                w.act(Act.GUARD);
                Vec3 out = w.position().subtract(Vec3.atCenterOf(Camp.this.middle));
                w.turn(w.position().add(out), 6);
                return true;
            }
            Vec3 to = Ground.floor(level, Vec3.atBottomCenterOf(Camp.this.middle).add(Math.cos(this.turn) * 7, 0, Math.sin(this.turn) * 7), 3);
            if (to == null || to.distanceToSqr(w.position()) < 2.5 || w.tickCount % 220 == 0) {
                this.turn += 1.1;
                this.rests = 90 + w.getRandom().nextInt(120);
                w.stride.stop();
                return true;
            }
            w.act(Act.IDLE);
            w.stride.go(to, Stride.WALK * 0.6, 1);
            return true;
        }

        @Override
        public Busy busy(Wanderer w) {
            return Busy.WATCH;
        }

        @Override
        public void end(Wanderer w) {
            w.act(Act.IDLE);
        }
    }
}
