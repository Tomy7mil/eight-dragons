package dragonrealms.people;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Realms;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What people remember of players. There is one for the whole world: people are known by their {@link Citizen#soul}, so that whoever leaves home still
 * knows their friends. Only those who have had something to do with a player take any room.
 */
public final class Minds extends SavedData {
    /** how much of what the place thinks everybody thinks too */
    private static final float SHARED = 0.35F;
    /** points that a grudge loses in a day */
    private static final int FORGIVES = 2;

    /** What one person keeps of one player. */
    static final class Bond {
        static final Codec<Bond> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("liking", 0).forGetter(b -> b.liking), Codec.INT.optionalFieldOf("day", 0).forGetter(b -> b.day),
                Codec.INT.listOf().optionalFieldOf("deeds", List.of()).forGetter(Bond::pack), Codec.INT.optionalFieldOf("gear", 0).forGetter(b -> b.gear), Codec.STRING.listOf().optionalFieldOf("told", List.of()).forGetter(b -> List.copyOf(b.told)),
                Codec.STRING.optionalFieldOf("favour", "").forGetter(b -> b.favour), Codec.INT.optionalFieldOf("by", 0).forGetter(b -> b.by), Codec.INT.optionalFieldOf("debt", 0).forGetter(b -> b.debt)).apply(i, Bond::new));
        int liking;
        /** the last day on which the grudge was looked at */
        int day;
        /** by deed: the day of the last time */
        final Map<Deed, Integer> deeds = new java.util.EnumMap<>(Deed.class);
        /** how good the armour of the player was when they last spoke */
        int gear;
        /** what they have told each other already, the last thing first: nobody tells the same twice in a row */
        final List<String> told = new ArrayList<>();
        /** what this one has asked for, as item*many, and the day by which; and emeralds that they have lent */
        String favour = "";
        int by, debt;
        /** why it has changed today, and how often. Not saved */
        private final Map<String, Integer> today = new HashMap<>();
        private int todayIs = -1;

        Bond() {
        }

        private Bond(int liking, int day, List<Integer> deeds, int gear, List<String> told, String favour, int by, int debt) {
            this.told.addAll(told);
            this.favour = favour;
            this.by = by;
            this.debt = debt;
            this.liking = liking;
            this.day = day;
            this.gear = gear;
            for (int d : deeds) if ((d & 63) < Deed.values().length) this.deeds.put(Deed.values()[d & 63], d >> 6);
        }

        private List<Integer> pack() {
            List<Integer> all = new ArrayList<>();
            this.deeds.forEach((deed, day) -> all.add(deed.ordinal() | day << 6));
            return all;
        }

        /** From now on they have spoken of this. */
        void tells(String what) {
            this.told.remove(what);
            this.told.addFirst(what);
            while (this.told.size() > 110) this.told.removeLast();
        }

        /** 1 the first time in a day, a half the second, and then nothing */
        private float fresh(String why, int day) {
            if (this.todayIs != day) {
                this.todayIs = day;
                this.today.clear();
            }
            int n = this.today.merge(why, 1, Integer::sum);
            return n == 1 ? 1 : n == 2 ? 0.5F : 0;
        }

        private void rest(int now) {
            if (this.liking < 0 && now > this.day) this.liking = Math.min(0, this.liking + (now - this.day) * FORGIVES);
            this.day = now;
        }
    }

    private record Entry(long soul, UUID player, Bond bond) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("soul").forGetter(Entry::soul), UUIDUtil.CODEC.fieldOf("player").forGetter(Entry::player), Bond.CODEC.fieldOf("bond").forGetter(Entry::bond)).apply(i, Entry::new));
    }

    private static final Codec<Minds> CODEC = Entry.CODEC.listOf().xmap(Minds::new, Minds::pack);
    private static final SavedDataType<Minds> TYPE = new SavedDataType<>(DragonRealms.id("minds"), Minds::new, CODEC, null);

    private final Map<Long, Map<UUID, Bond>> all = new HashMap<>();

    private Minds() {
    }

    private Minds(List<Entry> entries) {
        for (Entry e : entries) this.all.computeIfAbsent(e.soul, _ -> new HashMap<>()).put(e.player, e.bond);
    }

    private List<Entry> pack() {
        List<Entry> entries = new ArrayList<>();
        this.all.forEach((soul, of) -> of.forEach((player, bond) -> entries.add(new Entry(soul, player, bond))));
        return entries;
    }

    private static Minds of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** Days since the world began, as its game time counts them. */
    public static int day(ServerLevel level) {
        return (int) (level.getServer().overworld().getGameTime() / 24000);
    }

    @Nullable
    static Bond known(ServerPlayer player, long soul) {
        Map<UUID, Bond> of = of(player.level()).all.get(soul);
        Bond bond = of == null ? null : of.get(player.getUUID());
        if (bond != null) bond.rest(day(player.level()));
        return bond;
    }

    /** To change something in it. */
    static Bond bond(ServerPlayer player, long soul) {
        return bond(player.level(), player.getUUID(), soul);
    }

    private static Bond bond(ServerLevel level, UUID player, long soul) {
        Minds minds = of(level);
        minds.setDirty();
        Bond bond = minds.all.computeIfAbsent(soul, _ -> new HashMap<>()).computeIfAbsent(player, _ -> new Bond());
        bond.rest(day(level));
        return bond;
    }

    // ---- how much somebody likes a player

    /** What this one thinks of that player, from -100 to 100: their own opinion and some of that of the place. */
    public static int liking(ServerPlayer player, Citizen who) {
        int place = who.realm() == null ? 0 : Realms.of((ServerLevel) who.level()).standing(who.realm(), player).regard();
        return Math.clamp(own(player, who.soul()) + Math.round(place * SHARED), -100, 100);
    }

    /** Only their own opinion, also of somebody who is not here. */
    public static int own(ServerPlayer player, long soul) {
        Bond bond = known(player, soul);
        return bond == null ? 0 : bond.liking;
    }

    public static int like(ServerPlayer player, Citizen who, int points, String why) {
        like(player, who.soul(), points, why);
        return liking(player, who);
    }

    /** @param why the same reason counts whole once a day, half the second time, and nothing after that; bad things always count */
    public static int like(ServerPlayer player, long soul, int points, String why) {
        return soul == 0 || points == 0 ? own(player, soul) : like(player.level(), player.getUUID(), soul, points, why);
    }

    private static int like(ServerLevel level, UUID player, long soul, int points, String why) {
        Bond bond = bond(level, player, soul);
        int day = day(level);
        float part = bond.fresh(why, day);
        bond.liking = Math.clamp(bond.liking + (points < 0 ? points : Math.round(points * part)), -100, 100);
        return bond.liking;
    }

    /** Something has happened between the two that will not be forgotten. */
    public static void remember(ServerPlayer player, Citizen who, Deed deed) {
        if (who.bonded()) return;
        remember(player, who.soul(), deed);
        who.mind.touched(player, deed);
    }

    public static void remember(ServerPlayer player, long soul, Deed deed) {
        remember(player.level(), player.getUUID(), soul, deed);
    }

    /** The same when the player may not even be there. */
    static void remember(ServerLevel level, UUID player, long soul, Deed deed) {
        if (soul == 0) return;
        like(level, player, soul, deed.points, deed.name());
        bond(level, player, soul).deeds.put(deed, day(level));
    }

    /** Days since the last time, or -1 if it never happened. */
    public static int since(ServerPlayer player, Citizen who, Deed deed) {
        return since(player, who.soul(), deed);
    }

    public static int since(ServerPlayer player, long soul, Deed deed) {
        Bond bond = known(player, soul);
        Integer day = bond == null ? null : bond.deeds.get(deed);
        return day == null ? -1 : Math.max(0, day(player.level()) - day);
    }

    // ---- what they have spoken of

    /** Whether the two have already spoken of this. */
    static boolean told(ServerPlayer player, Citizen who, String what) {
        Bond bond = known(player, who.soul());
        return bond != null && bond.told.contains(what);
    }

    static void tell(ServerPlayer player, Citizen who, String what) {
        bond(player, who.soul()).tells(what);
    }

    /** what each player has heard lately from anybody, and when: two people do not say the same one after the other */
    private static final Map<UUID, Map<String, Long>> LATELY = new HashMap<>();

    static void clear() {
        LATELY.clear();
    }

    /** Out of so many ways of saying something one that this player has not heard from this one, and from nobody else for the longest time. */
    static int fresh(ServerPlayer player, Citizen who, String key, int many) {
        Bond bond = bond(player, who.soul());
        Map<String, Long> lately = LATELY.computeIfAbsent(player.getUUID(), _ -> new HashMap<>());
        if (lately.size() > 900) lately.clear();
        int best = 0;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < Math.max(1, many); i++) {
            String one = key + "#" + i;
            int mine = bond.told.indexOf(one);
            // what this one has told, the last one the least; then what others have told
            double value = (mine < 0 ? 0 : 1.0E12 - mine * 1.0E9) + lately.getOrDefault(one, -9999L) + who.getRandom().nextFloat() * 400;
            if (value < least) {
                least = value;
                best = i;
            }
        }
        bond.tells(key + "#" + best);
        lately.put(key + "#" + best, player.level().getGameTime());
        return best;
    }

    // ---- who they are

    public static boolean is(Citizen who, Trait trait) {
        return who.mind.is(trait);
    }

    /** from -100, desperate, to 100, singing in the street */
    public static int mood(Citizen who) {
        return who.mind.mood();
    }

    /** The soul of the one they live with as a couple, or 0. Only known for those who are at home in a place. */
    public static long spouse(Citizen who) {
        if (who.level() instanceof ServerLevel level && Fates.spouse(level, who.soul()) != 0) return Fates.spouse(level, who.soul());
        return who.town == null || who.spot == null ? 0 : who.town.kin().spouse(who.spot);
    }
}
