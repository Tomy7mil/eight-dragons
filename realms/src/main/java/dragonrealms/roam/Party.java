package dragonrealms.roam;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.bond.Soul;
import dragonrealms.realm.Realm;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.*;

/** One to five people who are out in the world together: who they are, what for, and how far they have got. With or without bodies it is the same. */
public final class Party {
    /** What they are doing. */
    enum Stage {
        /** nobody knows where they are: only adventurers, until they come across somebody again */
        REST,
        /** on the way to where they want to go */
        GO, WORK,
        /** by the fire until morning, and then on with what they did before */
        CAMP,
        /** on the way home, or to wherever the road ends */
        BACK
    }

    /** What has come of it so far. */
    enum Tally {
        /** things they went for: logs, ore, meat, herbs, places looked at */
        GOT, SLAIN, NIGHTS, LOST;

        static final int MANY = values().length;
    }

    /** Something that they have put into the world and take away again. */
    record Litter(BlockPos at, BlockState was, BlockState is) {
        static final Codec<Litter> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("at").forGetter(Litter::at), BlockState.CODEC.fieldOf("was").forGetter(Litter::was), BlockState.CODEC.fieldOf("is").forGetter(Litter::is)).apply(i, Litter::new));
    }

    static <E extends Enum<E>> Codec<E> byName(E[] all) {
        return Codec.STRING.xmap(s -> {
            for (E e : all) if (e.name().equalsIgnoreCase(s)) return e;
            return all[0];
        }, e -> e.name().toLowerCase(Locale.ROOT));
    }

    public final int id;
    /** how often a step of theirs has gone wrong: after a while they go home */
    int faults;
    Purpose purpose;
    /** where they live; null for adventurers */
    @Nullable
    final Realm home;
    /** the place that they are sent to */
    @Nullable
    final Realm goal;
    final List<Soul> folk = new ArrayList<>();
    /** how many there were when they left */
    int set;
    /** where they are; the height is only right while they have bodies */
    Vec3 at;
    /** where they are going, and where they came from */
    BlockPos site, from;
    Stage stage = Stage.GO;
    /** what they go on with after the night */
    Stage then = Stage.GO;
    /** game time at which this part of it began, at which they were looked after last, and at which all of it has to be over */
    long since, last, ends;
    /** how much of the work is done, from 0 to 1 */
    float done;
    int need = 20;
    /** live from robbing others */
    boolean outlaw;
    /** the place that has sent them has not been told yet how it ended */
    boolean sent;
    final int[] tally = new int[Tally.MANY];
    /** torches and the like that they have left behind: nothing that would keep them from working there */
    final LongOpenHashSet own = new LongOpenHashSet();
    final List<Litter> litter = new ArrayList<>();
    @Nullable
    BlockPos fire;
    /** players who have joined them, and what each of them has done for it */
    final Map<UUID, Integer> fellows = new HashMap<>();
    /** what each of them has been asked for: it is part of {@link #need} already */
    final Map<UUID, Integer> asked = new HashMap<>();
    /** players whom they fight: until which game time */
    final Map<UUID, Long> foes = new HashMap<>();
    /** another party that they are at blows with, by number */
    int against;
    /** what they have to tell at home about players: good or bad, in points */
    final Map<UUID, Integer> news = new HashMap<>();

    // ---- not kept
    @Nullable
    Guide guide;
    /** where they may touch something, by quarters of a cube: until which game time that holds, and less than 0 for no */
    final Map<Long, Long> land = new HashMap<>();
    /** seconds for which there was no good place to appear */
    int waits;

    Party(int id, Purpose purpose, @Nullable Realm home, @Nullable Realm goal, Vec3 at, BlockPos site) {
        this.id = id;
        this.purpose = purpose;
        this.home = home;
        this.goal = goal;
        this.at = at;
        this.site = site;
        this.from = BlockPos.containing(at);
    }

    public Purpose purpose() {
        return this.purpose;
    }

    @Nullable
    public Realm home() {
        return this.home;
    }

    @Nullable
    public Realm goal() {
        return this.goal;
    }

    /** Adventurers: a band of its own that goes on for ever. */
    boolean free() {
        return this.home == null;
    }

    void stage(Stage stage, long now) {
        this.stage = stage;
        this.since = now;
    }

    int tally(Tally what) {
        return this.tally[what.ordinal()];
    }

    void count(Tally what, int more) {
        this.tally[what.ordinal()] += more;
    }

    boolean foe(@Nullable UUID player) {
        return player != null && this.foes.containsKey(player);
    }

    boolean fellow(@Nullable UUID player) {
        return player != null && this.fellows.containsKey(player);
    }

    /** Who speaks for all: whoever has the highest rank, or the most to say. */
    Soul first() {
        return this.folk.getFirst();
    }

    double flat(Vec3 to) {
        return Math.hypot(to.x - this.at.x, to.z - this.at.z);
    }

    double flat(BlockPos to) {
        return Math.hypot(to.getX() + 0.5 - this.at.x, to.getZ() + 0.5 - this.at.z);
    }

    /** Into the pack of whoever still has room. */
    void load(ItemStack stack) {
        for (Soul soul : this.folk) {
            stack = soul.pack.addItem(stack);
            if (stack.isEmpty()) return;
        }
    }

    // ---- keeping

    private record Trip(int id, Purpose purpose, Optional<Realm> home, Optional<Realm> goal, List<Soul> folk, int set, Vec3 at, BlockPos site, BlockPos from, Stage stage, Stage then, long since, long last, long ends, float done, int need) {
        static final Codec<Trip> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("id").forGetter(Trip::id), byName(Purpose.values()).fieldOf("purpose").forGetter(Trip::purpose), Realm.CODEC.optionalFieldOf("home").forGetter(Trip::home), Realm.CODEC.optionalFieldOf("goal").forGetter(Trip::goal),
                Soul.CODEC.listOf().fieldOf("folk").forGetter(Trip::folk), Codec.INT.fieldOf("set").forGetter(Trip::set), Vec3.CODEC.fieldOf("at").forGetter(Trip::at), BlockPos.CODEC.fieldOf("site").forGetter(Trip::site), BlockPos.CODEC.fieldOf("from").forGetter(Trip::from), byName(Stage.values()).fieldOf("stage").forGetter(Trip::stage),
                byName(Stage.values()).optionalFieldOf("then", Stage.GO).forGetter(Trip::then), Codec.LONG.optionalFieldOf("since", 0L).forGetter(Trip::since), Codec.LONG.optionalFieldOf("last", 0L).forGetter(Trip::last), Codec.LONG.optionalFieldOf("ends", 0L).forGetter(Trip::ends), Codec.FLOAT.optionalFieldOf("done", 0F).forGetter(Trip::done), Codec.INT.optionalFieldOf("need", 20).forGetter(Trip::need)).apply(i, Trip::new));
    }

    private record More(boolean outlaw, boolean sent, List<Integer> tally, List<Long> own, List<Litter> litter, Optional<BlockPos> fire, Map<UUID, Integer> fellows, Map<UUID, Long> foes, Map<UUID, Integer> news, Map<UUID, Integer> asked) {
        static final Codec<More> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.BOOL.optionalFieldOf("outlaw", false).forGetter(More::outlaw), Codec.BOOL.optionalFieldOf("sent", false).forGetter(More::sent), Codec.INT.listOf().optionalFieldOf("tally", List.of()).forGetter(More::tally), Codec.LONG.listOf().optionalFieldOf("own", List.of()).forGetter(More::own),
                Litter.CODEC.listOf().optionalFieldOf("litter", List.of()).forGetter(More::litter), BlockPos.CODEC.optionalFieldOf("fire").forGetter(More::fire), Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).optionalFieldOf("fellows", Map.of()).forGetter(More::fellows),
                Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG).optionalFieldOf("foes", Map.of()).forGetter(More::foes), Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).optionalFieldOf("news", Map.of()).forGetter(More::news),
                Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).optionalFieldOf("asked", Map.of()).forGetter(More::asked)).apply(i, More::new));
    }

    static final Codec<Party> CODEC = RecordCodecBuilder.create(i -> i.group(Trip.CODEC.fieldOf("trip").forGetter(p -> new Trip(p.id, p.purpose, Optional.ofNullable(p.home), Optional.ofNullable(p.goal), List.copyOf(p.folk), p.set, p.at, p.site, p.from, p.stage, p.then, p.since, p.last, p.ends, p.done, p.need)),
            More.CODEC.fieldOf("more").forGetter(p -> new More(p.outlaw, p.sent, Arrays.stream(p.tally).boxed().toList(), List.copyOf(p.own), List.copyOf(p.litter), Optional.ofNullable(p.fire), Map.copyOf(p.fellows), Map.copyOf(p.foes), Map.copyOf(p.news), Map.copyOf(p.asked)))).apply(i, Party::read));

    private static Party read(Trip t, More m) {
        Party p = new Party(t.id, t.purpose, t.home.orElse(null), t.goal.orElse(null), t.at, t.site);
        p.folk.addAll(t.folk);
        p.set = t.set;
        p.from = t.from;
        p.stage = t.stage;
        p.then = t.then;
        p.since = t.since;
        p.last = t.last;
        p.ends = t.ends;
        p.done = t.done;
        p.need = t.need;
        p.outlaw = m.outlaw;
        p.sent = m.sent;
        for (int i = 0; i < Math.min(Tally.MANY, m.tally.size()); i++) p.tally[i] = m.tally.get(i);
        p.own.addAll(m.own);
        p.litter.addAll(m.litter);
        p.fire = m.fire.orElse(null);
        p.fellows.putAll(m.fellows);
        p.foes.putAll(m.foes);
        p.news.putAll(m.news);
        p.asked.putAll(m.asked);
        return p;
    }
}
