package dragonrealms.bond;

import dragonrealms.build.Property;
import dragonrealms.people.Act;
import dragonrealms.people.Said;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** What a companion does with the hands when there is nobody to fight: wood, ore, harvests, what lies on the floor, fire and torches. */
public final class Chores {
    public enum Task {
        NONE, WOOD, ORE, CROPS,
        /** the block that the player pointed at, and those like it around */
        DIG, LOOT, COOK,
        /** together with the others: see {@link Crew} */
        STONE, TUNNEL, MINE
    }

    private static final int WIDE = 12, HIGH = 9;

    private final Companion who;
    private Task task = Task.NONE;
    private BlockPos centre = BlockPos.ZERO;
    private final Deque<BlockPos> todo = new ArrayDeque<>();
    private final Set<BlockPos> bad = new HashSet<>();
    /** how far the look around has got, or -1 when it is over */
    private int looked = -1;
    private final List<BlockPos> found = new ArrayList<>();
    @Nullable
    private BlockPos work;
    @Nullable
    private ItemStack tool;
    private float done;
    private int since, got, next, cooking, stage = -1;
    @Nullable
    private ItemEntity prize;

    Chores(Companion who) {
        this.who = who;
    }

    private Soul soul() {
        return this.who.bond();
    }

    // ---- what the hands hold

    /** The tool that is in use now, or null. Nobody fights with it. */
    @Nullable
    ItemStack tool() {
        return this.who.battle.on() ? null : this.tool;
    }

    /** A torch for the dark, or null when there is light enough. */
    @Nullable
    ItemStack light() {
        return this.dark ? TORCH : null;
    }

    private static final ItemStack TORCH = new ItemStack(Items.TORCH);
    private boolean dark;

    /** The arrow for this shot: a special one out of the pack for somebody who deserves it, or one of the many of the quiver. */
    ItemStack arrow(LivingEntity target) {
        if (target.getMaxHealth() >= 40) {
            var pack = this.soul().pack;
            for (int i = 0; i < pack.getContainerSize(); i++) if (pack.getItem(i).getItem() instanceof ArrowItem && !pack.getItem(i).is(Items.ARROW)) return pack.getItem(i).split(1);
        }
        return new ItemStack(Items.ARROW);
    }

    /** Puts something into the pack. What does not fit stays on the floor. */
    public void keep(ItemStack stack) {
        ItemStack rest = this.soul().pack.addItem(stack);
        if (!rest.isEmpty() && this.who.level() instanceof ServerLevel level) this.who.spawnAtLocation(level, rest);
    }

    public boolean full() {
        var pack = this.soul().pack;
        for (int i = 0; i < pack.getContainerSize(); i++) if (pack.getItem(i).isEmpty()) return false;
        return true;
    }

    static boolean awful(ItemStack stack) {
        return stack.is(Items.ROTTEN_FLESH) || stack.is(Items.SPIDER_EYE) || stack.is(Items.POISONOUS_POTATO) || stack.is(Items.PUFFERFISH) || stack.is(Items.CHORUS_FRUIT) || stack.is(Items.GOLDEN_APPLE) || stack.is(Items.ENCHANTED_GOLDEN_APPLE) || stack.is(Items.SUSPICIOUS_STEW);
    }

    // ---- orders

    public boolean busy() {
        return this.task != Task.NONE;
    }

    private void say(String key) {
        this.who.mutter(key);
    }

    /** Just these, one after the other: somebody else has looked for them. */
    public void take(Task task, List<BlockPos> blocks) {
        this.stop();
        this.task = task;
        this.listed = true;
        this.got = 0;
        this.since = this.who.tickCount;
        this.todo.addAll(blocks);
    }

    /** only what is on the list, whatever it is */
    private boolean listed;
    /** the work that they do together with others, or null */
    @Nullable
    private Crew crew;

    /** Does a part of what several of them do. */
    void join(Crew crew) {
        this.stop();
        this.crew = crew;
        this.task = crew.task;
        this.got = 0;
        this.since = this.who.tickCount;
    }

    /** How much further from the player than otherwise they may be. */
    int leash() {
        return this.crew == null ? 16 : Crew.FAR - 30;
    }

    boolean crewed() {
        return this.crew != null;
    }

    public void begin(Task task, BlockPos at) {
        this.stop();
        this.task = task;
        this.centre = at.immutable();
        this.looked = task == Task.LOOT || task == Task.COOK ? -1 : 0;
        this.got = 0;
        this.since = this.who.tickCount;
        ServerLevel level = (ServerLevel) this.who.level();
        // the trees, fields and walls of a place are of those who live there
        if ((task == Task.WOOD || task == Task.CROPS || task == Task.DIG || task == Task.ORE) && Realms.of(level).at(Vec3.atCenterOf(at)) != null && !Hearths.own(this.who.bond(), level, at)) {
            this.finish("work.others");
            return;
        }
        if (task == Task.DIG) {
            this.looked = -1;
            this.same(level, this.centre, 12);
        }
        this.say("work." + task.name().toLowerCase(java.util.Locale.ROOT));
    }

    public void stop() {
        if (this.work != null && this.stage >= 0 && this.who.level() instanceof ServerLevel level) level.destroyBlockProgress(this.who.getId(), this.work, -1);
        this.task = Task.NONE;
        this.todo.clear();
        this.found.clear();
        this.bad.clear();
        this.work = null;
        this.stage = -1;
        this.prize = null;
        this.looked = -1;
        this.listed = false;
        this.pause = 0;
        this.spot = null;
        this.target = this.step = this.sought = null;
        if (this.crew != null) {
            Crew was = this.crew;
            this.crew = null;
            was.leave(this.who);
        }
        if (this.tool != null) {
            this.tool = null;
            this.who.act(Act.IDLE);
            this.who.dress();
        }
    }

    private void finish(String key) {
        this.stop();
        this.say(key);
        this.who.act(Act.IDLE);
    }

    // ---- every tick

