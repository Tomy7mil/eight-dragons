package dragonrealms.roam;

import dragonheroes.Chimes;
import dragonrealms.bond.Stride;
import dragonrealms.crime.Law;
import dragonrealms.crime.Worth;
import dragonrealms.people.Act;
import dragonrealms.people.Busy;
import dragonrealms.people.Deed;
import dragonrealms.people.Folks;
import dragonrealms.people.Minds;
import dragonrealms.people.Said;
import dragonrealms.people.Trait;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import dragonrealms.roam.RoamNet.Mark;
import dragonrealms.roam.RoamNet.Phase;
import dragonrealms.roam.RoamNet.Sort;
import dragonrealms.roam.RoamNet.Tone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;

/**
 * An outing with players in it. Everybody knows at any time what the others are at and what there is to do: each player has a part of their own, with the things for it marked;
 * they are told what it is about, asked now and then, thanked, waited for, and in the end somebody says how it went and what could come next.
 */
final class Outing {
    /** What they ask on the way. */
    enum Kind {
        /** the long way or the short one */
        FORK,
        /** enough, or some more of it although something has heard them */
        RISK,
        /** by the fire: who has something to eat? */
        SUPPER,
        /** a bag on the road, with a name on it */
        SACK,
        /** it is over: and now? */
        NEXT
    }

    /** @param act what comes of it; null: only to be seen */
    record Choice(Component label, Component hint, boolean open, Consumer<ServerPlayer> act) {
        Choice(Component label, Consumer<ServerPlayer> act) {
            this(label, Component.empty(), true, act);
        }
    }

    /** One question. If it is for all, the first answer counts. */
    record Asked(int id, Kind kind, List<Choice> choices, int until, boolean all) {
    }

    /** One player. */
    static final class One {
        final UUID id;
        /** the part that they have been asked for */
        int quota;
        /** what is theirs to take now, and the foot of it */
        final List<BlockPos> blocks = new ArrayList<>();
        /** the top of the tree, out of reach */
        final List<BlockPos> top = new ArrayList<>();
        @Nullable
        BlockPos base;
        int prey = -1;
        /** where they are to have a look, or to stand guard */
        @Nullable
        BlockPos spot;
        int there;
        /** whether something of the tree is gone already */
        boolean begun;
        /** tick of the last step forward */
        int moved;
        /** too long nothing: the others have done it */
        boolean excused;
        int slain, healed, gave;
        private int thanked = -1000, called = -1000;
        /** ticks of a fight while a question was open: nobody has to answer then */
        int held;
        @Nullable
        Asked asked;
        /** what they thought of the player before */
        final Map<Long, Integer> before = new HashMap<>();

        One(UUID id) {
            this.id = id;
        }

        void clear() {
            this.blocks.clear();
            this.top.clear();
            this.base = null;
            this.begun = false;
            this.prey = -1;
            this.spot = null;
            this.there = 0;
        }

        boolean busy() {
            return !this.blocks.isEmpty() || !this.top.isEmpty() || this.prey >= 0 || this.spot != null;
        }
    }

    /** The rest of a tree that a player has cut. */
    private static final class Falls {
        final List<BlockPos> logs = new ArrayList<>(), leaves = new ArrayList<>();
        final BlockPos base;
        final Block kind;
        final UUID who;
        boolean bare;

        Falls(BlockPos base, Block kind, UUID who) {
            this.base = base;
            this.kind = kind;
            this.who = who;
        }
    }

    private static int numbers = 1;

    private final Guide g;
    private final Party p;
    private final ServerLevel level;
    private final Map<UUID, One> ones = new LinkedHashMap<>();
    private final List<Falls> falls = new ArrayList<>();
    private final Set<Kind> done = EnumSet.noneOf(Kind.class);
    private final RandomSource dice;
    private int since, asks, paused, noise;
    /** what comes on top when it is shared, for those who have dared something */
    private int finds;
    /** it is over and they stand together: until which tick */
    private int parting;
    /** what they have been out for */
    private Purpose was;
    @Nullable
    Mob beast;
    private List<Mob> foes = List.of();

    Outing(Guide g) {
        this.g = g;
        this.p = g.party;
        this.level = g.level;
        this.dice = g.level.getRandom();
        this.since = this.asks = g.now();
        this.was = this.p.purpose;
        // they have been together since before the bodies went
        for (UUID id : this.p.fellows.keySet()) this.one(id);
    }

    One one(UUID id) {
        return this.ones.computeIfAbsent(id, i -> {
            One one = new One(i);
            one.quota = this.p.asked.getOrDefault(i, 0);
            one.moved = this.g.now();
            return one;
        });
    }

    void gone(UUID id) {
        One one = this.ones.remove(id);
        if (one == null) return;
        Integer asked = this.p.asked.remove(id);
        // what was asked of who has gone is not asked of the others
        if (asked != null) this.p.need = Math.max(1, this.p.need - Math.max(0, asked - this.p.fellows.getOrDefault(id, 0)));
        if (one.asked != null && this.level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) Fellows.send(player, RoamNet.Question.NOTHING);
    }

    void close() {
        if (this.beast != null && this.beast.isAlive()) this.beast.discard();
        for (UUID id : this.ones.keySet()) if (this.level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player && !player.hasDisconnected()) {
            if (this.ones.get(id).asked != null) Fellows.send(player, RoamNet.Question.NOTHING);
            Fellows.near(player, RoamNet.Near.NOTHING);
        }
        // what hangs in the air comes down at once
        for (Falls f : this.falls) for (BlockPos at : f.logs) if (this.level.isLoaded(at) && this.level.getBlockState(at).is(net.minecraft.tags.BlockTags.LOGS)) this.level.destroyBlock(at, true);
        this.falls.clear();
    }

    /** Those who are here, the closest to the one who leads first. */
    List<ServerPlayer> here(double range) {
        List<ServerPlayer> all = new ArrayList<>();
        if (this.g.head == null) return all;
        for (UUID id : this.p.fellows.keySet()) if (this.level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player && player.level() == this.level && player.isAlive() && player.distanceToSqr(this.g.head) < range * range) all.add(player);
        all.sort(Comparator.comparingDouble(x -> x.distanceToSqr(this.g.head)));
        return all;
    }

    private static String name(ServerPlayer player) {
        return player.getGameProfile().name();
    }

    // ---- it begins

    private static int quota(Purpose purpose) {
        return switch (purpose) {
            case WOOD -> 8;
            case MINE -> 4;
            case HUNT -> 5;
            case GATHER -> 6;
            case DELVE, EXPLORE -> 2;
            default -> 0;
        };
    }

    private static String id(Purpose purpose) {
        return purpose.name().toLowerCase(Locale.ROOT);
    }

    /** Somebody comes along: what it is about, how long it takes, what there is to do and what comes of it. */
    void join(ServerPlayer player, boolean speaks) {
        this.was = this.p.purpose;
        One one = this.one(player.getUUID());
        one.moved = this.g.now();
        for (Wanderer w : this.g.folk) one.before.put(w.soul(), Minds.own(player, w.soul()));
        this.ask(player);
        Wanderer who = this.g.head;
        if (who == null || !speaks) return;
        this.tellWhat(player, who);
        this.since = this.asks = this.g.now();
    }

    /** A part of one's own. */
    private void ask(ServerPlayer player) {
        One one = this.one(player.getUUID());
        if (this.p.goal != null || this.p.asked.containsKey(player.getUUID())) return;
        one.quota = quota(this.p.purpose);
        if (one.quota == 0) return;
        this.p.asked.put(player.getUUID(), one.quota);
        this.p.need += one.quota;
    }

    private void tellWhat(ServerPlayer player, Wanderer who) {
        Meetings m = this.g.meetings;
        One one = this.one(player.getUUID());
        String name = name(player);
        if (this.p.goal != null) {
            m.later(20, who, Speech.any(who, "tell.escort", name, this.p.goal.name(), Math.round(this.p.flat(this.p.goal.centre()) / 10) * 10), Act.POINT);
            m.later(100, who, Speech.any(who, "tell.escort.part", name, pay(this.p)), null);
            return;
        }
        if (one.quota == 0) return;
        String purpose = id(this.p.purpose);
        m.later(20, who, Speech.any(who, "tell." + purpose, name, this.p.need), Act.POINT);
        m.later(100, who, Speech.any(who, "tell." + purpose + ".part", name, one.quota), null);
        m.later(185, who, Speech.any(who, "tell.share", name), null);
        ItemStack tool = this.lends(player);
        if (!tool.isEmpty()) {
            m.later(140, who, Speech.any(who, "tell.tool", name, tool.getHoverName()), Act.WAVE);
            Folks.give(player, tool);
        }
    }

