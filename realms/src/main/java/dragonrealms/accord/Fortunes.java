package dragonrealms.accord;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Livelihood;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import dragonrealms.roam.Purpose;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** How every place is doing, and who is on the way from one to another. Three small numbers for each: what it has of the two things it lacks, and how well off it is. */
public final class Fortunes extends SavedData {
    /** more places than these are not followed; and how far neighbours have to do with each other */
    private static final int MOST = 48;
    static final int REACH = 2600, CLOSE = 6;

    /** One place. */
    public static final class Fortune {
        private static final Codec<Fortune> CODEC = RecordCodecBuilder.create(i -> i.group(Realm.CODEC.fieldOf("realm").forGetter(f -> f.realm), Codec.INT.fieldOf("wealth").forGetter(f -> f.wealth), Codec.INT.listOf().fieldOf("stock").forGetter(f -> List.of(f.stock[0], f.stock[1])),
                Codec.BOOL.optionalFieldOf("met", false).forGetter(f -> f.met), Codec.BOOL.optionalFieldOf("asked", false).forGetter(f -> f.asked), Codec.BOOL.optionalFieldOf("loved", false).forGetter(f -> f.loved),
                Codec.INT.optionalFieldOf("sent", -9).forGetter(f -> f.sent), Codec.INT.optionalFieldOf("raided", -99).forGetter(f -> f.raided)).apply(i, (realm, wealth, stock, met, asked, loved, sent, raided) -> {
            Fortune f = new Fortune(realm);
            f.wealth = wealth;
            for (int k = 0; k < Math.min(2, stock.size()); k++) f.stock[k] = stock.get(k);
            f.met = met;
            f.asked = asked;
            f.loved = loved;
            f.sent = sent;
            f.raided = raided;
            return f;
        }));
        public final Realm realm;
        /** what it makes, and what it has to get from others */
        public final Livelihood makes;
        public final Livelihood[] needs;
        /** how well off, 0 to 100: a common day is 50 */
        int wealth;
        /** 0 to 100 of each thing that it needs */
        final int[] stock = new int[2];
        /** somebody has been there; its neighbours have been looked for; a player lives there */
        boolean met, asked, loved;
        /** days on which it last sent a caravan and was last attacked */
        int sent = -9, raided = -99;

        Fortune(Realm realm) {
            this.realm = realm;
            this.makes = Livelihood.of(realm);
            this.needs = needs(realm, this.makes);
            this.wealth = 38 + dice(realm, 1, 28);
            this.stock[0] = 30 + dice(realm, 2, 40);
            this.stock[1] = 30 + dice(realm, 3, 40);
        }

        private static int dice(Realm realm, int what, int of) {
            return (int) Math.floorMod((realm.seed() + what * 7919L) * 0x9E3779B97F4A7C15L >>> 23, (long) of);
        }

        /** Bread first, unless it grows its own; and something else that only others have. */
        private static Livelihood[] needs(Realm realm, Livelihood makes) {
            Livelihood first = makes == Livelihood.FARMING || makes == Livelihood.HERDING ? Livelihood.MINING : dice(realm, 4, 4) == 0 ? Livelihood.HERDING : Livelihood.FARMING;
            List<Livelihood> rest = new ArrayList<>(List.of(Livelihood.MINING, Livelihood.LUMBER, Livelihood.ARMS, Livelihood.CRAFT, Livelihood.ARCANE, Livelihood.HOLY, Livelihood.HUNTING, Livelihood.HERDING));
            rest.remove(makes);
            rest.remove(first);
            return new Livelihood[]{first, rest.get(dice(realm, 5, rest.size()))};
        }

        public int wealth() {
            return this.wealth;
        }

        /** How much there is of something here: 0 nothing, 100 more than enough, 50 as anywhere. */
        public int stock(Livelihood of) {
            if (of == this.makes) return 90;
            for (int i = 0; i < 2; i++) if (this.needs[i] == of) return this.stock[i];
            return 50;
        }

        void add(Livelihood of, int by) {
            for (int i = 0; i < 2; i++) if (this.needs[i] == of) this.stock[i] = Math.clamp(this.stock[i] + by, 0, 100);
        }

        void richer(int by) {
            this.wealth = Math.clamp(this.wealth + by, 12, 96);
        }

        /** What it misses most. */
        public Livelihood want() {
            return this.stock[0] <= this.stock[1] ? this.needs[0] : this.needs[1];
        }

        /** 0 ruined, 1 poor, 2 as anywhere, 3 well off, 4 rich */
        public int step() {
            return this.wealth < 22 ? 0 : this.wealth < 38 ? 1 : this.wealth < 62 ? 2 : this.wealth < 80 ? 3 : 4;
        }

        /** how strong it is in a war */
        int strength() {
            return 10 + (this.realm.kind().rank() + 1) * 11 + this.wealth / 4 + (this.makes == Livelihood.ARMS ? 12 : 0);
        }
    }