    /** @return whether there is no time for anything else */
    boolean tick(ServerLevel level, @Nullable ServerPlayer lead) {
        int t = this.who.tickCount;
        if (t % 20 == 0) this.lights(level, lead);
        if (this.task == Task.NONE) return this.soul().picks && this.soul().life == Soul.Life.BAND && this.who.stride.post() == null && this.pick(level, lead, this.guards() ? 14 : 9, false);
        if (this.pause > 0) this.pause--;
        if (this.crew != null) {
            if (this.crew.over || lead == null || this.crew.far(lead, this.who)) this.finish("work.left");
            else if (this.full()) this.crew.quits(this.who, "full");
            else this.crew.work(this.who);
            return this.task != Task.NONE;
        }
        if (lead != null && lead.distanceToSqr(this.who) > 48 * 48) {
            this.finish("work.left");
            return false;
        }
        if (this.full()) {
            this.finish("work.full");
            return false;
        }
        switch (this.task) {
            case LOOT -> {
                if (!this.pick(level, lead, 16, true)) this.finish(this.got > 0 ? "work.done" : "work.nothing");
            }
            case COOK -> this.cook(level);
            default -> this.gather(level);
        }
        return this.task != Task.NONE;
    }

    private boolean guards() {
        return this.soul().order == Soul.Order.GUARD && this.soul().post != null;
    }

    // ---- things on the floor

