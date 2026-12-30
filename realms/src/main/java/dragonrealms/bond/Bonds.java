package dragonrealms.bond;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.realm.Realm;
import dragonrealms.realm.SpotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Everybody who means something to somebody: the one list from which companions, spouses and children are made again whenever they are needed. One for the whole world. */
public final class Bonds extends SavedData {
    private record Thread(UUID player, long soul, Tie tie) {
        static final Codec<Thread> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.STRING_CODEC.fieldOf("player").forGetter(Thread::player), Codec.LONG.fieldOf("soul").forGetter(Thread::soul), Tie.CODEC.fieldOf("tie").forGetter(Thread::tie)).apply(i, Thread::new));
    }

    /** Two players who have married each other. */
    record Pair(UUID one, UUID two, int day) {
        static final Codec<Pair> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.STRING_CODEC.fieldOf("one").forGetter(Pair::one), UUIDUtil.STRING_CODEC.fieldOf("two").forGetter(Pair::two), Codec.INT.fieldOf("day").forGetter(Pair::day)).apply(i, Pair::new));
    }

    /**
     * What a player is among other players.
     *
     * @param called the last name that was seen, for when they are away; house: the name of the family, or nothing; sign and color: its crest, see {@link Kinship}
     * @param shut   their home is for nobody else, not even for the family; fallen: died for good in a hardcore world
     */
    record Crest(UUID player, String called, String house, int sign, int color, boolean shut, boolean fallen) {
        static final Codec<Crest> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.STRING_CODEC.fieldOf("player").forGetter(Crest::player), Codec.STRING.optionalFieldOf("called", "").forGetter(Crest::called), Codec.STRING.optionalFieldOf("house", "").forGetter(Crest::house),
                Codec.INT.optionalFieldOf("sign", 0).forGetter(Crest::sign), Codec.INT.optionalFieldOf("color", 0).forGetter(Crest::color), Codec.BOOL.optionalFieldOf("shut", false).forGetter(Crest::shut), Codec.BOOL.optionalFieldOf("fallen", false).forGetter(Crest::fallen)).apply(i, Crest::new));
    }

    /** Something asked for at a cradle. @param guise and seed: who it was that asked, as others see them; at: the clock of the world then */
    record Wish(UUID player, int guise, long seed, long at) {
        static final Codec<Wish> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.STRING_CODEC.fieldOf("player").forGetter(Wish::player), Codec.INT.fieldOf("guise").forGetter(Wish::guise), Codec.LONG.fieldOf("seed").forGetter(Wish::seed), Codec.LONG.fieldOf("at").forGetter(Wish::at)).apply(i, Wish::new));
    }

    private record Hearth(UUID player, GlobalPos at) {
        static final Codec<Hearth> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.STRING_CODEC.fieldOf("player").forGetter(Hearth::player), GlobalPos.CODEC.fieldOf("at").forGetter(Hearth::at)).apply(i, Hearth::new));
    }

    private static final Codec<Bonds> CODEC = RecordCodecBuilder.create(i -> i.group(Soul.CODEC.listOf().optionalFieldOf("souls", List.of()).forGetter(b -> List.copyOf(b.souls.values())), Thread.CODEC.listOf().optionalFieldOf("ties", List.of()).forGetter(Bonds::threads),
            Pair.CODEC.listOf().optionalFieldOf("couples", List.of()).forGetter(b -> List.copyOf(b.couples)), Hearth.CODEC.listOf().optionalFieldOf("hearths", List.of()).forGetter(b -> b.hearths.entrySet().stream().map(e -> new Hearth(e.getKey(), e.getValue())).toList()),
            UUIDUtil.STRING_CODEC.listOf().optionalFieldOf("fallen", List.of()).forGetter(b -> List.copyOf(b.fallen)), Pair.CODEC.listOf().optionalFieldOf("kin", List.of()).forGetter(b -> List.copyOf(b.kin)),
            Pair.CODEC.listOf().optionalFieldOf("promises", List.of()).forGetter(b -> List.copyOf(b.promises)), Pair.CODEC.listOf().optionalFieldOf("siblings", List.of()).forGetter(b -> List.copyOf(b.siblings)),
            Crest.CODEC.listOf().optionalFieldOf("crests", List.of()).forGetter(b -> List.copyOf(b.crests.values())), Wish.CODEC.listOf().optionalFieldOf("wishes", List.of()).forGetter(b -> List.copyOf(b.wishes.values()))).apply(i, Bonds::new));
    private static final SavedDataType<Bonds> TYPE = new SavedDataType<>(DragonRealms.id("bonds"), Bonds::new, CODEC, null);

    private final Map<Long, Soul> souls = new HashMap<>();
    private final Map<UUID, Map<Long, Tie>> ties = new HashMap<>();
    private final List<Pair> couples = new ArrayList<>();
    private final Map<UUID, GlobalPos> hearths = new HashMap<>();
    /** those who died in a hardcore world and have a child to go on with */
    final java.util.Set<UUID> fallen = new java.util.HashSet<>();
    /** players who are of one family since one of them went on as the child of the other */
    final List<Pair> kin = new ArrayList<>();
    /** players who have promised to marry each other */
    private final List<Pair> promises = new ArrayList<>();
    /** players who have sworn to be as brothers and sisters */
    private final List<Pair> siblings = new ArrayList<>();
    private final Map<UUID, Crest> crests = new HashMap<>();
    /** what both of a couple of players have to ask for */
    final Map<UUID, Wish> wishes = new HashMap<>();
    /** the spots of those who are not at home */
    private final Map<GlobalPos, Soul> empty = new HashMap<>();

    private Bonds() {
    }

    private Bonds(List<Soul> souls, List<Thread> threads, List<Pair> couples, List<Hearth> hearths, List<UUID> fallen, List<Pair> kin, List<Pair> promises, List<Pair> siblings, List<Crest> crests, List<Wish> wishes) {
        this.promises.addAll(promises);
        this.siblings.addAll(siblings);
        for (Crest c : crests) this.crests.put(c.player, c);
        for (Wish w : wishes) this.wishes.put(w.player, w);
        this.fallen.addAll(fallen);
        this.kin.addAll(kin);
        for (Soul soul : souls) this.souls.put(soul.id, soul);
        for (Thread t : threads) this.ties.computeIfAbsent(t.player, _ -> new HashMap<>()).put(t.soul, t.tie);
        this.couples.addAll(couples);
        for (Hearth h : hearths) this.hearths.put(h.player, h.at);
        this.sort();
    }

    private List<Thread> threads() {
        List<Thread> all = new ArrayList<>();
        this.ties.forEach((player, of) -> of.forEach((soul, tie) -> all.add(new Thread(player, soul, tie))));
        return all;
    }

    public static Bonds of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static Bonds of(ServerPlayer player) {
        return of(player.level().getServer());
    }

    /** Whoever changes the life of somebody calls this afterwards. */
    void sort() {
        this.empty.clear();
        for (Soul soul : this.souls.values()) if (soul.spot != null && (soul.life == Soul.Life.BAND || soul.life == Soul.Life.HOME)) this.empty.put(soul.spot, soul);
        this.setDirty();
    }

    /** Whether who lives at a spot is somewhere else, with a player: then nobody is born there. */
    public static boolean away(ServerLevel level, SpotBlockEntity spot, Realm realm) {
        Bonds bonds = of(level.getServer());
        return !bonds.empty.isEmpty() && bonds.empty.containsKey(GlobalPos.of(level.dimension(), spot.getBlockPos()));
    }

    // ---- people

    @Nullable
    public Soul soul(long id) {
        return this.souls.get(id);
    }

    public Collection<Soul> souls() {
        return this.souls.values();
    }

    /** All that is kept of a citizen, from now on. */
    public Soul meet(Citizen who) {
        Soul soul = this.souls.get(who.soul());
        if (soul == null) {
            soul = new Soul(who.soul(), who.guise());
            this.souls.put(soul.id, soul);
        }
        BlockPos spot = Folks.spot(who);
        if (soul.life == Soul.Life.SPOT) {
            soul.spot = spot == null ? null : Soul.here(who.level(), spot);
            soul.realm = who.realm();
            soul.guise = who.guise();
            soul.at = Soul.here(who.level(), who.blockPosition());
        }
        this.setDirty();
        return soul;
    }

    void add(Soul soul) {
        this.souls.put(soul.id, soul);
        this.sort();
    }

    void forget(Soul soul) {
        this.souls.remove(soul.id);
        this.ties.values().forEach(of -> of.remove(soul.id));
        this.sort();
    }

    /** Those who go with a player and are here, in the order in which they joined: whoever is away on an expedition does not count. */
    public List<Soul> band(UUID player) {
        List<Soul> all = this.all(player);
        all.removeIf(Soul::away);
        return all;
    }

    /** All who go with a player, those who are away for something too. */
    public List<Soul> all(UUID player) {
        List<Soul> all = new ArrayList<>();
        for (Soul soul : this.souls.values()) if (soul.life == Soul.Life.BAND && player.equals(soul.owner)) all.add(soul);
        all.sort(java.util.Comparator.comparingLong(s -> s.id));
        return all;
    }

    /** Those who live in the house of a player. */
    public List<Soul> household(UUID player) {
        List<Soul> all = new ArrayList<>();
        for (Soul soul : this.souls.values()) if (soul.life == Soul.Life.HOME && (player.equals(soul.owner) || soul.birth != null && soul.birth.parents.contains(player))) all.add(soul);
        return all;
    }

    // ---- ties

    /** To look at: never null, not kept if nothing is written in it. */
    public Tie tie(UUID player, long soul) {
        Map<Long, Tie> of = this.ties.get(player);
        Tie tie = of == null ? null : of.get(soul);
        return tie == null ? new Tie() : tie;
    }

    /** To write in it. */
    public Tie bind(UUID player, long soul) {
        this.setDirty();
        return this.ties.computeIfAbsent(player, _ -> new HashMap<>()).computeIfAbsent(soul, _ -> new Tie());
    }

    public Map<Long, Tie> ties(UUID player) {
        return this.ties.getOrDefault(player, Map.of());
    }

    /** The person that a player is married to, or null. */
    @Nullable
    public Soul spouse(UUID player) {
        for (Map.Entry<Long, Tie> e : this.ties(player).entrySet()) if (e.getValue().married() && this.souls.get(e.getKey()) instanceof Soul s && s.life != Soul.Life.DEAD) return s;
        return null;
    }

    /** The player that a player is married to, or null. */
    @Nullable
    public UUID partner(UUID player) {
        for (Pair pair : this.couples) {
            if (pair.one.equals(player)) return pair.two;
            if (pair.two.equals(player)) return pair.one;
        }
        return null;
    }

    int wedded(UUID player) {
        for (Pair pair : this.couples) if (pair.one.equals(player) || pair.two.equals(player)) return pair.day;
        return 0;
    }

    void marry(UUID one, UUID two, int day) {
        this.couples.add(new Pair(one, two, day));
        this.setDirty();
    }

    void part(UUID player) {
        this.couples.removeIf(p -> p.one.equals(player) || p.two.equals(player));
        this.setDirty();
    }

    public boolean taken(UUID player) {
        return this.partner(player) != null || this.spouse(player) != null;
    }

    /** Parents, children, brothers and sisters: never lovers. */
    public boolean related(UUID player, long soul) {
        Soul s = this.souls.get(soul);
        // whoever grew up in the house of a player is family for everybody who plays
        return s != null && s.birth != null || this.partner(player) instanceof UUID other && this.band(other).stream().anyMatch(b -> b.id == soul && b.birth != null);
    }

    /** The player that this one has promised to marry, or null. */
    @Nullable
    UUID promised(UUID player) {
        for (Pair p : this.promises) if (p.one.equals(player) || p.two.equals(player)) return p.one.equals(player) ? p.two : p.one;
        return null;
    }

    void promise(UUID one, UUID two, int day) {
        this.promises.add(new Pair(one, two, day));
        this.setDirty();
    }

    void unpromise(UUID player) {
        if (this.promises.removeIf(p -> p.one.equals(player) || p.two.equals(player))) this.setDirty();
    }

    /** The same between two players. */
    boolean kin(UUID one, UUID two) {
        for (Pair p : this.kin) if (p.one.equals(one) && p.two.equals(two) || p.one.equals(two) && p.two.equals(one)) return true;
        return false;
    }

    // ---- families of players

    boolean siblings(UUID one, UUID two) {
        for (Pair p : this.siblings) if (p.one.equals(one) && p.two.equals(two) || p.one.equals(two) && p.two.equals(one)) return true;
        return false;
    }

    void swear(UUID one, UUID two, int day) {
        if (this.siblings(one, two)) return;
        this.siblings.add(new Pair(one, two, day));
        this.setDirty();
    }

    /** Not of one family any more. A couple is parted in {@link #part}. */
    void forswear(UUID one, UUID two) {
        java.util.function.Predicate<Pair> these = p -> p.one.equals(one) && p.two.equals(two) || p.one.equals(two) && p.two.equals(one);
        if (this.siblings.removeIf(these) | this.kin.removeIf(these)) this.setDirty();
    }

    /** Partners, sworn brothers and sisters, and those who are of one blood. */
    public boolean family(UUID one, UUID two) {
        return two.equals(this.partner(one)) || this.siblings(one, two) || this.kin(one, two);
    }

    /** All players who are family of that one, the partner first. */
    public List<UUID> family(UUID player) {
        java.util.LinkedHashSet<UUID> all = new java.util.LinkedHashSet<>();
        UUID partner = this.partner(player);
        if (partner != null) all.add(partner);
        for (List<Pair> list : List.of(this.siblings, this.kin)) for (Pair p : list) if (p.one.equals(player) || p.two.equals(player)) all.add(p.one.equals(player) ? p.two : p.one);
        return List.copyOf(all);
    }

    /** The family of the family too. */
    java.util.Set<UUID> clan(UUID player) {
        java.util.Set<UUID> all = new java.util.LinkedHashSet<>(List.of(player));
        java.util.ArrayDeque<UUID> next = new java.util.ArrayDeque<>(all);
        while (!next.isEmpty()) for (UUID one : this.family(next.poll())) if (all.add(one)) next.add(one);
        return all;
    }

    /** Whether the home of one player is home for the other one, too. */
    public boolean shares(UUID owner, UUID who) {
        return owner.equals(who) || this.family(owner, who) && !this.crest(owner).shut;
    }

    Crest crest(UUID player) {
        Crest c = this.crests.get(player);
        return c == null ? new Crest(player, "", "", 0, 0, false, false) : c;
    }

    void crest(Crest crest) {
        if (crest.equals(this.crests.put(crest.player, crest))) return;
        this.setDirty();
    }

    /** Whether somebody is the love of another player already, who may be away. */
    boolean loved(long soul, UUID except) {
        for (var e : this.ties.entrySet()) if (!e.getKey().equals(except) && e.getValue().get(soul) instanceof Tie tie && tie.couple()) return true;
        return false;
    }

    // ---- houses

    /** Where the home of a player is, or that of somebody of their family. */
    @Nullable
    public GlobalPos hearth(UUID player) {
        GlobalPos own = this.hearths.get(player);
        if (own != null) return own;
        for (UUID other : this.family(player)) if (this.hearths.get(other) instanceof GlobalPos at && this.shares(other, player)) return at;
        return null;
    }

    boolean settled(UUID player) {
        return this.hearths.containsKey(player);
    }

    void settle(UUID player, @Nullable GlobalPos at) {
        if (at == null) this.hearths.remove(player);
        else this.hearths.put(player, at);
        this.setDirty();
    }

    // ---- for other packages

    /** Somebody has to go with a player for some days, whether they like it or not. @return false if there is no room for one more */
    public static boolean serve(ServerPlayer player, Citizen who, int days) {
        return Band.join(player, who, days, 0, true);
    }

    /** Whether these two are on the same side: a player, those who go with them and their families. */
    public static boolean friends(Player player, long soul) {
        if (!(player instanceof ServerPlayer p)) return false;
        Soul s = of(p).souls.get(soul);
        return s != null && s.owner != null && (s.owner.equals(p.getUUID()) || of(p).family(s.owner, p.getUUID()));
    }
}