    /** Nobody fells a tree with the fingernails. */
    private ItemStack lends(ServerPlayer player) {
        var tag = this.p.purpose == Purpose.WOOD ? ItemTags.AXES : this.p.purpose == Purpose.MINE ? ItemTags.PICKAXES : null;
        if (tag == null) return ItemStack.EMPTY;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (player.getInventory().getItem(i).is(tag)) return ItemStack.EMPTY;
        return new ItemStack(this.p.purpose == Purpose.WOOD ? Items.STONE_AXE : Items.IRON_PICKAXE);
    }

    static int pay(Party p) {
        return p.goal == null ? 0 : Math.clamp(4 + (int) (Math.hypot(p.from.getX() - p.goal.centre().getX(), p.from.getZ() - p.goal.centre().getZ()) / 90), 5, 24);
    }

    // ---- what the players do

    int mine(UUID id) {
        return this.p.fellows.getOrDefault(id, 0);
    }

    /** How much the others leave for the players. */
    int left() {
        int n = 0;
        for (One one : this.ones.values()) if (!one.excused) n += Math.max(0, one.quota - this.mine(one.id));
        return n;
    }

    /** Whether the others have done their part and only wait. */
    boolean spares() {
        return this.p.tally(Party.Tally.GOT) + this.left() + (this.g.work == null ? 0 : this.g.work.coming()) >= this.p.need;
    }

    void helped(ServerPlayer player, int much) {
        One one = this.one(player.getUUID());
        int before = this.mine(player.getUUID()) - much, now = before + much;
        one.moved = this.g.now();
        one.excused = false;
        if (one.quota > 0 && before < one.quota && now >= one.quota) {
            Chimes.tell(player, Chimes.TRUST_UP);
            this.thanks(player, "praise.done", true);
        } else {
            this.level.playSound(null, player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 0.9F + 0.05F * Math.min(12, now));
            if (before / 4 != now / 4) this.thanks(player, "praise." + id(this.p.purpose), false);
        }
    }