    /** Whatever lies there and belongs to nobody: what a player has thrown, or what is meant for a certain one, stays. */
    boolean pick(ServerLevel level, @Nullable ServerPlayer lead, double range, boolean asked) {
        int t = this.who.tickCount;
        if (this.prize != null && (this.prize.isRemoved() || t - this.since > 160)) {
            if (!this.prize.isRemoved()) this.bad.add(this.prize.blockPosition());
            this.prize = null;
            this.who.stride.stop();
        }
        if (this.prize == null) {
            if (t < this.next || !asked && (this.full() || !this.guards() && (lead == null || lead.distanceToSqr(this.who) > 200 || this.who.stride.pace() > 0.12))) return false;
            this.next = t + (asked ? 2 : 24);
            double best = range * range;
            // what the player has just cut or dug out is theirs, and nobody fetches it from between their feet
            double off = asked || lead == null ? 0 : Berth.of(level, lead).busy() ? 6.5 : 3;
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, this.who.getBoundingBox().inflate(range, 4, range), e -> !e.hasPickUpDelay() && e.isAlive() && e.getTarget() == null && !(e.getOwner() instanceof Player) && !won(e, asked) && !this.bad.contains(e.blockPosition()) && (off == 0 || e.distanceToSqr(lead) > off * off) && (asked || !this.guards() || Watch.inside(this.soul(), e.position())))) {
                double d = e.distanceToSqr(this.who);
                if (d < best && this.who.hasLineOfSight(e) && !(e.isInLava()) && Ground.floor(level, e.position(), 1) != null) {
                    best = d;
                    this.prize = e;
                }
            }
            if (this.prize == null) return false;
            this.since = t;
        }
        if (this.prize.distanceToSqr(this.who) > 2.2) {
            this.who.stride.go(this.prize.position(), Stride.WALK * 1.2, 0);
            return true;
        }
        ItemStack stack = this.prize.getItem();
        int before = stack.getCount();
        ItemStack rest = this.soul().pack.addItem(stack.copy());
        this.got += before - rest.getCount();
        this.who.take(this.prize, before - rest.getCount());
        if (rest.isEmpty()) this.prize.discard();
        else {
            this.prize.setItem(rest);
            this.bad.add(this.prize.blockPosition());
        }
        this.prize = null;
        this.next = t + 2;
        return true;
    }

    /** What a great fight has left for the players: it shines or never goes away; and what is rare, unless they were told to gather. */
    static boolean won(ItemEntity e, boolean asked) {
        return e.hasGlowingTag() || e.getAge() == -32768 || !asked && e.getItem().getRarity().compareTo(net.minecraft.world.item.Rarity.RARE) >= 0;
    }

    // ---- wood, stone and harvests

    private boolean wanted(ServerLevel level, BlockPos at, BlockState state) {
        return switch (this.task) {
            case WOOD -> state.is(BlockTags.LOGS);
            case ORE -> state.is(Tags.BlockItems.ORES.block());
            case CROPS -> state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) || state.is(Blocks.NETHER_WART) && state.getValue(net.minecraft.world.level.block.NetherWartBlock.AGE) == 3 || state.is(Blocks.PUMPKIN) || state.is(Blocks.MELON);
            default -> false;
        };
    }

    private boolean open(ServerLevel level, BlockPos at) {
        for (Direction d : Direction.values()) {
            BlockPos side = at.relative(d);
            if (level.getBlockState(side).getCollisionShape(level, side).isEmpty()) return true;
        }
        return false;
    }

    /** Right behind the rock that the player has pointed at: one block before it, and it is heard when one knocks. */
    private boolean covered(ServerLevel level, BlockPos at) {
        if (at.distSqr(this.centre) > 20) return false;
        for (Direction d : Direction.values()) if (level.getBlockState(at.relative(d, 2)).getCollisionShape(level, at.relative(d, 2)).isEmpty()) return true;
        return false;
    }

    /** Looks at a part of the surroundings in every tick. */
    private void look(ServerLevel level) {
        int side = WIDE * 2 + 1, tall = HIGH * 2 + 1, all = side * side * tall;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int n = 0; n < 1600 && this.looked < all; n++, this.looked++) {
            p.set(this.centre.getX() + this.looked % side - WIDE, this.centre.getY() + this.looked / (side * side) - HIGH, this.centre.getZ() + this.looked / side % side - WIDE);
            if (!level.isLoaded(p)) continue;
            BlockState state = level.getBlockState(p);
            if (!state.isAir() && this.wanted(level, p, state) && (this.task != Task.ORE || this.open(level, p) || !this.listed && this.covered(level, p)) && !Property.owned(level, p)) this.found.add(p.immutable());
        }
        if (this.looked < all) return;
        this.looked = -1;
        this.found.sort(Comparator.comparingDouble(b -> b.distToCenterSqr(this.who.position()) + (b.getY() - this.who.getY()) * 2));
    }

    /** What belongs together: the whole tree, or the vein. */
    private void same(ServerLevel level, BlockPos from, int most) {
        BlockState like = level.getBlockState(from);
        if (like.isAir() || Property.owned(level, from)) return;
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> next = new ArrayDeque<>();
        next.add(from);
        seen.add(from);
        List<BlockPos> all = new ArrayList<>();
        while (!next.isEmpty() && all.size() < most) {
            BlockPos at = next.poll();
            all.add(at);
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, this.task == Task.DIG ? 0 : -1, -1), at.offset(1, 1, 1))) if (!seen.contains(p) && level.getBlockState(p).is(like.getBlock())) {
                seen.add(p.immutable());
                next.add(p.immutable());
            }
        }
        all.sort(Comparator.comparingInt(BlockPos::getY));
        this.todo.addAll(all);
    }

    /** Leaves that grew by themselves: nobody's house. */
    private static boolean tree(ServerLevel level, Iterable<BlockPos> logs) {
        int leaves = 0;
        for (BlockPos log : logs) for (Direction d : Direction.values()) {
            BlockState state = level.getBlockState(log.relative(d));
            if (state.getBlock() instanceof LeavesBlock && !state.getValue(LeavesBlock.PERSISTENT) && ++leaves >= 4) return true;
        }
        return false;
    }

    private void gather(ServerLevel level) {
        if (this.looked >= 0) {
            this.look(level);
            return;
        }
        if (this.mines() && this.target != null) {
            this.mine(level, this.target);
            return;
        }
        if (this.work == null) {
            this.work = this.todo.poll();
            if (this.work == null) {
                if (this.listed) {
                    this.stop();
                    this.who.act(Act.IDLE);
                    return;
                }
                while (!this.found.isEmpty() && this.todo.isEmpty()) {
                    BlockPos at = this.found.removeFirst();
                    if (this.bad.contains(at) || !this.wanted(level, at, level.getBlockState(at))) continue;
                    if (this.task == Task.CROPS) {
                        this.todo.add(at);
                        continue;
                    }
                    this.same(level, at, 90);
                    if (this.task == Task.WOOD && !tree(level, this.todo)) {
                        this.bad.addAll(this.todo);
                        this.todo.clear();
                    }
                }
                if (this.todo.isEmpty()) {
                    this.finish(this.got > 0 ? "work.done" : "work.nothing");
                    return;
                }
                return;
            }
            this.since = this.who.tickCount;
            this.done = 0;
            this.stage = -1;
        }
        BlockPos at = this.work;
        BlockState state = level.getBlockState(at);
        if (this.mines()) {
            this.lower();
            this.target = at;
            this.spot = null;
            this.step = null;
            this.looks = this.helps = this.waited = 0;
            this.mine(level, at);
            return;
        }
        if (state.isAir() || this.bad.contains(at) || this.task != Task.DIG && !this.listed && !this.wanted(level, at, state) || !this.who.may(level, at)) {
            this.work = null;
            return;
        }
        Vec3 middle = Vec3.atCenterOf(at);
        double far = middle.distanceTo(this.who.getEyePosition());
        // the top of a tree comes down after the rest
        double reach = this.task == Task.WOOD ? 8 : 4.6;
        // close to the trunk, not from afar
        boolean aside = this.task == Task.WOOD && middle.subtract(this.who.position()).horizontalDistance() > 3.4 && this.who.tickCount - this.since < 60 && !(this.who.stride.idle() && this.who.tickCount - this.since > 12);
        if (aside || far > reach || this.task != Task.WOOD && far > 2.6 && this.who.stride.idle() && !this.sees(level, middle)) {
            if (this.who.tickCount - this.since > 170 || this.who.tickCount - this.since > 30 && this.who.stride.idle() && far > reach + 0.4) {
                this.bad.add(at);
                this.work = null;
                return;
            }
            this.who.stride.go(Vec3.atBottomCenterOf(at), Stride.WALK * 1.15, this.task == Task.CROPS ? 1 : 2);
            if (aside || far > reach) return;
        } else if (!this.who.stride.idle()) this.who.stride.stop();
        this.dig(level, at, state, middle);
    }

    // ---- the pick

    enum Hit {
        /** still at it */
        GOES, DONE,
        /** too hard for what they have */
        HARD,
        /** there is nothing to do it with */
        TOOL
    }

    private int pause, haul;

    /** The arm rests for so many ticks: nobody goes from one block to the next without lifting it. */
    void breathe(int ticks) {
        this.pause = ticks;
    }

    boolean rests() {
        return this.pause > 0;
    }

    /** How many stones have come out of the last block. */
    int haul() {
        return this.haul;
    }

    /** Lets go of the block that has been begun. */
    void lower() {
        if (this.work != null && this.stage >= 0 && this.who.level() instanceof ServerLevel level) level.destroyBlockProgress(this.who.getId(), this.work, -1);
        this.work = null;
        this.stage = -1;
        this.done = 0;
    }

    /** One tick at a block within reach: the eyes on it, the arm swings, it cracks, and it breaks when it would break for a player with this tool. */
    Hit strike(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (!at.equals(this.work) || this.stage < 0) {
            this.lower();
            this.work = at.immutable();
            ItemStack tool = state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? this.pickaxe(level, state) : this.best(state);
            if (tool == null) {
                this.work = null;
                return Hit.TOOL;
            }
            if (state.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(state) || state.getDestroySpeed(level, at) < 0) {
                this.work = null;
                return Hit.HARD;
            }
            if (this.tool != tool) {
                this.tool = tool;
                this.who.dress();
            }
            this.stage = 0;
        }
        Vec3 middle = Vec3.atCenterOf(at);
        this.who.getLookControl().setLookAt(middle.x, middle.y, middle.z, 40, 60);
        this.who.turn(middle, 25);
        this.who.act(Act.IDLE);
        if (this.who.tickCount % 6 == 0) this.who.swingForAttack(InteractionHand.MAIN_HAND);
        if (this.who.tickCount % 4 == 0) state.getSounds(level).hitSound().ifPresent(h -> this.who.playSound(h.value(), 0.35F, 0.6F));
        float hard = state.getDestroySpeed(level, at);
        this.done += hard <= 0 ? 1 : this.who.zeal() * (1 + this.who.saga().boon(state.is(BlockTags.LOGS) ? dragonrealms.saga.Boon.CHOP : dragonrealms.saga.Boon.MINE)) * (float) this.who.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_BREAK_SPEED) * speed(level, this.tool, state) / hard / (!state.requiresCorrectToolForDrops() || this.tool.isCorrectToolForDrops(state) ? 30 : 100) / (this.who.isUnderWater() ? 5 : 1);
        int stage = Math.min(9, (int) (this.done * 10));
        if (stage != this.stage) {
            this.stage = stage;
            level.destroyBlockProgress(this.who.getId(), at, stage);
        }
        if (this.done < 1) return Hit.GOES;
        this.haul = 0;
        List<ItemStack> drops = Block.getDrops(state, level, at, level.getBlockEntity(at), this.who, this.tool);
        boolean rock = Rock.stone(state);
        for (ItemStack drop : drops) {
            drop = Charms.forged(level, this.who, state, drop);
            this.got += drop.getCount();
            if (rock) this.haul += drop.getCount();
            this.who.gained(this.task, drop);
            if (this.crew == null || this.crew.keeps(this.who, drop, state)) this.keep(drop);
        }
        level.destroyBlockProgress(this.who.getId(), at, -1);
        level.destroyBlock(at, false, this.who);
        dragonrealms.roam.Parties.gone(level, at);
        this.who.battle.repertoire.seam(level, at, state);
        if (hard > 0 && state.is(BlockTags.MINEABLE_WITH_PICKAXE)) this.wears(level);
        this.work = null;
        this.stage = -1;
        this.done = 0;
        return Hit.DONE;
    }

    /** What a hand gets out of it, with what has been worked into the tool. */
    private static float speed(ServerLevel level, ItemStack tool, BlockState state) {
        float speed = tool.getDestroySpeed(state);
        if (speed <= 1) return 1;
        int more = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).get(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY).map(tool::getEnchantmentLevel).orElse(0);
        return more > 0 ? speed + more * more + 1 : speed;
    }

    /** A pick wears out in these hands as in any others; the last blow of a good one is kept. */
    private void wears(ServerLevel level) {
        if (this.tool == null || !this.tool.isDamageableItem()) return;
        this.tool.hurtAndBreak(1, level, this.who, _ -> {
        });
        if (spent(this.tool)) this.tool = null;
    }

    private static boolean spent(ItemStack tool) {
        return tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= 2;
    }

    /** those who have lived from it have a pick of their own */
    @Nullable
    private ItemStack trade;

    /**
     * The best pick that they carry, one that they make themselves out of what they carry, or null. For what is too hard for all of them, one of those that they have.
     */
    @Nullable
    private ItemStack pickaxe(ServerLevel level, BlockState state) {
        for (int turn = 0; turn < 2; turn++) {
            ItemStack best = null;
            float fast = 0;
            var pack = this.soul().pack;
            for (int i = -1; i < pack.getContainerSize(); i++) {
                ItemStack stack = i < 0 ? this.soul().gear.getItem(Soul.WEAPON) : pack.getItem(i);
                if (stack.isEmpty() || !stack.is(ItemTags.PICKAXES) || spent(stack)) continue;
                float speed = speed(level, stack, state) + (stack.isCorrectToolForDrops(state) ? 1000 : 0);
                if (speed <= fast) continue;
                fast = speed;
                best = stack;
            }
            var job = this.who.guise().job();
            if (best == null && (this.who.wild() || job == dragonrealms.realm.Job.MINER || job == dragonrealms.realm.Job.SMITH)) {
                if (this.trade == null) this.trade = new ItemStack(Items.IRON_PICKAXE);
                this.trade.setDamageValue(0);
                return this.trade;
            }
            if (best != null || !this.makes()) return best;
        }
        return null;
    }

    /** Whether they have, or can make themselves, a pick that is good enough for a mineral. */
    boolean masters(ServerLevel level, Minerals.Kind kind) {
        for (Block block : kind.blocks()) {
            BlockState state = block.defaultBlockState();
            if (!state.requiresCorrectToolForDrops()) return true;
            ItemStack pick = this.pickaxe(level, state);
            if (pick == null) return false;
            if (pick.isCorrectToolForDrops(state)) return true;
            // of iron, if they carry some and it helps
            if (new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(state) && this.count(s -> s.is(Items.IRON_INGOT)) >= 3 && this.sticks() >= 2) {
                this.use(s -> s.is(Items.IRON_INGOT), 3);
                this.useSticks(2);
                return this.made(Items.IRON_PICKAXE);
            }
        }
        return false;
    }

    /** Whether they could start digging right now. */
    boolean picks() {
        var job = this.who.guise().job();
        return job == dragonrealms.realm.Job.MINER || job == dragonrealms.realm.Job.SMITH || this.count(s -> s.is(ItemTags.PICKAXES) && !spent(s)) > 0;
    }

    /** Whether there is a pick now that was not there before. */
    private boolean makes() {
        // iron only if there is no stone: it may be put by for something else
        for (var kind : List.of(java.util.Map.entry((Predicate<ItemStack>) s -> s.is(ItemTags.STONE_TOOL_MATERIALS), Items.STONE_PICKAXE), java.util.Map.entry((Predicate<ItemStack>) s -> s.is(Items.IRON_INGOT), Items.IRON_PICKAXE))) {
            if (this.count(kind.getKey()) < 3 || this.sticks() < 2) continue;
            this.use(kind.getKey(), 3);
            this.useSticks(2);
            return this.made(kind.getValue());
        }
        // of wood only: two sticks and three boards
        if (this.count(s -> s.is(ItemTags.PLANKS)) + this.count(s -> s.is(ItemTags.LOGS)) * 4 < 4 && !(this.count(s -> s.is(Items.STICK)) >= 2 && this.count(s -> s.is(ItemTags.PLANKS)) >= 3)) return false;
        while (this.count(s -> s.is(ItemTags.PLANKS)) < 4 && this.count(s -> s.is(ItemTags.LOGS)) > 0) {
            this.use(s -> s.is(ItemTags.LOGS), 1);
            this.keep(new ItemStack(Items.OAK_PLANKS, 4));
        }
        if (this.count(s -> s.is(Items.STICK)) < 2) {
            this.use(s -> s.is(ItemTags.PLANKS), 1);
            this.keep(new ItemStack(Items.STICK, 2));
        }
        this.use(s -> s.is(ItemTags.PLANKS), 3);
        this.use(s -> s.is(Items.STICK), 2);
        return this.made(Items.WOODEN_PICKAXE);
    }

    private boolean made(net.minecraft.world.item.Item pick) {
        this.keep(new ItemStack(pick));
        this.say("work.made");
        this.who.playSound(SoundEvents.VILLAGER_WORK_TOOLSMITH, 0.7F, 1.1F);
        return true;
    }

    /** One torch of the pack, or of what they carry for some. */
    boolean torch() {
        int i = this.find(s -> s.is(Items.TORCH));
        if (i < 0 && this.torches()) i = this.find(s -> s.is(Items.TORCH));
        if (i < 0) return false;
        this.soul().pack.getItem(i).shrink(1);
        return true;
    }

    /** What nobody gets at comes down by itself. */
    void drop(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (state.isAir()) return;
        for (ItemStack drop : Block.getDrops(state, level, at, null, this.who, this.tool == null ? ItemStack.EMPTY : this.tool)) {
            this.got += drop.getCount();
            this.who.gained(this.task, drop);
            this.keep(drop);
        }
        level.destroyBlock(at, false, this.who);
    }

    // ---- ore, wherever it shows

    /** where to stand for the block that they are after */
    private Rock.@Nullable Spot spot;
    @Nullable
    private BlockPos target;
    /** from where the next step of a way through the rock is dug */
    @Nullable
    private BlockPos step;
    private int looks, helps, waited;

    /** Those of a player mine with their eyes open; strangers have looked for their way before. */
    private boolean mines() {
        return !this.listed && (this.task == Task.ORE || this.task == Task.DIG);
    }

    private void next(@Nullable BlockPos failed) {
        if (failed != null) this.bad.add(failed);
        this.lower();
        this.target = null;
        this.spot = null;
        this.step = null;
    }

    @Nullable
    private BlockPos sought;

    /** Goes after one block of ore, wherever it is, through the rock if need be. @return whether they are still at it */
    boolean fetch(ServerLevel level, BlockPos at) {
        if (!at.equals(this.sought)) {
            this.lower();
            this.sought = this.target = at;
            this.spot = null;
            this.step = null;
            this.looks = this.helps = this.waited = 0;
        }
        if (this.target != null) this.mine(level, this.target);
        if (this.target != null) return true;
        this.sought = null;
        this.bad.remove(at);
        return false;
    }

    /** Goes to where the block can be seen, takes away what is before it, and digs a way to it if there is none. */
    private void mine(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (state.isAir() || this.bad.contains(at) || this.task == Task.ORE && !this.wanted(level, at, state) || !Rock.mine(level, at, state) && !(this.task == Task.DIG && !state.hasBlockEntity()) || !this.who.may(level, at)) {
            this.next(null);
            return;
        }
        if (this.pause > 0) return;
        Vec3 middle = Vec3.atCenterOf(at), eye = this.who.getEyePosition();
        boolean near = eye.distanceTo(middle) <= Rock.REACH && !(this.who.getY() > at.getY() + 0.9 && this.who.getBoundingBox().inflate(0.02).intersects(new net.minecraft.world.phys.AABB(at).expandTowards(0, 0.5, 0)));
        BlockPos before = near ? Rock.first(level, this.who, eye, at) : null;
        // seen past a corner from the middle of the place: a hand's breadth beside it the corner is in the way
        if (near && !before.equals(at) && this.spot != null && this.spot.sees() && this.who.stride.idle() && Vec3.atBottomCenterOf(this.spot.at()).subtract(this.who.position()).horizontalDistance() < 0.3) before = at;
        if (near && (before.equals(at) || this.spot != null && this.who.stride.idle() && this.clears(level, before))) {
            if (!this.who.stride.idle()) this.who.stride.stop();
            this.hit(level, before, at);
            return;
        }
        if (this.step != null) {
            if (this.burrow(level, this.step, at)) return;
            this.step = null;
            if (this.target == null) return;
        }
        if (this.spot == null) {
            List<BlockPos> floor = Ground.around(level, this.who.blockPosition(), 14, 420);
            this.spot = Rock.spot(level, this.who, floor, at);
            if (this.spot == null) {
                // no place from which one gets at it: a way through the rock, if it is not far
                BlockPos from = floor.stream().filter(p -> !(p.getX() == at.getX() && p.getZ() == at.getZ())).min(Comparator.comparingDouble(p -> p.distSqr(at))).orElse(null);
                if (from == null || from.distSqr(at) > 90 || this.looks++ > 9) {
                    this.next(at);
                    return;
                }
                this.step = from;
                this.waited = 0;
                return;
            }
            this.waited = 0;
        }
        Vec3 to = Vec3.atBottomCenterOf(this.spot.at());
        if (to.subtract(this.who.position()).horizontalDistance() < 0.6 && Math.abs(to.y - this.who.getY()) < 1.1) {
            this.who.stride.stop();
            // right into the middle of the place: from there it is seen
            Vec3 way = to.subtract(this.who.position());
            if (way.horizontalDistance() > 0.1 && this.waited < 30) this.who.feet.step(way, Math.min(Stride.WALK, 0.04 + way.horizontalDistance() * 0.3));
            // the place is right, and still it cannot be seen, nor be laid open
            if (++this.waited > 34) this.next(at);
            return;
        }
        this.who.act(Act.IDLE);
        this.who.stride.go(to, Stride.WALK * 1.15, 0);
        if (++this.waited > 200 || this.waited > 40 && this.who.stride.idle()) this.next(at);
    }

    /** What is before the ore may go too, but not without end. */
    private boolean clears(ServerLevel level, BlockPos before) {
        BlockState state = level.getBlockState(before);
        return this.helps < 5 && Rock.mine(level, before, state) && !Rock.carries(level, before, this.who) && (this.crew == null || !this.crew.holds(before));
    }

    private void hit(ServerLevel level, BlockPos before, BlockPos at) {
        String what = Rock.seal(level, this.who, before, _ -> false);
        if (what != null) {
            if (what.isEmpty()) this.breathe(6);
            else {
                this.say("work." + what);
                this.next(at);
            }
            return;
        }
        switch (this.strike(level, before)) {
            case DONE -> {
                this.breathe(5);
                if (before.equals(at)) this.next(null);
                else this.helps++;
            }
            case HARD -> {
                if (this.who.getRandom().nextInt(3) == 0) this.say("work.hard");
                this.next(at);
            }
            case TOOL -> {
                if (this.crew != null) this.crew.quits(this.who, "pick");
                else this.finish("work.pick");
            }
            case GOES -> this.waited = 0;
        }
    }

    /** The next step of a way through the rock, two blocks high, a step up or down if it has to be. @return whether it is still being dug */
    private boolean burrow(ServerLevel level, BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ(), dy = to.getY() - from.getY();
        Direction d = Math.abs(dx) >= Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        int rises = dy > 2 ? 1 : dy < -1 ? -1 : 0;
        BlockPos feet = from.relative(d).above(rises);
        Vec3 stand = Vec3.atBottomCenterOf(from);
        if (stand.subtract(this.who.position()).horizontalDistance() > 0.7 || Math.abs(stand.y - this.who.getY()) > 1.1) {
            this.who.stride.go(stand, Stride.WALK * 1.15, 0);
            if (++this.waited > 200) this.next(to);
            return this.target != null;
        }
        if (!this.who.stride.idle()) this.who.stride.stop();
        List<BlockPos> dig = new ArrayList<>(List.of(feet.above(), feet));
        if (rises > 0) dig.addFirst(from.above(2));
        else if (rises < 0) dig.addFirst(feet.above(2));
        // nobody digs a hole to fall through
        if (level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()) {
            this.next(to);
            return false;
        }
        for (BlockPos p : dig) {
            BlockState state = level.getBlockState(p);
            if (Rock.open(level, p, state)) continue;
            if (!Rock.mine(level, p, state) || Rock.wet(state) || Rock.carries(level, p, this.who) || this.crew != null && this.crew.holds(p)) this.next(to);
            else this.hit(level, p, to);
            return this.target != null;
        }
        return false;
    }

    private boolean sees(ServerLevel level, Vec3 to) {
        var hit = level.clip(new net.minecraft.world.level.ClipContext(this.who.getEyePosition(), to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this.who));
        return hit.getBlockPos().equals(BlockPos.containing(to)) || hit.getLocation().distanceToSqr(to) < 1;
    }

    /** The best thing for it out of the pack, or a plain one of one's own. */
    private ItemStack best(BlockState state) {
        ItemStack best = null;
        float fast = 1;
        var pack = this.soul().pack;
        for (int i = 0; i < pack.getContainerSize(); i++) {
            ItemStack stack = pack.getItem(i);
            float speed = stack.getDestroySpeed(state) + (stack.isCorrectToolForDrops(state) ? 0.5F : 0);
            if (speed > fast) {
                fast = speed;
                best = stack;
            }
        }
        ItemStack weapon = this.soul().gear.getItem(Soul.WEAPON);
        if (weapon.getDestroySpeed(state) > fast) best = weapon;
        if (best != null) return best;
        return new ItemStack(state.is(BlockTags.MINEABLE_WITH_AXE) ? Items.IRON_AXE : state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? Items.IRON_SHOVEL : state.is(BlockTags.MINEABLE_WITH_HOE) || state.getBlock() instanceof CropBlock ? Items.IRON_HOE : Items.IRON_PICKAXE);
    }

    private void dig(ServerLevel level, BlockPos at, BlockState state, Vec3 middle) {
        if (this.stage < 0) {
            ItemStack tool = this.best(state);
            if (state.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(state)) {
                this.bad.add(at);
                this.work = null;
                if (this.who.getRandom().nextInt(3) == 0) this.say("work.hard");
                return;
            }
            if (this.tool == null || !ItemStack.isSameItem(this.tool, tool)) {
                this.tool = tool;
                this.who.dress();
            }
            this.stage = 0;
        }
        this.who.getLookControl().setLookAt(middle);
        this.who.turn(middle, 20);
        this.who.act(this.task == Task.CROPS ? Act.PICK_UP : Act.IDLE);
        if (this.who.tickCount % 6 == 0) this.who.swingForAttack(InteractionHand.MAIN_HAND);
        if (this.who.tickCount % 5 == 0) state.getSounds(level).hitSound().ifPresent(h -> this.who.playSound(h.value(), 0.4F, 0.8F));
        float hard = state.getDestroySpeed(level, at);
        if (hard < 0) {
            this.bad.add(at);
            this.work = null;
            return;
        }
        this.done += this.who.zeal() * (hard == 0 ? 0.25F : Math.max(1, this.tool.getDestroySpeed(state)) * (1 + this.soul().level * 0.02F) / hard / 30);
        int stage = Math.min(9, (int) (this.done * 10));
        if (stage != this.stage) {
            this.stage = stage;
            level.destroyBlockProgress(this.who.getId(), at, stage);
        }
        if (this.done < 1) return;
        level.destroyBlockProgress(this.who.getId(), at, -1);
        List<ItemStack> drops = Block.getDrops(state, level, at, level.getBlockEntity(at), this.who, this.tool);
        ItemStack plant = ItemStack.EMPTY;
        int times = this.who.battle.repertoire.plenty(state);
        for (ItemStack drop : drops) {
            if (plant.isEmpty() && drop.getItem() instanceof BlockItem item && (state.getBlock() instanceof CropBlock && item.getBlock() == state.getBlock() || state.is(Blocks.NETHER_WART) && drop.is(Items.NETHER_WART))) plant = drop.split(1);
            if (times > 1) drop.setCount(Math.min(drop.getMaxStackSize(), drop.getCount() * times));
            this.got += drop.getCount();
            this.who.gained(this.task, drop);
            this.keep(drop);
        }
        level.destroyBlock(at, false, this.who);
        if (!plant.isEmpty()) level.setBlock(at, state.getBlock().defaultBlockState(), 3);
        if (this.task == Task.WOOD) this.plant(level, at);
        this.work = null;
        this.stage = -1;
        this.done = 0;
    }

    /** A young tree where the old one stood, if there is one in the pack. */
    void plant(ServerLevel level, BlockPos at) {
        if (!Ground.earth(level.getBlockState(at.below())) || !level.getBlockState(at).isAir()) return;
        var pack = this.soul().pack;
        for (int i = 0; i < pack.getContainerSize(); i++) if (pack.getItem(i).getItem() instanceof BlockItem item && item.getBlock() instanceof SaplingBlock sapling && sapling.defaultBlockState().canSurvive(level, at)) {
            level.setBlock(at, sapling.defaultBlockState(), 3);
            pack.getItem(i).shrink(1);
            return;
        }
    }

    // ---- at home

    /** Whether something is ripe around there. */
    static boolean ripe(ServerLevel level, BlockPos home) {
        for (BlockPos p : BlockPos.betweenClosed(home.offset(-WIDE, -4, -WIDE), home.offset(WIDE, 4, WIDE))) if (level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof CropBlock crop && crop.isMaxAge(level.getBlockState(p))) return true;
        return false;
    }

    /** The closest chest or barrel. */
    @Nullable
    static BlockPos chest(ServerLevel level, BlockPos home) {
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(home.offset(-8, -3, -8), home.offset(8, 4, 8))) if (level.isLoaded(p) && (level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity || level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity) && (best == null || p.distSqr(home) < best.distSqr(home))) best = p.immutable();
        return best;
    }

    private static boolean harvest(ItemStack s) {
        return s.is(Items.WHEAT) || s.is(Items.CARROT) || s.is(Items.POTATO) || s.is(Items.BEETROOT) || s.is(Items.PUMPKIN) || s.is(Items.MELON_SLICE) || s.is(Items.WHEAT_SEEDS) || s.is(Items.BEETROOT_SEEDS) || s.is(Items.NETHER_WART);
    }

    /** Has more of the harvest than they need themselves. */
    boolean laden() {
        return this.count(Chores::harvest) > 12;
    }

    /** Puts the harvest away. */
    void store(ServerLevel level, BlockPos at) {
        if (!(level.getBlockEntity(at) instanceof net.minecraft.world.Container box)) return;
        var pack = this.soul().pack;
        for (int i = 0; i < pack.getContainerSize(); i++) if (harvest(pack.getItem(i))) pack.setItem(i, net.minecraft.world.level.block.entity.HopperBlockEntity.addItem(null, box, pack.getItem(i).copy(), null));
        this.who.swingForAttack(InteractionHand.MAIN_HAND);
        level.playSound(null, at, SoundEvents.BARREL_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 0.5F, 1);
    }

    // ---- fire

    private void cook(ServerLevel level) {
        int t = this.who.tickCount;
        if (this.work == null) {
            for (BlockPos p : BlockPos.betweenClosed(this.who.blockPosition().offset(-9, -3, -9), this.who.blockPosition().offset(9, 4, 9))) {
                BlockState state = level.getBlockState(p);
                boolean fire = state.getBlock() instanceof AbstractFurnaceBlock || state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT);
                if (fire && (this.work == null || p.distToCenterSqr(this.who.position()) < this.work.distToCenterSqr(this.who.position()))) this.work = p.immutable();
            }
            this.craft();
            if (this.work == null) {
                this.finish(this.got > 0 ? "work.done" : "work.fire");
                return;
            }
            this.since = this.cooking = t;
        }
        Vec3 middle = Vec3.atCenterOf(this.work);
        if (middle.distanceToSqr(this.who.position()) > 5.5) {
            if (t - this.since > 200) this.finish("work.fire");
            else this.who.stride.go(Vec3.atBottomCenterOf(this.work), Stride.WALK, 1);
            return;
        }
        this.who.stride.stop();
        this.who.turn(middle, 20);
        this.who.getLookControl().setLookAt(middle);
        this.who.act(Act.STIR);
        if (t % 12 == 0) level.sendParticles(ParticleTypes.SMOKE, middle.x, middle.y + 0.7, middle.z, 2, 0.1, 0.1, 0.1, 0.01);
        if (t < this.cooking) return;
        this.cooking = t + 24;
        boolean furnace = level.getBlockState(this.work).getBlock() instanceof AbstractFurnaceBlock;
        var pack = this.soul().pack;
        for (int i = 0; i < pack.getContainerSize(); i++) {
            ItemStack raw = pack.getItem(i);
            if (raw.isEmpty()) continue;
            var input = new SingleRecipeInput(raw);
            ItemStack out = furnace && !raw.has(DataComponents.FOOD) && !raw.is(ItemTags.LOGS) ? level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level).map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY)
                    : raw.has(DataComponents.FOOD) ? level.recipeAccess().getRecipeFor(RecipeType.CAMPFIRE_COOKING, input, level).map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
            if (out.isEmpty() || raw.isDamageableItem()) continue;
            if (furnace && !this.fuel(level)) {
                this.finish("work.fuel");
                return;
            }
            raw.shrink(1);
            this.got++;
            this.keep(out.copy());
            level.playSound(null, this.work, SoundEvents.SMOKER_SMOKE, net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 1);
            return;
        }
        this.finish(this.got > 0 ? "work.done" : "work.nothing");
    }

    private int heat;

    /** One lump of coal is enough for eight things. */
    private boolean fuel(ServerLevel level) {
        if (this.heat-- > 0) return true;
        int i = this.find(s -> s.is(ItemTags.COALS));
        if (i < 0) i = this.find(s -> s.is(ItemTags.PLANKS) || s.is(ItemTags.LOGS));
        if (i < 0) {
            this.heat = 0;
            return false;
        }
        boolean coal = this.soul().pack.getItem(i).is(ItemTags.COALS);
        this.soul().pack.getItem(i).shrink(1);
        this.heat = coal ? 7 : 0;
        return true;
    }

    private int find(Predicate<ItemStack> what) {
        var pack = this.soul().pack;
        for (int i = 0; i < pack.getContainerSize(); i++) if (!pack.getItem(i).isEmpty() && what.test(pack.getItem(i))) return i;
        return -1;
    }

    private int count(Predicate<ItemStack> what) {
        int n = 0;
        var pack = this.soul().pack;
        for (int i = 0; i < pack.getContainerSize(); i++) if (what.test(pack.getItem(i))) n += pack.getItem(i).getCount();
        return n;
    }

    private void use(Predicate<ItemStack> what, int n) {
        var pack = this.soul().pack;
        for (int i = 0; i < pack.getContainerSize() && n > 0; i++) if (what.test(pack.getItem(i))) n -= pack.getItem(i).split(n).getCount();
    }

    /** Bread of the wheat, torches of coal and wood, arrows of flint and feathers. */
    private void craft() {
        int bread = this.count(s -> s.is(Items.WHEAT)) / 3;
        if (bread > 0) {
            this.use(s -> s.is(Items.WHEAT), bread * 3);
            this.keep(new ItemStack(Items.BREAD, Math.min(64, bread)));
            this.got += bread;
        }
        if (this.count(s -> s.is(Items.TORCH)) < 32 && this.torches()) this.got++;
        int arrows = Math.min(16, Math.min(this.count(s -> s.is(Items.FLINT)), Math.min(this.count(s -> s.is(Items.FEATHER)), this.sticks())));
        if (arrows > 0) {
            this.use(s -> s.is(Items.FLINT), arrows);
            this.use(s -> s.is(Items.FEATHER), arrows);
            this.useSticks(arrows);
            this.keep(new ItemStack(Items.ARROW, arrows * 4));
            this.got += arrows;
        }
    }

    private int sticks() {
        return this.count(s -> s.is(Items.STICK)) + this.count(s -> s.is(ItemTags.PLANKS)) * 2 + this.count(s -> s.is(ItemTags.LOGS)) * 8;
    }

    private void useSticks(int n) {
        while (this.count(s -> s.is(Items.STICK)) < n) {
            if (this.count(s -> s.is(ItemTags.PLANKS)) > 0) {
                this.use(s -> s.is(ItemTags.PLANKS), 1);
                this.keep(new ItemStack(Items.STICK, 2));
            } else {
                this.use(s -> s.is(ItemTags.LOGS), 1);
                this.keep(new ItemStack(Items.STICK, 8));
            }
        }
        this.use(s -> s.is(Items.STICK), n);
    }

    private boolean torches() {
        int n = Math.min(4, Math.min(this.count(s -> s.is(ItemTags.COALS)), this.sticks()));
        if (n <= 0) return false;
        this.use(s -> s.is(ItemTags.COALS), n);
        this.useSticks(n);
        this.keep(new ItemStack(Items.TORCH, n * 4));
        return true;
    }

    // ---- light

    private void lights(ServerLevel level, @Nullable ServerPlayer lead) {
        BlockPos at = BlockPos.containing(this.who.getEyePosition());
        int block = level.getBrightness(LightLayer.BLOCK, at), sky = level.getBrightness(LightLayer.SKY, at);
        // a torch that is held lights the place where it is held (in the Echo): that is no reason to put it away
        if (this.dark && block >= 7) for (BlockPos q : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) if (level.getBlockState(q).getBlock() instanceof net.minecraft.world.level.block.AirBlock && level.getBlockState(q).getLightEmission() > 0) {
            block = 0;
            break;
        }
        boolean dark = block < 7 && sky - level.getSkyDarken() < 5 && !this.who.isUnderWater(), quiet = lead != null && lead.isCrouching();
        if ((dark && !quiet) != this.dark) {
            this.dark = dark && !quiet;
            this.who.dress();
        }
        if (!this.soul().lights || quiet || block > 4 || sky > 3 || !this.who.onGround() || Property.owned(level, this.who.blockPosition()) || !this.who.may(level, this.who.blockPosition())) return;
        BlockPos feet = this.who.blockPosition();
        if (!level.getBlockState(feet).isAir() || !Blocks.TORCH.defaultBlockState().canSurvive(level, feet)) return;
        int i = this.find(s -> s.is(Items.TORCH));
        if (i < 0 && this.torches()) i = this.find(s -> s.is(Items.TORCH));
        if (i < 0) {
            this.soul().lights = false;
            this.say("work.torches");
            return;
        }
        this.soul().pack.getItem(i).shrink(1);
        level.setBlock(feet, Blocks.TORCH.defaultBlockState(), 3);
        this.who.placed(feet);
        Blocks.TORCH.defaultBlockState().getSounds(level).placeSound().ifPresent(h -> level.playSound(null, feet, h.value(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1));
        this.who.swingForAttack(InteractionHand.MAIN_HAND);
    }

    /** In a few words, for the screens. */
    Component doing() {
        return Component.translatable("bond.dragon_realms.task." + this.task.name().toLowerCase(java.util.Locale.ROOT));
    }

    dragonrealms.people.Busy busyWith() {
        return switch (this.task) {
            case WOOD -> dragonrealms.people.Busy.FELL;
            case ORE, MINE -> dragonrealms.people.Busy.MINE;
            case DIG -> dragonrealms.people.Busy.DIG;
            case CROPS -> dragonrealms.people.Busy.CROPS;
            case LOOT -> dragonrealms.people.Busy.FETCH;
            case COOK -> dragonrealms.people.Busy.COOK;
            case STONE -> dragonrealms.people.Busy.QUARRY;
            case TUNNEL -> dragonrealms.people.Busy.TUNNEL;
            case NONE -> dragonrealms.people.Busy.NOTHING;
        };
    }

    /** How many things they have got with this so far. */
    int got() {
        return this.crew != null ? this.crew.got() : this.got;
    }

    Task task() {
        return this.task;
    }
}
