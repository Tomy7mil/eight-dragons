package dragonrealms.accord;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** How places get on with each other. What nobody has changed comes out of their seeds, faiths and lineages; what has happened since is remembered with its reasons. */
public final class Accords extends SavedData {
    public enum State {
        ALLY(0x7CD88A), FRIEND(0xA8D890), NEUTRAL(0xB8AE98), RIVAL(0xE8A860), WAR(0xF05A48), TRUCE(0x9AB8E0);

        public final int color;

        State(int color) {
            this.color = color;
        }

        public MutableComponent title() {
            return Component.translatable("accord.dragon_realms.state." + this.name().toLowerCase(Locale.ROOT));
        }
    }

    /** from here on two places are friends or allies, or cannot stand each other */
    public static final int ALLIES = 60, FRIENDS = 25, RIVALS = -40;
    private static final int KEPT = 5;

    private record Pair(BlockPos a, BlockPos b) {
        static Pair of(Realm a, Realm b) {
            return first(a, b) ? new Pair(a.centre(), b.centre()) : new Pair(b.centre(), a.centre());
        }
    }

    /** Something that has happened between the two. @param who name of the player who did it, or nothing */
    public record Cause(Reason reason, int day, String who) {
        static final Codec<Cause> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.xmap(Reason::of, Reason::ordinal).fieldOf("why").forGetter(Cause::reason), Codec.INT.fieldOf("day").forGetter(Cause::day),
                Codec.STRING.optionalFieldOf("who", "").forGetter(Cause::who)).apply(i, Cause::new));

        public Component text() {
            return this.reason.text(this.reason.personal() ? this.who : "");
        }
    }

    /** A war between two places. */
    static final class War {
        static final Codec<War> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("since").forGetter(w -> w.since), Codec.INT.fieldOf("until").forGetter(w -> w.until), Codec.INT.optionalFieldOf("score", 0).forGetter(w -> w.score),
                Codec.INT.optionalFieldOf("fights", 0).forGetter(w -> w.fights), Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.BOOL).optionalFieldOf("sides", Map.of()).forGetter(w -> w.sides)).apply(i, War::new));
        /** days on which it began and on which it is over at the latest */
        final int since, until;
        /** more than 0 if the first of the pair is winning; and how many times they have met */
        int score, fights;
        /** players who have chosen: true for the first one */
        final Map<UUID, Boolean> sides;

        War(int since, int until, int score, int fights, Map<UUID, Boolean> sides) {
            this.since = since;
            this.until = until;
            this.score = score;
            this.fights = fights;
            this.sides = new HashMap<>(sides);
        }
    }

    private static final class Entry {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("a").forGetter(e -> e.pair.a), BlockPos.CODEC.fieldOf("b").forGetter(e -> e.pair.b), Codec.INT.fieldOf("change").forGetter(e -> e.change),
                War.CODEC.optionalFieldOf("at_war").forGetter(e -> java.util.Optional.ofNullable(e.war)), Codec.INT.optionalFieldOf("truce", 0).forGetter(e -> e.truce), Codec.INT.optionalFieldOf("peace", -99).forGetter(e -> e.peace),
                Cause.CODEC.listOf().optionalFieldOf("causes", List.of()).forGetter(e -> e.causes)).apply(i, (a, b, change, war, truce, peace, causes) -> {
            Entry e = new Entry(new Pair(a, b));
            e.change = change;
            e.war = war.orElse(null);
            e.truce = truce;
            e.peace = peace;
            e.causes.addAll(causes);
            return e;
        }));
        final Pair pair;
        int change;
        @Nullable
        War war;
        /** the day on which the truce is over, or 0; and the last day of the last war */
        int truce, peace = -99;
        final List<Cause> causes = new ArrayList<>();

        Entry(Pair pair) {
            this.pair = pair;
        }
    }

    private static final SavedDataType<Accords> TYPE = new SavedDataType<>(DragonRealms.id("accords"), Accords::new, Entry.CODEC.listOf().xmap(Accords::new, a -> List.copyOf(a.all.values())), null);
    private final Map<Pair, Entry> all = new HashMap<>();

    private Accords() {
    }

    private Accords(List<Entry> entries) {
        for (Entry e : entries) this.all.put(e.pair, e);
    }

    public static Accords of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** Which one of the two comes first in what is kept of them. */
    static boolean first(Realm a, Realm b) {
        return a.centre().asLong() < b.centre().asLong();
    }

    private Entry entry(Realm a, Realm b) {
        this.setDirty();
        return this.all.computeIfAbsent(Pair.of(a, b), Entry::new);
    }

    /** From -100 to 100. */
    public int between(Realm a, Realm b) {
        if (a.centre().equals(b.centre())) return 100;
        Entry e = this.all.get(Pair.of(a, b));
        return Math.clamp(natural(a, b) + (e == null ? 0 : e.change), -100, 100);
    }

    public State state(Realm a, Realm b) {
        Entry e = this.all.get(Pair.of(a, b));
        if (e != null && e.war != null) return State.WAR;
        if (e != null && e.truce > 0) return State.TRUCE;
        int v = this.between(a, b);
        return v >= ALLIES ? State.ALLY : v >= FRIENDS ? State.FRIEND : v <= RIVALS ? State.RIVAL : State.NEUTRAL;
    }

    /** Whether the people of these two are enemies now. */
    public static boolean hostile(ServerLevel level, @Nullable Realm a, @Nullable Realm b) {
        return a != null && b != null && !a.centre().equals(b.centre()) && of(level).war(a, b) != null;
    }

    public void change(Realm a, Realm b, int by) {
        Entry e = this.entry(a, b);
        e.change = Math.clamp(e.change + by, -130, 130);
    }

    /** Something has happened that both will remember. @param who the player who had to do with it, or nothing */
    public void happen(Realm a, Realm b, Reason why, String who, int day) {
        // the best friends do not become better ones for ever, nor the worst neighbours worse
        int v = this.between(a, b), room = why.weight > 0 ? 100 - v : 100 + v;
        int by = Math.round(why.weight * Math.clamp(room / 80F, 0.12F, 1));
        this.change(a, b, by == 0 ? Integer.signum(why.weight) : by);
        List<Cause> causes = this.entry(a, b).causes;
        causes.removeIf(c -> c.reason == why && c.who.equals(who));
        causes.addFirst(new Cause(why, day, who));
        while (causes.size() > KEPT) causes.removeLast();
    }

    /** What has happened between them, the last thing first. */
    public List<Cause> causes(Realm a, Realm b) {
        Entry e = this.all.get(Pair.of(a, b));
        return e == null ? List.of() : List.copyOf(e.causes);
    }

    /** The first reason that explains why it is well or badly between them, or null if it was always so. */
    @Nullable
    public Cause cause(Realm a, Realm b) {
        boolean good = this.between(a, b) >= 0;
        for (Cause c : this.causes(a, b)) if (c.reason.weight > 0 == good) return c;
        return null;
    }

    // ---- war and truce

    @Nullable
    War war(Realm a, Realm b) {
        Entry e = this.all.get(Pair.of(a, b));
        return e == null ? null : e.war;
    }

    /** From today on, or no more. For the real thing see {@link Wars}. */
    public void war(Realm a, Realm b, boolean on) {
        Entry e = this.entry(a, b);
        e.war = on ? new War(0, Integer.MAX_VALUE, 0, 0, Map.of()) : null;
    }

    void begin(Realm a, Realm b, int day, int days) {
        Entry e = this.entry(a, b);
        e.war = new War(day, day + days, 0, 0, Map.of());
        e.truce = 0;
    }

    void end(Realm a, Realm b, int day, int truce) {
        Entry e = this.entry(a, b);
        e.war = null;
        e.truce = day + truce;
        e.peace = day;
        // nobody makes peace only to begin again the next morning
        int least = -28 - natural(a, b);
        if (e.change < least) e.change = least;
    }

    int truce(Realm a, Realm b) {
        Entry e = this.all.get(Pair.of(a, b));
        return e == null ? 0 : e.truce;
    }

    /** the day on which they last made peace */
    int peace(Realm a, Realm b) {
        Entry e = this.all.get(Pair.of(a, b));
        return e == null ? -99 : e.peace;
    }

    /** So many days less than everybody thought. */
    void rewind(int days) {
        for (Entry e : this.all.values()) {
            if (e.truce > 0) e.truce = Math.max(1, e.truce - days);
            e.peace -= days;
            e.causes.replaceAll(c -> new Cause(c.reason, c.day - days, c.who));
            if (e.war != null) e.war = new War(e.war.since - days, e.war.until - days, e.war.score, e.war.fights, e.war.sides);
        }
        this.setDirty();
    }

    /** One more day has gone by: old stories fade, and a truce comes to its end. @return whether a truce has ended today */
    boolean age(Realm a, Realm b, int day) {
        Entry e = this.all.get(Pair.of(a, b));
        if (e == null) return false;
        this.setDirty();
        if (e.war == null && day % 2 == 0) e.change -= Integer.signum(e.change) * (1 + Math.abs(e.change) / 24);
        if (e.truce > 0) e.change += 2;
        e.causes.removeIf(c -> day - c.day > 40);
        if (e.truce == 0 || day < e.truce) return false;
        e.truce = 0;
        return true;
    }

    /** The place with which this one is at war, among those, or null. */
    @Nullable
    Realm enemy(Realm of, List<Realm> among) {
        for (Realm r : among) if (this.war(of, r) != null) return r;
        return null;
    }

    private static int natural(Realm a, Realm b) {
        int v = (int) Math.floorMod((a.seed() ^ b.seed()) * 0x9E3779B97F4A7C15L >>> 20, 61L) - 25;
        if (a.race() == b.race()) v += 15;
        if (a.faith() == b.faith()) v += 15;
        else if (a.faith() != Faith.OLD && b.faith() != Faith.OLD) v -= 45;
        return v;
    }
}