    /** Whoever is closest says something nice, not every time. */
    void thanks(ServerPlayer player, String key, boolean sure) {
        One one = this.one(player.getUUID());
        if (!sure && this.g.now() - one.thanked < 440) return;
        Wanderer who = null;
        for (Wanderer w : this.g.folk) if (w.awake() && !w.down() && w.distanceToSqr(player) < 22 * 22 && (who == null || w.distanceToSqr(player) < who.distanceToSqr(player))) who = w;
        if (who == null) return;
        one.thanked = this.g.now();
        Said.tell(who, Speech.any(who, key, name(player)));
        who.getLookControl().setLookAt(player, 40, 40);
        if (who.doing() == null && who.stride.idle() && !who.battle.on()) who.begin(new Work.Stands(sure ? Act.CHEER : Act.WAVE, 30));
        Minds.like(player, who.soul(), 1, "company");
        this.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY(1), who.getZ(), 4, 0.3, 0.4, 0.3, 0);
    }

    /** A player has taken a block out of the world. */
    void broke(ServerPlayer player, BlockPos at, BlockState state) {
        boolean counts = switch (this.p.purpose) {
            case WOOD -> state.is(net.minecraft.tags.BlockTags.LOGS);
            case MINE -> state.is(net.neoforged.neoforge.common.Tags.BlockItems.ORES.block());
            case GATHER -> Work.Gather.herb(state);
            default -> false;
        };
        if (!counts || this.placed.remove(at.asLong())) return;
        // what gives nothing without shears goes into the basket all the same
        if (this.p.purpose == Purpose.GATHER && (state.is(net.minecraft.world.level.block.Blocks.SHORT_GRASS) || state.is(net.minecraft.world.level.block.Blocks.FERN)) && !player.isCreative()) Block.popResource(this.level, at, new ItemStack(state.getBlock()));
        for (One one : this.ones.values()) if (one.blocks.remove(at)) {
            one.begun = true;
            if (one.blocks.isEmpty() && this.p.purpose == Purpose.WOOD) this.drop(one, state.getBlock());
        }
        Fellows.helped(player, 1);
    }

    /** What hangs up there comes down, and somebody plants a young one. */
    private void drop(One one, Block kind) {
        if (one.base == null) return;
        Falls f = new Falls(one.base, kind, one.id);
        f.logs.addAll(one.blocks);
        f.logs.addAll(one.top);
        this.falls.add(f);
        one.clear();
    }

    /** what players have put there themselves since they came along: nobody gets thanked for that */
    private final it.unimi.dsi.fastutil.longs.LongOpenHashSet placed = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();

    void put(BlockPos at) {
        this.placed.add(at.asLong());
    }

    /** One of those that attack them, or somebody of the road, has been brought down by a player. */
    void slew(ServerPlayer player, LivingEntity dead) {
        if (!(dead instanceof Enemy)) return;
        this.one(player.getUUID()).slain++;
        this.p.count(Party.Tally.SLAIN, 1);
        if (this.foes.contains(dead)) this.thanks(player, "praise.fight", false);
    }

    /** Something to eat or to drink for one of them who bleeds. @return whether it was that */
    boolean heals(ServerPlayer player, Wanderer who) {
        ItemStack held = player.getMainHandItem();
        if (who.down() || who.getHealth() > who.getMaxHealth() * 0.75F || held.isEmpty()) return false;
        boolean potion = Plea.cures(held);
        if (!potion && !(held.has(DataComponents.FOOD) && held.get(DataComponents.FOOD).nutrition() >= 3) || held.is(Items.ENCHANTED_GOLDEN_APPLE)) return false;
        who.heal(who.getMaxHealth() * (potion ? 0.5F : 0.3F));
        if (!player.isCreative()) held.shrink(1);
        this.level.playSound(null, who, potion ? SoundEvents.GENERIC_DRINK.value() : SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 0.7F, 1);
        this.level.sendParticles(ParticleTypes.HEART, who.getX(), who.getY(1.05), who.getZ(), 5, 0.3, 0.2, 0.3, 0);
        this.aided(player, who);
        return true;
    }

    /** One of them is better because of a player. */
    void aided(ServerPlayer player, Wanderer who) {
        this.one(player.getUUID()).healed++;
        Minds.like(player, who.soul(), 5, "aid");
        Said.tell(who, Speech.any(who, "praise.aid", name(player)));
        Chimes.tell(player, Chimes.TRUST_UP);
    }

    // ---- words

    void word(ServerPlayer player, RoamNet.Word word, @Nullable Entity at) {
        Wanderer who = this.g.head;
        if (who == null) return;
        switch (word) {
            case NOW -> {
                // the closest one who has a mouth free
                for (Wanderer w : this.g.folk) if (w.awake() && w.distanceToSqr(player) < who.distanceToSqr(player) - 16) who = w;
                RoamNet.Panel panel = this.panel(player, this.one(player.getUUID()));
                Said.tell(who, panel.what());
                who.getLookControl().setLookAt(player, 60, 60);
                if (who.distanceToSqr(player) > 26 * 26) Speech.tell(player, "now.shout", 0xE8D8A8, who.bond() == null ? "" : who.bond().shortName(), panel.what());
            }
            case WAIT -> {
                if (this.paused > this.g.now()) {
                    this.paused = 0;
                    Said.tell(who, Speech.any(who, "wait.on", name(player)));
                    return;
                }
                if (this.g.fights()) return;
                this.paused = this.g.now() + 1200;
                if (this.p.stage != Party.Stage.CAMP && this.p.stage != Party.Stage.WORK) this.g.stop();
                Said.tell(who, Speech.any(who, "wait.yes", name(player)));
            }
            case HELP -> {
                LivingEntity foe = at instanceof LivingEntity e && this.hits(e) ? e : null;
                if (foe == null) {
                    double best = 24 * 24;
                    for (Mob mob : this.level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24, 10, 24), m -> m.isAlive() && (m.getTarget() == player || m instanceof Enemy && m.getTarget() != null) && this.hits(m))) if (mob.distanceToSqr(player) < best) {
                        best = mob.distanceToSqr(player);
                        foe = mob;
                    }
                }
                if (foe == null) {
                    Said.tell(who, Speech.any(who, "help.none", name(player)));
                    return;
                }
                Said.tell(who, Speech.any(who, "help.yes", name(player)));
                for (Wanderer w : this.g.folk) if (!w.down() && w.distanceToSqr(foe) < 48 * 48) w.battle.order(foe);
            }
            case GIVE -> this.give(player, who);
            case LEAVE -> {
                Said.tell(who, Speech.any(who, "ok.part", name(player)));
                if (who.doing() == null) who.begin(new Work.Stands(Act.WAVE, 50));
                this.part(player);
            }
        }
    }

    /** Monsters and beasts, and nobody's pets. */
    private boolean hits(LivingEntity e) {
        return e.isAlive() && !(e instanceof Player) && !(e instanceof dragonrealms.people.Citizen c && !c.outlaw()) && !(e instanceof dragonrealms.bond.Kindred) && !(e instanceof net.minecraft.world.entity.OwnableEntity pet && pet.getOwnerReference() != null) && this.g.head != null && !this.g.head.friend(e);
    }

    /** What the player has got goes into the bag of all. Only what they are out for, and never anything dear. */
    static boolean common(Purpose purpose, ItemStack stack) {
        if (!stack.isComponentsPatchEmpty()) return false;
        return switch (purpose) {
            case WOOD -> stack.is(ItemTags.LOGS);
            case MINE -> stack.is(net.neoforged.neoforge.common.Tags.Items.RAW_MATERIALS) || stack.is(ItemTags.COALS) || stack.is(Items.REDSTONE) || stack.is(Items.LAPIS_LAZULI);
            case HUNT -> stack.is(ItemTags.MEAT) || stack.is(Items.LEATHER) || stack.is(Items.FEATHER) || stack.is(Items.RABBIT_HIDE);
            case GATHER -> stack.getItem() instanceof net.minecraft.world.item.BlockItem b && b.getBlock().defaultBlockState().is(net.minecraft.tags.BlockTags.SMALL_FLOWERS) || stack.is(Items.RED_MUSHROOM) || stack.is(Items.BROWN_MUSHROOM) || stack.is(Items.SWEET_BERRIES);
            default -> false;
        };
    }

    private void give(ServerPlayer player, Wanderer who) {
        One one = this.one(player.getUUID());
        int may = Math.max(0, this.mine(player.getUUID()) - one.gave) + (this.p.stage == Party.Stage.WORK || this.p.stage == Party.Stage.GO ? Math.max(0, one.quota - this.mine(player.getUUID())) : 0), n = 0;
        for (int i = 0; i < player.getInventory().getContainerSize() && n < may; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || !common(this.p.purpose, stack)) continue;
            ItemStack given = stack.split(may - n);
            n += given.getCount();
            this.p.load(given);
        }
        if (n == 0) {
            Said.tell(who, Speech.any(who, "give.none", name(player)));
            return;
        }
        one.gave += n;
        this.level.playSound(null, player, SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 1, 0.9F);
        Speech.tell(player, "gave", 0xA8E8A0, n);
        Said.tell(who, Speech.any(who, "give.thanks", name(player)));
        for (Wanderer w : this.g.folk) Minds.like(player, w.soul(), 2 + n / 6, "gave");
        // what had not been seen before counts now
        int more = one.gave - this.mine(player.getUUID());
        if (more > 0) Fellows.helped(player, more);
    }

    /** Leaves in peace, with what is due until now. */
    void part(ServerPlayer player) {
        if (this.g.head != null && this.p.stage != Party.Stage.BACK && this.parting == 0 && this.p.goal == null) {
            List<ItemStack> part = this.share(player);
            for (ItemStack stack : part) Folks.give(player, stack.copy());
            if (!part.isEmpty()) Speech.shared(player, this.p, part);
        }
        for (Wanderer w : this.g.folk) Minds.remember(player, w.soul(), Deed.TRAVELLED);
        Fellows.leave(player, this.p, "part");
    }

    // ---- every tick

    void tick(int t) {
        if (!this.falls.isEmpty() && t % 3 == 0) this.falls.removeIf(this::fall);
        if (t % 10 != 0) return;
        this.look();
        for (UUID id : List.copyOf(this.p.fellows.keySet())) {
            if (!(this.level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) || player.level() != this.level) continue;
            One one = this.one(id);
            if (one.asked == null) one.held = 0;
            else if (!this.foes.isEmpty()) one.held += 10;
            else if (t > one.asked.until + one.held) this.silent(player, one);
            this.check(player, one);
            Fellows.panel(player, this.panel(player, one));
            Fellows.near(player, this.near(player, one));
        }
    }

    /** One log after the other, then the leaves, and a young tree where the old one was. */
    private boolean fall(Falls f) {
        if (!Land.allowed(this.level)) return true;
        while (!f.logs.isEmpty()) {
            BlockPos at = f.logs.removeFirst();
            if (!this.level.isLoaded(at) || !this.level.getBlockState(at).is(net.minecraft.tags.BlockTags.LOGS)) continue;
            this.level.destroyBlock(at, true);
            if (this.level.getServer().getPlayerList().getPlayer(f.who) instanceof ServerPlayer player) Fellows.helped(player, 1);
            return false;
        }
        if (!f.bare) {
            f.bare = true;
            for (BlockPos at : BlockPos.betweenClosed(f.base.offset(-4, 1, -4), f.base.offset(4, 12, 4))) if (this.level.isLoaded(at) && this.level.getBlockState(at).getBlock() instanceof LeavesBlock) f.leaves.add(at.immutable());
            Collections.shuffle(f.leaves);
            BlockState young = Work.Fell.sapling(f.kind);
            if (young != null && this.level.getBlockState(f.base).canBeReplaced() && young.canSurvive(this.level, f.base) && this.level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(f.base).deflate(0.2)).isEmpty()) {
                this.level.setBlock(f.base, young, 3);
                this.level.playSound(null, f.base, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.7F, 0.9F);
            }
        }
        for (int i = 0; i < 6 && !f.leaves.isEmpty(); i++) {
            BlockPos at = f.leaves.removeLast();
            BlockState state = this.level.getBlockState(at);
            if (state.getBlock() instanceof LeavesBlock) state.randomTick(this.level, at, this.dice);
        }
        return f.leaves.isEmpty();
    }

    /** Who is after them. */
    private void look() {
        if (this.g.head == null) return;
        this.foes = this.level.getEntitiesOfClass(Mob.class, this.g.head.getBoundingBox().inflate(26, 10, 26), m -> m.isAlive() && m.getTarget() != null && this.ours(m.getTarget()) && !(m instanceof Wanderer w && w.party == this.p));
        for (ServerPlayer player : this.here(64)) if (player.distanceToSqr(this.g.head) > 20 * 20) for (Mob m : this.level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(16, 8, 16), m -> m.isAlive() && m.getTarget() == player)) if (!this.foes.contains(m)) this.foes.add(m);
    }

    private boolean ours(LivingEntity who) {
        return who instanceof Wanderer w && w.party == this.p || who instanceof ServerPlayer player && this.p.fellow(player.getUUID()) || who instanceof dragonrealms.bond.Companion c && c.getOwnerReference() != null && this.p.fellow(c.getOwnerReference().getUUID());
    }

    /** Is what was given to this player still there? */
    private void check(ServerPlayer player, One one) {
        if (this.p.stage != Party.Stage.WORK || this.parting > 0) {
            // no tree is left with its head in the air
            if (one.begun && this.was == Purpose.WOOD) for (BlockPos at : one.blocks.isEmpty() ? one.top : one.blocks) if (this.level.getBlockState(at).is(net.minecraft.tags.BlockTags.LOGS)) {
                this.drop(one, this.level.getBlockState(at).getBlock());
                break;
            }
            one.clear();
            return;
        }
        one.blocks.removeIf(at -> this.level.isLoaded(at) && !this.fits(this.level.getBlockState(at)));
        if (one.blocks.isEmpty() && !one.top.isEmpty()) this.drop(one, this.level.getBlockState(one.top.getFirst()).getBlock());
        if (one.blocks.isEmpty()) one.base = null;
        if (one.prey >= 0 && !(this.level.getEntity(one.prey) instanceof LivingEntity e && e.isAlive() && e.distanceToSqr(player) < 60 * 60)) one.prey = -1;
        // too far away by now: something else
        if (one.base != null && one.base.distSqr(player.blockPosition()) > 40 * 40) {
            if (this.g.work != null) this.g.work.back(one);
            one.clear();
        }
        if (this.p.purpose == Purpose.MINE && !(this.g.work instanceof Mine mine && mine.gallery != null)) one.spot = null;
        if (one.spot != null && this.p.purpose != Purpose.MINE) {
            boolean stands = Ways.flat(player.position(), one.spot) < 2.2 && Math.abs(player.getY() - one.spot.getY()) < 3;
            one.there = stands ? one.there + 1 : 0;
            if (one.there >= 4) {
                one.spot = null;
                one.there = 0;
                Fellows.helped(player, 1);
                this.sees(player);
            }
        }
        // nobody can be late with what has not been given to them
        if (one.blocks.isEmpty() && one.prey < 0 && (one.spot == null || this.p.purpose == Purpose.MINE)) one.moved = this.g.now();
        // the others do not wait for ever
        int idle = this.g.now() - one.moved;
        if (!one.excused && one.quota > this.mine(one.id) && (idle > 1900 && (this.g.work == null || this.g.work.quiet()) || idle > 4200)) {
            one.excused = true;
            if (this.g.work != null) this.g.work.back(one);
            one.clear();
            if (this.g.head != null && this.g.head.awake()) Said.tell(this.g.head, Speech.any(this.g.head, "excused", name(player)));
        }
    }

    private boolean fits(BlockState state) {
        return switch (this.p.purpose) {
            case WOOD -> state.is(net.minecraft.tags.BlockTags.LOGS);
            case MINE -> state.is(net.neoforged.neoforge.common.Tags.BlockItems.ORES.block());
            case GATHER -> Work.Gather.herb(state);
            default -> false;
        };
    }

    /** From up there one sees something that is worth knowing. */
    private void sees(ServerPlayer player) {
        Wanderer who = this.g.head;
        if (who == null) return;
        Component hint = Folks.around(player, who);
        if (hint != null) Speech.tell(player, "sees", 0xE8D8A8, hint);
        else Folks.give(player, Work.find(this.dice, this.p.purpose));
        this.level.playSound(null, player, SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1, 1);
    }

    // ---- what they do because of the players

    /** Whether things can be given out now: somebody who has something already, or who has done enough, gets nothing new. */
    void deal(Work work) {
        for (ServerPlayer player : this.here(48)) {
            One one = this.one(player.getUUID());
            if (one.quota > this.mine(one.id) && !one.busy() && !one.excused) work.deal(one, player);
        }
    }

    /** Whether none of the players has anything in the hands that has been given to them. */
    boolean idle() {
        // to stand guard is no reason to keep everybody
        for (One one : this.ones.values()) if (!one.blocks.isEmpty() || !one.top.isEmpty() || one.prey >= 0 || one.spot != null && this.p.purpose != Purpose.MINE) return false;
        return this.falls.isEmpty();
    }

    /** A player who would like to use a pick now, and is close. */
    @Nullable
    One digs() {
        for (ServerPlayer player : this.here(32)) {
            One one = this.one(player.getUUID());
            if (one.quota > this.mine(one.id) && one.blocks.isEmpty() && !one.excused) return one;
        }
        return null;
    }

    /** What belongs to a player for now: the others let it be. */
    boolean taken(int entity) {
        for (One one : this.ones.values()) if (one.prey == entity) return true;
        return false;
    }

    boolean paused() {
        return this.paused > this.g.now();
    }

    /** Twice in a second, when nobody fights and nobody lies on the floor. @return whether they are held up */
    boolean think() {
        int t = this.g.now();
        if (this.parting > 0) return this.parts();
        if (this.p.goal == null && this.p.purpose == Purpose.WANDER && this.p.stage != Party.Stage.CAMP) {
            this.next(null);
            return true;
        }
        this.behind(t);
        this.maybe(t);
        if (this.noise > 0 && t > this.noise) {
            this.noise = 0;
            this.comes();
        }
        if (this.paused() && this.p.stage != Party.Stage.CAMP) {
            for (Wanderer w : this.g.folk) if (w.idle() && Folks.visitor(w) == null) w.begin(new Work.Rests(80 + this.dice.nextInt(60)));
            return this.g.folk.stream().noneMatch(w -> w.chores.busy());
        }
        // on the way they stop to hear the answer
        for (One one : this.ones.values()) if (one.asked != null && one.asked.kind != Kind.SUPPER && one.asked.kind != Kind.RISK && this.g.folk.stream().noneMatch(w -> w.chores.busy())) {
            this.faces();
            return true;
        }
        return false;
    }

    /** Whoever leads turns to who has to answer. */
    private void faces() {
        Wanderer w = this.g.head;
        List<ServerPlayer> here = this.here(40);
        if (w == null || here.isEmpty()) return;
        ServerPlayer player = here.getFirst();
        if (w.distanceToSqr(player) > 20 && w.distanceToSqr(player) < 24 * 24) {
            if (w.doing() == null) w.begin(new Ways.Goes(player.position(), 3.4, Stride.WALK));
            return;
        }
        if (w.doing() instanceof Ways.March) w.begin(null);
        w.getLookControl().setLookAt(player, 40, 40);
        if (w.idle()) w.turn(player.position(), 40);
    }

    /** "Wait, somebody is missing!" */
    private void behind(int t) {
        if (this.p.stage != Party.Stage.GO && this.p.stage != Party.Stage.BACK || this.g.head == null) return;
        for (UUID id : this.p.fellows.keySet()) {
            if (!(this.level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) || player.level() != this.level) continue;
            One one = this.one(id);
            double far = player.distanceTo(this.g.head);
            if (far < 30 || t - one.called < 460) continue;
            one.called = t;
            Wanderer w = this.g.head;
            Said.tell(w, Speech.any(w, "wait.call", name(player)));
            if (w.doing() == null) w.begin(new Work.Stands(Act.WAVE, 60));
            Folks.shout(w);
            Speech.tell(player, "wait.hint", 0xE8C878, w.bond() == null ? "" : w.bond().shortName(), Math.round(far));
            // whoever does not come is fetched
            if (far > 44 && far < 100) w.begin(new Ways.Goes(player.position(), 14, Stride.WALK));
        }
    }

    // ---- questions

    private boolean asking() {
        for (One one : this.ones.values()) if (one.asked != null) return true;
        return false;
    }

    /** Is it time for something that has to be decided? */
    private void maybe(int t) {
        if (this.g.head == null || !this.g.head.awake() || this.asking() || !this.foes.isEmpty() || this.g.meetings.talking() || this.here(22).isEmpty()) return;
        boolean road = this.p.stage == Party.Stage.GO || this.p.stage == Party.Stage.BACK;
        if (this.p.stage == Party.Stage.CAMP) {
            if (!this.done.contains(Kind.SUPPER) && this.g.camp != null && this.g.camp.evening()) this.supper();
            return;
        }
        if (this.p.stage == Party.Stage.GO && this.p.goal == null && !this.done.contains(Kind.FORK) && t - this.since > 210 && this.p.flat(this.p.site) > 34) {
            this.fork();
            return;
        }
        if (t - this.asks < 420) return;
        if (road && !this.done.contains(Kind.SACK) && t - this.asks > 900 && this.p.flat(this.p.stage == Party.Stage.GO ? this.p.site : this.p.from) > 40 && this.dice.nextInt(16) == 0) this.sack();
        else if (this.p.stage == Party.Stage.WORK && !this.done.contains(Kind.RISK) && this.p.purpose.ordinal() <= Purpose.GATHER.ordinal() && !Camp.late(this.level) && this.p.tally(Party.Tally.GOT) >= this.p.need * 0.55F && this.p.tally(Party.Tally.GOT) < this.p.need) this.risk();
    }

    private void poses(Kind kind, Component line, List<Choice> choices) {
        this.done.add(kind);
        this.asks = this.g.now();
        Asked asked = new Asked(numbers++, kind, choices, this.g.now() + 700, true);
        Said.tell(this.g.head, line);
        for (ServerPlayer player : this.here(48)) this.show(player, asked, line, List.of());
    }

    private void show(ServerPlayer player, Asked asked, Component title, List<Component> lines) {
        this.one(player.getUUID()).asked = asked;
        Fellows.send(player, new RoamNet.Question(asked.id, this.g.head == null ? -1 : this.g.head.getId(), title, lines, asked.choices.stream().map(c -> new RoamNet.Option(c.label, c.hint, c.open)).toList(), asked.until - this.g.now()));
        Chimes.tell(player, Chimes.WHISTLE);
    }

    void answer(ServerPlayer player, int id, int which) {
        One one = this.one(player.getUUID());
        Asked asked = one.asked;
        if (asked == null || asked.id != id || which < 0 || which >= asked.choices.size() || !asked.choices.get(which).open) return;
        Choice choice = asked.choices.get(which);
        for (Map.Entry<UUID, One> e : this.ones.entrySet()) if (e.getValue().asked == asked) {
            e.getValue().asked = null;
            if (!(this.level.getServer().getPlayerList().getPlayer(e.getKey()) instanceof ServerPlayer other)) continue;
            Fellows.send(other, RoamNet.Question.NOTHING);
            if (other != player) Speech.tell(other, "answered", 0xD8C8A8, name(player), choice.label);
        }
        this.asks = this.g.now();
        choice.act.accept(player);
    }

    /** Nobody has said anything. */
    private void silent(ServerPlayer player, One one) {
        Kind kind = one.asked.kind;
        one.asked = null;
        this.asks = this.g.now();
        Fellows.send(player, RoamNet.Question.NOTHING);
        if (kind == Kind.NEXT) {
            if (this.g.head != null) Said.tell(this.g.head, Speech.any(this.g.head, "ok.part", name(player)));
            Fellows.leave(player, this.p, "part");
        } else if (kind == Kind.RISK) this.p.need = Math.max(this.p.tally(Party.Tally.GOT), this.p.need);
        else if (this.g.head != null && !this.asking()) Said.tell(this.g.head, Speech.any(this.g.head, "silent"));
    }

    private void all(ServerPlayer player, int points, @Nullable Trait like, @Nullable Trait dislike, String why) {
        for (Wanderer w : this.g.folk) {
            int n = points + (like != null && Minds.is(w, like) ? 3 : 0) - (dislike != null && Minds.is(w, dislike) ? 4 : 0);
            if (n != 0) Minds.like(player, w.soul(), n, why);
        }
    }

    private void says(String key, Object... with) {
        if (this.g.head != null) Said.tell(this.g.head, Speech.any(this.g.head, key, with));
    }

    /** The long way or the short one. */
    private void fork() {
        this.poses(Kind.FORK, Speech.any(this.g.head, "ask.fork"), List.of(
                new Choice(Speech.text("pick.fork.safe"), Speech.text("pick.fork.safe.hint"), true, player -> {
                    this.says("done.fork.safe", name(player));
                    this.all(player, 0, Trait.SHY, null, "fork");
                    this.p.load(Work.find(this.dice, Purpose.EXPLORE));
                }),
                new Choice(Speech.text("pick.fork.short"), Speech.text("pick.fork.short.hint"), true, player -> {
                    this.says("done.fork.short", name(player));
                    this.all(player, 0, Trait.BRAVE, null, "fork");
                    Vec3 here = this.p.at, way = Vec3.atBottomCenterOf(this.p.site).subtract(here).scale(0.5);
                    this.p.site = BlockPos.containing(here.add(way));
                    this.g.stop();
                    this.finds++;
                    if (this.dice.nextInt(100) < 55) this.noise = this.g.now() + 160 + this.dice.nextInt(160);
                })));
    }

    /** Some more of it, although something has heard them. */
    private void risk() {
        int more = Math.max(4, Math.round(this.p.need * (this.p.purpose == Purpose.MINE ? 0.2F : 0.35F)));
        this.poses(Kind.RISK, Speech.any(this.g.head, "ask.risk"), List.of(
                new Choice(Speech.text("pick.risk.no"), Speech.text("pick.risk.no.hint"), true, player -> {
                    this.says("done.risk.no", name(player));
                    this.all(player, 0, Trait.LAZY, null, "risk");
                }),
                new Choice(Speech.text("pick.risk.yes"), Speech.text("pick.risk.yes.hint"), true, player -> {
                    this.says("done.risk.yes", name(player));
                    this.all(player, 0, Trait.BRAVE, Trait.LAZY, "risk");
                    this.p.need += more;
                    this.finds += 2;
                    if (this.dice.nextInt(100) < 60) this.noise = this.g.now() + 300 + this.dice.nextInt(300);
                })));
    }

    private void supper() {
        List<ServerPlayer> here = this.here(22);
        boolean has = here.stream().anyMatch(x -> !this.food(x).isEmpty());
        this.poses(Kind.SUPPER, Speech.any(this.g.head, "ask.supper"), List.of(
                new Choice(Speech.text("pick.supper.mine"), has ? Speech.text("pick.supper.mine.hint") : Speech.text("pick.supper.none"), has, player -> {
                    int n = 0;
                    ItemStack food = this.food(player);
                    if (food.isEmpty()) for (ServerPlayer x : this.here(22)) if (!this.food(x).isEmpty() && food.isEmpty()) food = this.food(x);
                    if (food.isEmpty()) return;
                    n = Math.min(food.getCount(), 1 + this.g.folk.size() / 2);
                    if (!player.isCreative()) food.shrink(n);
                    this.says("done.supper.mine", name(player));
                    this.all(player, 5, Trait.KIND, null, "supper");
                    this.feast();
                }),
                new Choice(Speech.text("pick.supper.each"), Speech.text("pick.supper.each.hint"), true, player -> this.says("done.supper.each", name(player))),
                new Choice(Speech.text("pick.supper.ask"), Speech.text("pick.supper.ask.hint"), true, player -> {
                    this.says("done.supper.ask", name(player));
                    this.all(player, 0, null, Trait.GREEDY, "supper");
                    Folks.give(player, new ItemStack(Items.BREAD, 2));
                })));
    }

    /** What somebody can spare: nothing that is worth more than a supper. */
    private ItemStack food(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (!s.isEmpty() && s.getCount() >= 2 && s.has(DataComponents.FOOD) && s.get(DataComponents.FOOD).nutrition() >= 4 && !s.is(Items.GOLDEN_APPLE) && !s.is(Items.ENCHANTED_GOLDEN_APPLE) && !s.is(Items.GOLDEN_CARROT) && !s.has(DataComponents.CUSTOM_NAME)) return s;
        }
        return ItemStack.EMPTY;
    }

    /** Nobody goes to bed hungry, and all are the better for it. */
    private void feast() {
        for (Wanderer w : this.g.folk) w.heal(w.getMaxHealth() * 0.4F);
        for (ServerPlayer player : this.here(22)) {
            player.getFoodData().eat(8, 0.8F);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300));
            this.level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY(1.1), player.getZ(), 4, 0.3, 0.2, 0.3, 0);
        }
        this.level.playSound(null, this.g.head, SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 0.8F, 1);
    }

    /** A bag on the road. */
    private void sack() {
        int worth = 3 + this.dice.nextInt(4);
        Realm near = this.p.home != null ? this.p.home : Realms.of(this.level).all().stream().min(Comparator.comparingDouble(r -> r.centre().distSqr(this.g.head.blockPosition()))).orElse(null);
        List<Choice> all = new ArrayList<>();
        all.add(new Choice(Speech.text("pick.sack.share"), Speech.text("pick.sack.share.hint", worth), true, player -> {
            this.says("done.sack.share", name(player));
            this.all(player, 0, Trait.GREEDY, Trait.KIND, "sack");
            for (ServerPlayer x : this.here(48)) Folks.give(x, new ItemStack(Items.EMERALD, worth));
            Chimes.tell(player, Chimes.COINS);
        }));
        all.add(new Choice(Speech.text("pick.sack.back"), near == null ? Component.empty() : Speech.text("pick.sack.back.hint", near.name()), true, player -> {
            this.says("done.sack.back", name(player));
            this.all(player, 2, Trait.KIND, Trait.GREEDY, "sack");
            if (near != null) Law.regard(player, near, 4, 60);
        }));
        this.poses(Kind.SACK, Speech.any(this.g.head, "ask.sack"), all);
    }

    /** What the noise has brought. */
    private void comes() {
        if (this.beast != null || this.g.head == null || !Meetings.hostile(this.level) || this.here(40).isEmpty()) return;
        BlockPos at = Plea.away(this.g, 20, 32);
        this.beast = at == null ? null : Plea.beast(this.g, at);
        if (this.beast == null) return;
        this.beast.setTarget(this.g.head);
        this.says("noise");
        Folks.shout(this.g.head);
        for (Wanderer w : this.g.folk) if (!w.down()) w.battle.order(this.beast);
    }

    // ---- the end of it

    /** Something fair out of what is in their bags, the good things first: more for who has done their part, less for who has only looked on. */
    private List<ItemStack> share(ServerPlayer player) {
        One me = this.one(player.getUUID());
        float all = this.p.folk.size(), mine = this.weight(me);
        for (UUID id : this.p.fellows.keySet()) all += this.weight(this.one(id));
        Map<Item, Integer> what = new LinkedHashMap<>();
        for (var soul : this.p.folk) for (int i = 0; i < soul.pack.getContainerSize(); i++) {
            ItemStack stack = soul.pack.getItem(i);
            if (stack.isEmpty() || Work.junk(stack) || stack.is(Items.TORCH) || stack.is(Items.BREAD) || stack.is(Items.POTION) || stack.isDamageableItem() || !stack.isComponentsPatchEmpty()) continue;
            // what they have brought along to eat is theirs
            if (stack.has(DataComponents.FOOD) && (this.was != Purpose.HUNT && this.was != Purpose.GATHER || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().startsWith("cooked_"))) continue;
            if (stack.is(Items.LEAF_LITTER) || stack.is(Items.STICK) || stack.is(ItemTags.SAPLINGS) && this.was != Purpose.WOOD) continue;
            what.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        List<ItemStack> part = new ArrayList<>();
        float fair = mine / Math.max(1, all);
        what.entrySet().stream().sorted(Comparator.comparingDouble(e -> -Worth.of(new ItemStack(e.getKey(), e.getValue())))).limit(6).forEach(e -> {
            int n = Math.min(e.getKey().getDefaultMaxStackSize(), Math.round(e.getValue() * fair)), left = n;
            for (var soul : this.p.folk) for (int i = 0; i < soul.pack.getContainerSize() && left > 0; i++) if (soul.pack.getItem(i).is(e.getKey())) left -= soul.pack.getItem(i).split(left).getCount();
            if (n - left > 0) part.add(new ItemStack(e.getKey(), n - left));
        });
        return part;
    }

    private float weight(One one) {
        int done = this.mine(one.id);
        return one.gave > 0 || one.quota > 0 && done >= one.quota || one.healed > 0 && one.slain > 1 ? 1.5F : done + one.slain + one.healed > 0 ? 1 : 0.5F;
    }

    private static Component list(List<ItemStack> all) {
        MutableComponent text = Component.empty();
        int n = 0;
        for (ItemStack s : all) text.append(n++ == 0 ? "" : ", ").append(s.getCount() + " × ").append(s.getHoverName());
        return n == 0 ? Speech.text("end.nothing") : text;
    }

    private static Component got(String what, int n) {
        return Speech.text("end.got." + what + (n == 1 ? ".one" : ""), n);
    }

    /** How it went, in some lines. */
    private List<Component> tells(ServerPlayer player, One one, List<ItemStack> part) {
        List<Component> lines = new ArrayList<>();
        int got = this.p.tally(Party.Tally.GOT), slain = this.p.tally(Party.Tally.SLAIN);
        String what = id(this.was);
        if (this.p.goal != null) lines.add(Speech.text("end.escort", this.p.goal.name(), slain));
        else if (got == 0) lines.add(Speech.text("end.none"));
        else lines.add(slain > 0 ? Speech.text("end.all.fight", got(what, got), slain) : Speech.text("end.all", got(what, got)));
        MutableComponent mine = Component.empty();
        int n = 0;
        if (one.quota > 0 && got > 0) {
            mine.append(got(what, this.mine(one.id)));
            n++;
        }
        if (one.slain > 0) mine.append(n++ > 0 ? " · " : "").append(Speech.text("end.slain", one.slain));
        if (one.healed > 0) mine.append(n++ > 0 ? " · " : "").append(Speech.text("end.healed", one.healed));
        if (n > 0) lines.add(Speech.text("end.mine", mine));
        lines.add(Speech.text("end.part", list(part)));
        // who thinks more of the player now
        List<String> fond = new ArrayList<>();
        int all = 0;
        for (Wanderer w : this.g.folk) {
            int more = Minds.own(player, w.soul()) - one.before.getOrDefault(w.soul(), Minds.own(player, w.soul()));
            all += more;
            if (more > 3 && w.bond() != null) fond.add(w.bond().shortName());
        }
        lines.add(fond.isEmpty() ? Speech.text(all < 0 ? "end.less" : "end.same") : fond.size() == 1 ? Speech.text("end.fond.one", fond.getFirst()) : Speech.text("end.fond", String.join(", ", fond.subList(0, fond.size() - 1)), fond.getLast()));
        return lines;
    }

    /** The work is done: everybody gets a part, and somebody says what could come next. */
    void share() {
        this.was = this.p.purpose;
        List<ServerPlayer> here = this.here(64);
        Map<ServerPlayer, List<Component>> all = new LinkedHashMap<>();
        for (ServerPlayer player : here) {
            One one = this.one(player.getUUID());
            List<ItemStack> part = this.share(player);
            for (int i = 0; i < this.finds && one.slain + this.mine(one.id) > 0; i++) part.add(Work.find(this.dice, Purpose.DELVE));
            for (Wanderer w : this.g.folk) {
                Minds.remember(player, w.soul(), Deed.TRAVELLED);
                if (one.quota > 0 && this.mine(one.id) >= one.quota || one.slain > 0 || one.healed > 0) Minds.remember(player, w.soul(), Deed.HELPED);
            }
            if (this.p.home != null) this.p.news.merge(player.getUUID(), 6 + Math.min(6, this.mine(one.id) / 2), Integer::sum);
            all.put(player, this.tells(player, one, part));
            for (ItemStack stack : part) Folks.give(player, stack.copy());
            dragonheroes.Dealings.teach(player, "befriend", 12);
            dragonheroes.Chronicle.learn(player, "outing");
        }
        if (!here.isEmpty()) this.says("share", name(here.getFirst()));
        this.finds = 0;
        // whoever is not here has their part in what comes
        this.next(all);
    }

    /** They stand together. @param told how it went, for each player, or null if that has been said */
    private void next(@Nullable Map<ServerPlayer, List<Component>> told) {
        List<ServerPlayer> here = this.here(64);
        this.parting = this.g.now() + 1000;
        this.g.stop();
        for (ServerPlayer player : here) {
            One one = this.one(player.getUUID());
            one.clear();
            Asked asked = new Asked(numbers++, Kind.NEXT, this.options(player), this.g.now() + 900, false);
            this.show(player, asked, told == null ? Speech.text("end.next") : Speech.text("end.title"), told == null ? List.of() : told.getOrDefault(player, List.of()));
        }
        if (told == null) this.says("next", here.isEmpty() ? "" : name(here.getFirst()));
    }

    private List<Choice> options(ServerPlayer asker) {
        List<Choice> all = new ArrayList<>();
        if (this.p.home != null) all.add(new Choice(Speech.text("pick.next.home", this.p.home.name()), Speech.text("pick.next.home.hint"), true, player -> {
            this.says("done.next.home", name(player));
            this.goOn();
        }));
        else {
            Purpose same = this.was == Purpose.WANDER ? Purpose.HUNT : this.was, other = this.other(same);
            all.add(new Choice(Speech.text("pick.next.again", Speech.text("purpose." + id(same))), Speech.text("pick.next.again.hint"), true, player -> this.again(player, same)));
            all.add(new Choice(Speech.text("pick.next.other", Speech.text("purpose." + id(other))), Speech.text("pick.next.other.hint"), true, player -> this.again(player, other)));
            int hour = Folks.hour(this.level);
            if (hour > 9500 && hour < 22000 && Realms.of(this.level).at(this.p.at) == null) all.add(new Choice(Speech.text("pick.next.camp"), Speech.text("pick.next.camp.hint"), true, player -> {
                this.says("done.next.camp", name(player));
                this.goOn();
                this.done.remove(Kind.SUPPER);
                this.p.purpose = Purpose.WANDER;
                this.p.then = Party.Stage.GO;
                this.p.stage(Party.Stage.CAMP, this.level.getGameTime());
                this.g.camp = new Camp(this.g);
                this.g.camp.asked = true;
            }));
        }
        Wanderer fond = null;
        for (Wanderer w : this.g.folk) if (!w.down() && this.g.folk.size() > 1 && Minds.own(asker, w.soul()) >= 8 && (fond == null || Minds.own(asker, w.soul()) > Minds.own(asker, fond.soul()))) fond = w;
        if (fond != null && fond.bond() != null && this.p.goal == null) {
            Wanderer who = fond;
            int wage = Speech.wage(asker, who);
            boolean room = dragonrealms.bond.Band.room(asker);
            all.add(new Choice(Speech.text("pick.next.invite", who.bond().shortName()), !room ? Component.translatable("bond.dragon_realms.full") : wage == 0 ? Speech.text("pick.next.invite.free") : Component.translatable("bond.dragon_realms.hire.cost", wage), room && (wage == 0 || Law.affords(asker, wage)), player -> {
                if (who.party == this.p && dragonrealms.bond.Band.room(player) && (wage == 0 || dragonrealms.people.Wares.pay(player, wage))) Speech.recruit(player, who, this.g, wage);
                if (this.p.folk.isEmpty()) return;
                // and the others?
                Asked asked = new Asked(numbers++, Kind.NEXT, this.options(player).stream().filter(c -> c.label != null).toList(), this.g.now() + 900, false);
                this.parting = this.g.now() + 1000;
                this.show(player, asked, Speech.text("end.next"), List.of());
            }));
        }
        all.add(new Choice(Speech.text("pick.next.bye"), Speech.text("pick.next.bye.hint"), true, player -> {
            this.says("ok.part", name(player));
            if (this.g.head != null && this.g.head.doing() == null) this.g.head.begin(new Work.Stands(Act.WAVE, 60));
            Fellows.leave(player, this.p, "part");
        }));
        return all;
    }

    private Purpose other(Purpose but) {
        for (int i = 0; i < 12; i++) {
            Purpose purpose = Work.able(this.level, Work.calls(this.level, this.p, this.dice), this.dice);
            if (purpose != but) return purpose;
        }
        return but == Purpose.HUNT ? Purpose.EXPLORE : Purpose.HUNT;
    }

    /** One has said what comes next: the questions of the others are answered with it. */
    private void goOn() {
        this.parting = 0;
        for (Map.Entry<UUID, One> e : this.ones.entrySet()) if (e.getValue().asked != null) {
            e.getValue().asked = null;
            if (this.level.getServer().getPlayerList().getPlayer(e.getKey()) instanceof ServerPlayer other) {
                Fellows.send(other, RoamNet.Question.NOTHING);
                Speech.tell(other, "stay", 0xD8C8A8);
            }
        }
        this.asks = this.since = this.g.now();
    }

    /** The same once more, or something else. */
    private void again(ServerPlayer player, Purpose purpose) {
        this.goOn();
        this.done.clear();
        this.p.purpose = this.was = purpose;
        this.p.need = Work.need(purpose, this.p.folk.size());
        Arrays.fill(this.p.tally, 0);
        this.p.done = 0;
        this.p.asked.clear();
        this.g.moves = 0;
        for (UUID id : List.copyOf(this.p.fellows.keySet())) {
            this.p.fellows.put(id, 0);
            One one = this.one(id);
            one.clear();
            one.slain = one.healed = one.gave = one.quota = 0;
            one.excused = false;
            one.moved = this.g.now();
            if (this.level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer other) {
                for (Wanderer w : this.g.folk) one.before.put(w.soul(), Minds.own(other, w.soul()));
                this.ask(other);
            }
        }
        BlockPos better = Work.better(this.g, purpose);
        this.p.from = BlockPos.containing(this.p.at);
        this.p.site = better != null ? better : this.g.onward(56);
        this.p.stage(Party.Stage.GO, this.level.getGameTime());
        this.g.work = null;
        if (this.g.head != null) this.tellWhat(player, this.g.head);
    }

    /** Whoever has not said anything is not kept. @return whether they still stand there */
    private boolean parts() {
        if (!this.foes.isEmpty()) this.parting += 10;
        if (this.asking() && this.g.now() < this.parting) {
            this.faces();
            for (Wanderer w : this.g.folk) if (w != this.g.head && w.idle() && this.g.head != null && w.distanceToSqr(this.g.head) < 60 && this.dice.nextInt(8) == 0) w.begin(new Work.Rests(80));
            return true;
        }
        this.parting = 0;
        return false;
    }

    boolean shares() {
        return this.parting > 0;
    }

    /** They have arrived: at home, or where they had to be. */
    void arrived() {
        this.was = this.p.goal != null ? this.p.purpose : this.was;
        for (ServerPlayer player : this.here(64)) {
            One one = this.one(player.getUUID());
            List<ItemStack> part = new ArrayList<>();
            if (this.p.goal != null) part.add(new ItemStack(Items.EMERALD, pay(this.p) + one.slain));
            for (Wanderer w : this.g.folk) {
                Minds.remember(player, w.soul(), Deed.TRAVELLED);
                if (one.slain + one.healed > 0) Minds.remember(player, w.soul(), Deed.HELPED);
            }
            if (this.p.home != null) this.p.news.merge(player.getUUID(), 6, Integer::sum);
            List<Component> lines;
            if (this.p.goal != null) lines = this.tells(player, one, part);
            else {
                lines = new ArrayList<>(List.of(Speech.text("end.home", this.p.home == null ? "" : this.p.home.name()), Speech.text("end.home.word", this.p.home == null ? "" : this.p.home.name())));
                player.getFoodData().eat(8, 0.8F);
            }
            for (ItemStack stack : part) Folks.give(player, stack.copy());
            Chimes.tell(player, Chimes.COINS);
            dragonheroes.Dealings.teach(player, "befriend", 12);
            dragonheroes.Chronicle.learn(player, "outing");
            Fellows.send(player, new RoamNet.Question(numbers++, this.g.head == null ? -1 : this.g.head.getId(), Speech.text("end.title"), lines, List.of(), 360));
        }
        List<ServerPlayer> here = this.here(64);
        if (!here.isEmpty()) this.says("share", name(here.getFirst()));
        for (UUID id : List.copyOf(this.p.fellows.keySet())) if (this.level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) Fellows.leave(player, this.p, null);
        this.p.fellows.clear();
    }

    // ---- what the player sees

    private List<Phase> phases() {
        if (this.p.goal != null) return this.p.stage == Party.Stage.CAMP ? List.of(Phase.ROAD, Phase.CAMP, Phase.ARRIVE) : List.of(Phase.ROAD, Phase.ARRIVE);
        List<Phase> all = new ArrayList<>(List.of(Phase.ROAD, Phase.WORK, Phase.SHARE));
        if (this.p.home != null) all.add(Phase.HOME);
        if (this.p.stage == Party.Stage.CAMP) all.add(this.p.then == Party.Stage.GO && this.p.purpose != Purpose.WANDER ? 1 : this.p.then == Party.Stage.WORK ? 2 : all.size(), Phase.CAMP);
        return all;
    }

    private Phase phase() {
        if (this.parting > 0) return Phase.SHARE;
        return switch (this.p.stage) {
            case WORK -> Phase.WORK;
            case CAMP -> Phase.CAMP;
            case BACK -> Phase.HOME;
            default -> Phase.ROAD;
        };
    }

    private RoamNet.Panel panel(ServerPlayer player, One one) {
        List<Phase> phases = this.phases();
        Phase now = this.phase();
        double far = this.g.head == null ? 0 : this.g.head.distanceTo(player);
        Component what, state;
        Tone tone = Tone.CALM;
        boolean points = far > 14;
        int x = this.g.head == null ? 0 : this.g.head.getBlockX(), z = this.g.head == null ? 0 : this.g.head.getBlockZ();
        String id = id(this.p.purpose);
        boolean work = this.p.stage == Party.Stage.WORK && this.parting == 0;
        int mine = this.mine(one.id);
        // how they are
        if (!this.foes.isEmpty()) state = Speech.text("state.fight");
        else if (this.g.fleeing()) state = Speech.text("state.flee");
        else if (this.parting > 0) state = Speech.text("state.share");
        else if (this.paused()) state = Speech.text("state.wait");
        else if (this.p.stage == Party.Stage.CAMP) state = Speech.text("state.camp." + (this.g.camp == null ? "find" : this.g.camp.state()));
        else if (work) state = Speech.text("state." + (this.g.work == null ? id : this.g.work.state()));
        else if (this.p.stage == Party.Stage.BACK && this.p.home != null) state = Speech.text("state.home", this.p.home.name());
        else if (this.p.goal != null) state = Speech.text("state.escort", this.p.goal.name());
        else state = Speech.text("state.road." + (this.p.purpose == Purpose.WANDER ? "explore" : id));
        // and what there is to do
        Wanderer fallen = null, hurt = null;
        for (Wanderer w : this.g.folk) if (w.down()) fallen = w;
        else if (w.getHealth() < w.getMaxHealth() * 0.45F && (hurt == null || w.getHealth() < hurt.getHealth())) hurt = w;
        BlockPos fire = this.g.camp == null ? null : this.g.camp.fire();
        if (!this.foes.isEmpty()) {
            Mob foe = this.foes.stream().min(Comparator.comparingDouble(m -> (m.getTarget() == player ? 0 : 400) + m.distanceToSqr(player))).orElseThrow();
            long same = this.foes.stream().filter(m -> m.getType() == foe.getType()).count();
            Component name = same > 1 ? Component.empty().append(foe.getType().getDescription()).append(" ×" + same) : foe.getDisplayName();
            what = foe.getTarget() == player ? Speech.text("now.you", name) : foe.getTarget() instanceof Wanderer w && w.bond() != null ? Speech.text("now.cover", w.bond().shortName(), name) : Speech.text("now.fight", name);
            tone = Tone.DANGER;
        } else if (fallen != null) {
            what = Speech.text("now.raise", fallen.bond() == null ? "" : fallen.bond().shortName());
            tone = Tone.DANGER;
        } else if (this.g.fleeing()) {
            what = Speech.text("now.flee");
            tone = Tone.DANGER;
        } else if (one.asked != null && one.asked.kind != Kind.RISK && one.asked.kind != Kind.SUPPER) {
            what = Speech.text(one.asked.kind == Kind.NEXT ? "now.next" : "now.answer", this.p.first().shortName());
            tone = Tone.ASK;
        } else if (far > 30 || far > 16 && work && one.quota > mine && !one.busy()) {
            // what is mine is only given to me when I am with them
            what = Speech.text("now.come", this.p.first().shortName());
            tone = Tone.DO;
        } else if (hurt != null && hurt.bond() != null && !Plea.remedy(player).isEmpty()) {
            what = Speech.text("now.hurt", hurt.bond().shortName());
            tone = Tone.DO;
        } else if (this.paused()) what = Speech.text("now.wait");
        else if (this.p.stage == Party.Stage.CAMP) {
            String camp = this.g.camp == null ? "find" : this.g.camp.state();
            boolean close = fire != null && fire.distToCenterSqr(player.position()) < 20, bare = camp.equals("evening") && fire == null || camp.equals("night") && this.g.camp.bed(player.getUUID()) == null;
            what = Speech.text("now.camp." + (bare ? "bare" : camp.equals("evening") && close ? "fire" : camp));
            if (!bare && (camp.equals("evening") && !close || camp.equals("night"))) tone = Tone.DO;
        } else if (this.parting > 0) what = Speech.text("now.done");
        else if (work) {
            if (one.quota > mine && one.busy()) {
                tone = Tone.DO;
                if (one.prey >= 0 && this.level.getEntity(one.prey) instanceof LivingEntity prey) what = Speech.text("now.hunt", prey.getType().getDescription());
                else if (this.p.purpose == Purpose.MINE && one.blocks.isEmpty()) what = Speech.text("now.guard");
                else what = Speech.text("now." + id);
            } else if (one.quota > mine && !one.excused) what = Speech.text(this.g.work == null || !this.g.work.state().endsWith(".look") ? "now.stay" : "now.look." + id);
            else what = Speech.text(this.p.tally(Party.Tally.GOT) >= this.p.need ? "now.last" : one.excused && one.quota > mine ? "now.excused" : this.p.purpose == Purpose.EXPLORE || this.p.purpose == Purpose.DELVE ? "now.more.look" : "now.more", this.p.need - this.p.tally(Party.Tally.GOT));
        } else {
            BlockPos to = this.p.goal != null ? this.p.goal.centre() : this.p.stage == Party.Stage.BACK && this.p.home != null ? this.p.home.centre() : this.p.site;
            what = Speech.text(this.p.goal != null ? "now.escort" : "now.follow", this.p.first().shortName(), Math.max(10, Math.round(this.p.flat(to) / 10) * 10));
        }
        boolean counts = work || this.p.stage == Party.Stage.GO && this.p.goal == null && this.parting == 0 && this.p.purpose != Purpose.WANDER && this.p.tally(Party.Tally.GOT) > 0;
        return new RoamNet.Panel(this.p.purpose.ordinal(), Speech.text("goal", this.p.first().shortName()), phases, Math.max(0, phases.indexOf(now)), state, counts ? Math.min(this.p.tally(Party.Tally.GOT), this.p.need) : 0, counts ? this.p.need : 0, counts ? mine : 0, counts ? one.quota : 0, what, tone, points, x, z);
    }

    private RoamNet.Near near(ServerPlayer player, One one) {
        List<RoamNet.Who> folk = new ArrayList<>();
        for (Wanderer w : this.g.folk) if (w.distanceToSqr(player) < 40 * 40) folk.add(new RoamNet.Who(w.getId(), w.busy().ordinal()));
        List<Mark> marks = new ArrayList<>();
        BlockPos none = BlockPos.ZERO;
        for (Mob foe : this.foes) if (marks.size() < 6) marks.add(new Mark(Sort.ENEMY, foe.getId(), none));
        for (Wanderer w : this.g.folk) if (w.down() || w.getHealth() < w.getMaxHealth() * 0.45F && !Plea.remedy(player).isEmpty()) marks.add(new Mark(Sort.HURT, w.getId(), none));
        if (this.foes.isEmpty()) {
            Sort sort = this.p.purpose == Purpose.MINE ? Sort.ORE : this.p.purpose == Purpose.GATHER ? Sort.HERB : Sort.WOOD;
            for (BlockPos at : one.blocks) if (marks.size() < 40) marks.add(new Mark(sort, -1, at));
            // the ore is deep in there: this way in
            if (!one.blocks.isEmpty() && this.g.work instanceof Mine mine && mine.gallery != null && mine.gallery.theirs == one && player.getY() > mine.gallery.stand().getY() - 1) marks.add(new Mark(Sort.DOOR, -1, mine.gallery.stand()));
            if (one.prey >= 0) marks.add(new Mark(Sort.PREY, one.prey, none));
            if (one.spot != null) marks.add(new Mark(this.p.purpose == Purpose.MINE ? Sort.GUARD : Sort.SPOT, -1, one.spot));
            if (this.g.camp != null && this.p.stage == Party.Stage.CAMP) {
                String camp = this.g.camp.state();
                BlockPos fire = this.g.camp.fire(), bed = this.g.camp.bed(player.getUUID());
                if (camp.equals("evening") && fire != null && fire.distToCenterSqr(player.position()) > 20) marks.add(new Mark(Sort.FIRE, -1, fire));
                if (camp.equals("night") && bed != null && !player.isSleeping()) marks.add(new Mark(Sort.BED, -1, bed));
            }
        }
        if (this.g.head != null && this.g.head.distanceToSqr(player) > 16 * 16) marks.add(new Mark(Sort.LEADER, this.g.head.getId(), none));
        return new RoamNet.Near(folk, marks);
    }

    /** Whoever has only promised to help with something sees where. */
    static void help(Guide g) {
        if (g.plea == null || g.plea.helper == null) {
            if (g.helped != null && g.level.getServer().getPlayerList().getPlayer(g.helped) instanceof ServerPlayer was && Fellows.of(was) == null) Fellows.hide(was);
            g.helped = null;
            return;
        }
        if (!(g.level.getServer().getPlayerList().getPlayer(g.plea.helper) instanceof ServerPlayer helper) || helper.level() != g.level) return;
        LivingEntity to = g.plea.whom != null ? g.plea.whom : g.plea.beast;
        boolean found = g.plea.kind() == Plea.Kind.LOST && g.plea.whom.distanceToSqr(helper) < 60 && !(g.plea.whom.doing() instanceof Plea.Lies);
        if (found && g.head != null) to = g.head;
        if (to == null) return;
        g.helped = helper.getUUID();
        Component name = g.plea.whom == null ? to.getDisplayName() : Component.literal(g.plea.whom.bond().shortName());
        Fellows.panel(helper, new RoamNet.Panel(-1, Speech.text("goal.help"), List.of(Phase.HELP, Phase.HOME), found ? 1 : 0, Speech.text("state.help"), 0, 0, 0, 0, Speech.text("goal." + g.plea.kind().id() + (found ? ".back" : ""), name), Tone.DO, true, to.getBlockX(), to.getBlockZ()));
        Fellows.near(helper, new RoamNet.Near(List.of(), List.of(new Mark(g.plea.beast != null ? Sort.ENEMY : found ? Sort.LEADER : Sort.HURT, to.getId(), BlockPos.ZERO))));
    }
}