    /** Some people of one place who are on the way to another. */
    static final class Journey {
        private static final Codec<Journey> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("party").forGetter(j -> j.party), BlockPos.CODEC.fieldOf("from").forGetter(j -> j.from), BlockPos.CODEC.fieldOf("to").forGetter(j -> j.to),
                Codec.STRING.fieldOf("purpose").forGetter(j -> j.purpose.name()), Codec.INT.fieldOf("many").forGetter(j -> j.many), Codec.LONG.fieldOf("due").forGetter(j -> j.due), Codec.STRING.optionalFieldOf("what", "").forGetter(j -> j.what)).apply(i,
                (party, from, to, purpose, many, due, what) -> new Journey(party, from, to, Purpose.valueOf(purpose), many, due, what)));
        /** number of the ones out in the world, or -1 if they are only worked out */
        final int party;
        final BlockPos from, to;
        final Purpose purpose;
        final int many;
        /** game time at which they arrive, or at which nobody waits for them any more */
        final long due;
        /** what for, if there is more to say: peace, tribute, feast... */
        final String what;

        Journey(int party, BlockPos from, BlockPos to, Purpose purpose, int many, long due, String what) {
            this.party = party;
            this.from = from;
            this.to = to;
            this.purpose = purpose;
            this.many = many;
            this.due = due;
            this.what = what;
        }
    }

    private static final Codec<Fortunes> CODEC = RecordCodecBuilder.create(i -> i.group(Fortune.CODEC.listOf().optionalFieldOf("places", List.of()).forGetter(f -> List.copyOf(f.all.values())), Journey.CODEC.listOf().optionalFieldOf("journeys", List.of()).forGetter(f -> f.journeys),
            Codec.INT.optionalFieldOf("day", -1).forGetter(f -> f.day), Realm.CODEC.listOf().optionalFieldOf("heard", List.of()).forGetter(f -> List.copyOf(f.heard.values()))).apply(i, Fortunes::new));
    private static final SavedDataType<Fortunes> TYPE = new SavedDataType<>(DragonRealms.id("fortunes"), Fortunes::new, CODEC, null);

    private final Map<BlockPos, Fortune> all = new LinkedHashMap<>();
    final List<Journey> journeys = new ArrayList<>();
    /** far places of which signs and people speak: they are on the map, but have nothing to do with those around */
    private final Map<BlockPos, Realm> heard = new LinkedHashMap<>();
    /** the last one that has been worked out */
    int day = -1;
    /** who has to do with whom. Worked out again whenever there is one more place */
    private final Map<BlockPos, List<Fortune>> close = new HashMap<>();

    private Fortunes() {
    }

    private Fortunes(List<Fortune> places, List<Journey> journeys, int day, List<Realm> heard) {
        for (Realm r : heard) this.heard.put(r.centre(), r);
        for (Fortune f : places) this.all.put(f.realm.centre(), f);
        this.journeys.addAll(journeys);
        this.day = day;
    }

    public static Fortunes of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** How this place is doing. Known from the first moment on. */
    public static Fortune of(ServerLevel level, Realm realm) {
        Fortune f = of(level).meet(realm, false);
        // more than can be followed: as it was at the beginning
        return f == null ? new Fortune(realm) : f;
    }

    @Nullable
    Fortune at(BlockPos centre) {
        return this.all.get(centre);
    }

    Collection<Fortune> places() {
        return this.all.values();
    }

    @Nullable
    Fortune meet(Realm realm, boolean met) {
        Fortune f = this.all.get(realm.centre());
        if (f == null) {
            if (this.all.size() >= MOST && !met) return null;
            f = new Fortune(realm);
            this.all.put(realm.centre(), f);
            this.close.clear();
            this.setDirty();
        }
        if (met && !f.met) {
            f.met = true;
            this.setDirty();
        }
        return f;
    }

    /** Somebody has read or been told its name. */
    public static void tell(ServerLevel level, Collection<Realm> places) {
        Fortunes all = of(level);
        for (Realm r : places) if (all.heard.size() < 24 && all.heard.putIfAbsent(r.centre(), r) == null) all.setDirty();
    }

    Collection<Realm> heard() {
        return this.heard.values();
    }

    /** It was only a tale: nothing stands there. */
    void forget(BlockPos centre) {
        this.heard.remove(centre);
        this.all.remove(centre);
        this.close.clear();
        this.journeys.removeIf(j -> j.from.equals(centre) || j.to.equals(centre));
        this.setDirty();
    }

    /** The places that this one has to do with, the closest first. */
    List<Fortune> close(Fortune of) {
        return this.close.computeIfAbsent(of.realm.centre(), _ -> this.all.values().stream().filter(f -> f != of && far(f, of) < REACH).sorted(java.util.Comparator.comparingDouble(f -> far(f, of))).limit(CLOSE).toList());
    }

    static double far(Fortune a, Fortune b) {
        return Math.hypot(a.realm.centre().getX() - b.realm.centre().getX(), a.realm.centre().getZ() - b.realm.centre().getZ());
    }

    /** The same for others: neighbours that people here talk about, also those that nobody has seen yet. */
    public static List<Realm> neighbours(ServerLevel level, Realm realm) {
        Fortunes all = of(level);
        Fortune f = all.meet(realm, false);
        return f == null ? List.of() : all.close(f).stream().map(n -> n.realm).toList();
    }

    /** Whether a player has been there, and not only heard of it. */
    public static boolean met(ServerLevel level, Realm realm) {
        return Realms.of(level).all().stream().anyMatch(r -> r.centre().equals(realm.centre()));
    }
}
