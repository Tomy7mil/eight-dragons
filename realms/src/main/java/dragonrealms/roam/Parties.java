package dragonrealms.roam;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.DragonRealms;
import dragonrealms.bond.Bonds;
import dragonrealms.bond.Soul;
import dragonrealms.people.Folks;
import dragonrealms.people.Guise;
import dragonrealms.people.Minds;
import dragonrealms.people.Settling;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import dragonrealms.realm.SpotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.*;

/**
 * Those who are out in the world, one list for each dimension. They go on with what they do also where nobody sees them; near a player they have bodies.
 * A person is always in one place only: at home, on the road or with a player.
 */
public final class Parties extends SavedData {
    /** What has become of those whom a place has sent to another one. */
    public interface Outcome {
        /** @param arrived false if they were killed or turned back on the way @param left how many of them there still are */
        void done(ServerLevel level, Realm from, Realm to, Purpose purpose, boolean arrived, int left);
    }

    /** They have arrived with their bodies before somebody's eyes. @return whether the bodies are taken over, and to be forgotten here */
    public interface Welcome {
        boolean arrive(ServerLevel level, Realm from, Realm to, Purpose purpose, List<dragonrealms.people.Citizen> band);
    }

    /** who wants to know how the journeys between places end; the part of the accords sets it */
    @Nullable
    public static Outcome outcome;
    @Nullable
    public static Welcome welcome;

    /** Somebody of a place who could go out. */
    record Neighbour(BlockPos spot, int guise, long seed) {
        static final Codec<Neighbour> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("spot").forGetter(Neighbour::spot), Codec.INT.fieldOf("guise").forGetter(Neighbour::guise), Codec.LONG.fieldOf("seed").forGetter(Neighbour::seed)).apply(i, Neighbour::new));

        Guise who() {
            return Guise.unpack(this.guise, this.seed);
        }
    }

    /** What one of them remembers of having met a player out there. @param how it ended the last time; said: what the player told them about who they are */
    record Met(int times, int day, String how, String said) {
        static final Met NEVER = new Met(0, -100, "", "");
        static final Codec<Met> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("times").forGetter(Met::times), Codec.INT.fieldOf("day").forGetter(Met::day), Codec.STRING.optionalFieldOf("how", "").forGetter(Met::how), Codec.STRING.optionalFieldOf("said", "").forGetter(Met::said)).apply(i, Met::new));
    }

    /** What somebody has to tell who has come home. @param got how much; slain: monsters; lost: how many did not come back; met: a player whom they met and liked, or not */
    record Tale(Purpose purpose, int day, int got, int slain, int lost, String met, boolean liked) {
        static final Codec<Tale> CODEC = RecordCodecBuilder.create(i -> i.group(Party.byName(Purpose.values()).fieldOf("purpose").forGetter(Tale::purpose), Codec.INT.fieldOf("day").forGetter(Tale::day), Codec.INT.optionalFieldOf("got", 0).forGetter(Tale::got), Codec.INT.optionalFieldOf("slain", 0).forGetter(Tale::slain),
                Codec.INT.optionalFieldOf("lost", 0).forGetter(Tale::lost), Codec.STRING.optionalFieldOf("met", "").forGetter(Tale::met), Codec.BOOL.optionalFieldOf("liked", true).forGetter(Tale::liked)).apply(i, Tale::new));
    }

    /** What a place will think of a player who was not there to hear it when they came home. */
    record Word(BlockPos place, UUID player, int regard, int bounty) {
        static final Codec<Word> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("place").forGetter(Word::place), UUIDUtil.STRING_CODEC.fieldOf("player").forGetter(Word::player), Codec.INT.fieldOf("regard").forGetter(Word::regard), Codec.INT.optionalFieldOf("bounty", 0).forGetter(Word::bounty)).apply(i, Word::new));
    }

    private record Page(BlockPos place, List<Neighbour> who) {
        static final Codec<Page> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("place").forGetter(Page::place), Neighbour.CODEC.listOf().fieldOf("who").forGetter(Page::who)).apply(i, Page::new));
    }

    private record Memory(long soul, Map<UUID, Met> of) {
        static final Codec<Memory> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("soul").forGetter(Memory::soul), Codec.unboundedMap(UUIDUtil.STRING_CODEC, Met.CODEC).fieldOf("of").forGetter(Memory::of)).apply(i, Memory::new));
    }

    private record Told(long soul, Tale tale) {
        static final Codec<Told> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("soul").forGetter(Told::soul), Tale.CODEC.fieldOf("tale").forGetter(Told::tale)).apply(i, Told::new));
    }

    private static final Codec<Parties> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("last").forGetter(p -> p.last), Party.CODEC.listOf().fieldOf("parties").forGetter(p -> List.copyOf(p.all)), Party.Litter.CODEC.listOf().optionalFieldOf("litter", List.of()).forGetter(p -> List.copyOf(p.litter)),
            Page.CODEC.listOf().optionalFieldOf("neighbours", List.of()).forGetter(p -> p.neighbours.entrySet().stream().map(e -> new Page(e.getKey(), List.copyOf(e.getValue().values()))).toList()),
            Memory.CODEC.listOf().optionalFieldOf("met", List.of()).forGetter(p -> p.met.entrySet().stream().map(e -> new Memory(e.getKey(), Map.copyOf(e.getValue()))).toList()),
            Told.CODEC.listOf().optionalFieldOf("tales", List.of()).forGetter(p -> p.tales.entrySet().stream().map(e -> new Told(e.getKey(), e.getValue())).toList()), Word.CODEC.listOf().optionalFieldOf("words", List.of()).forGetter(p -> List.copyOf(p.words))).apply(i, Parties::new));
    private static final SavedDataType<Parties> TYPE = new SavedDataType<>(DragonRealms.id("parties"), Parties::new, CODEC, null);
    /** blocks from the closest player: from the first one on they have bodies, and past the second one they have none */
    static final int COME = 84, GO = 116;
    /** blocks around a player in which there are always some of them */
    private static final int AROUND = 300;
    private static final int DAY = 24000;

    private int last;
    final List<Party> all = new ArrayList<>();
    /** what others have left standing in the world, until somebody passes by there */
    private final List<Party.Litter> litter = new ArrayList<>();
    /** by the middle of the place and by spot */
    private final Map<BlockPos, Map<BlockPos, Neighbour>> neighbours = new HashMap<>();
    private final Map<Long, Map<UUID, Met>> met = new HashMap<>();
    private final Map<Long, Tale> tales = new HashMap<>();
    private final List<Word> words = new ArrayList<>();
    /** the souls of those who are not at home, and the places that they are missing in */
    private final Set<Long> out = new HashSet<>();
    private final Set<BlockPos> missing = new HashSet<>();

    private Parties() {
    }

    private Parties(int last, List<Party> all, List<Party.Litter> litter, List<Page> neighbours, List<Memory> met, List<Told> tales, List<Word> words) {
        this.last = last;
        this.all.addAll(all);
        this.litter.addAll(litter);
        for (Page page : neighbours) for (Neighbour n : page.who) this.neighbours.computeIfAbsent(page.place, _ -> new HashMap<>()).put(n.spot, n);
        for (Memory m : met) this.met.put(m.soul, new HashMap<>(m.of));
        for (Told t : tales) this.tales.put(t.soul, t.tale);
        this.words.addAll(words);
        this.sort();
    }

    public static Parties of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    /** Whoever changes who is with whom calls this afterwards. */
    void sort() {
        this.out.clear();
        this.missing.clear();
        for (Party p : this.all) for (Soul s : p.folk) {
            this.out.add(s.id);
            if (p.home != null) this.missing.add(p.home.centre());
        }
        this.setDirty();
    }

    // ---- for others

    /** Whether this one is out in the world with a party now. */
    public static boolean away(ServerLevel level, long soul) {
        return of(level).out.contains(soul);
    }

    /** Whether who lives at a spot is out in the world: then nobody is born there. */
    public static boolean away(ServerLevel level, SpotBlockEntity spot, Realm realm) {
        Parties p = of(level);
        BlockPos at = spot.getBlockPos();
        Guise who = Settling.guise(level, spot, realm);
        p.know(realm, at, who);
        return p.missing.contains(realm.centre()) && p.out.contains(who.seed());
    }

    private void know(Realm realm, BlockPos at, Guise who) {
        if (who.job() == Job.LORD && !realm.kind().walled()) return;
        Map<BlockPos, Neighbour> page = this.neighbours.computeIfAbsent(realm.centre(), _ -> new HashMap<>());
        Neighbour old = page.get(at);
        if (old != null && old.seed == who.seed() || old == null && page.size() >= 60) return;
        page.put(at.immutable(), new Neighbour(at.immutable(), who.pack(), who.seed()));
        this.setDirty();
    }

    /** A place sends some of its people to another one. @return a number for the party, or -1 if nobody can go now */
    public static int send(ServerLevel level, Realm from, Realm to, Purpose purpose, int many) {
        if (!RoamConfig.ON.get() || purpose.ordinal() < Purpose.TRADE.ordinal() || purpose.ordinal() > Purpose.WAR.ordinal() || from.centre().equals(to.centre())) return -1;
        Parties all = of(level);
        many = Math.clamp(many, 1, 6);
        List<Soul> folk = all.pick(level, from, purpose, many, List.of());
        // who is not known by name goes all the same: a place has more people than those that players have seen
        RandomSource dice = level.getRandom();
        while (folk.size() < many) {
            Job job = folk.isEmpty() && purpose == Purpose.TRADE ? Job.MERCHANT : folk.isEmpty() && purpose == Purpose.ENVOY ? Job.LORD : Job.GUARD;
            long seed = dice.nextLong() | 1;
            Soul soul = new Soul(seed, Guise.born(job, from.race(), from.faith(), from.kind(), from.seed(), seed));
            if (twin(folk, soul)) continue;
            soul.realm = from;
            folk.add(soul);
        }
        Party p = all.found(level, purpose, from, to, folk, Vec3.atBottomCenterOf(edge(from, to.centre())), edge(to, from.centre()));
        if (purpose == Purpose.TRADE) Kit.cargo(p.first(), from);
        p.sent = true;
        p.ends = level.getGameTime() + 2 * DAY - 2000;
        return p.id;
    }

    /** These people of a place really leave now. @return a number for the party, or -1 if they cannot */
    public static int leave(ServerLevel level, Realm from, Purpose purpose, List<Long> souls) {
        if (!RoamConfig.ON.get() || purpose.ordinal() >= Purpose.TRADE.ordinal() || souls.isEmpty()) return -1;
        Parties all = of(level);
        List<Soul> folk = all.pick(level, from, purpose, Math.min(5, souls.size()), souls);
        if (folk.isEmpty()) return -1;
        RandomSource dice = level.getRandom();
        double turn = dice.nextDouble() * Math.PI * 2, far = from.kind().radius + 60 + dice.nextInt(90);
        BlockPos to = from.centre().offset((int) (Math.cos(turn) * far), 0, (int) (Math.sin(turn) * far));
        // who is there before the eyes of somebody leaves from there, on foot
        List<Vec3> places = new ArrayList<>();
        List<dragonrealms.people.Citizen> bodies = new ArrayList<>();
        for (Soul s : folk) {
            var body = s.spot == null ? null : Folks.ready(level, from, s.spot.pos(), s.id);
            if (body == null) continue;
            bodies.add(body);
            places.add(body.position());
        }
        boolean seen = !bodies.isEmpty() && bodies.size() == folk.size() && near(level, places.getFirst()) < COME;
        Party p = all.found(level, purpose, from, null, folk, seen ? places.getFirst() : Vec3.atBottomCenterOf(edge(from, to)), to);
        for (var body : bodies) body.discard();
        if (!seen) return p.id;
        p.guide = new Guide(level, p);
        if (p.guide.embody(places)) p.guide.speak("leave");
        else p.guide = null;
        return p.id;
    }

    /** Where the road to somewhere leaves a place. */
    static BlockPos edge(Realm of, BlockPos to) {
        BlockPos best = null;
        double most = -2;
        Vec3 c = Vec3.atCenterOf(of.centre()), there = Vec3.atCenterOf(to).subtract(c).horizontal().normalize();
        for (BlockPos end : dragonrealms.build.Districts.roads(of)) {
            double dot = Vec3.atCenterOf(end).subtract(c).horizontal().normalize().dot(there);
            if (dot > most) {
                most = dot;
                best = end;
            }
        }
        // a road that goes the other way round is no road to there
        if (best != null && most > 0.2) return best;
        Vec3 way = Vec3.atCenterOf(to).subtract(Vec3.atCenterOf(of.centre())).horizontal().normalize().scale(of.kind().radius + 8);
        return of.centre().offset((int) way.x, 0, (int) way.z);
    }

    /** Somebody without a home leaves a player: from then on they are out in the world again, by themselves. */
    public static boolean back(ServerLevel level, Soul soul, Vec3 at) {
        if (!RoamConfig.ON.get() || soul.guise.age().child()) return false;
        Soul one = new Soul(soul.id, soul.guise);
        one.name = soul.name;
        Kit.outfit(level, one, null);
        double turn = level.getRandom().nextDouble() * Math.PI * 2;
        Party p = of(level).found(level, Purpose.WANDER, null, null, List.of(one), at, BlockPos.containing(at.add(Math.cos(turn) * 180, 0, Math.sin(turn) * 180)));
        p.guide = new Guide(level, p);
        if (!p.guide.embody(List.of(at))) p.guide = null;
        return true;
    }

    // ---- who goes

    private static boolean suits(Job job, Purpose purpose, int place) {
        return switch (purpose) {
            case HUNT -> job == Job.HUNTER || job == Job.GUARD || job == Job.TAMER;
            case WOOD -> job == Job.FARMER || job == Job.SMITH || job == Job.COOK || job == Job.HUNTER;
            case MINE -> job == Job.MINER || job == Job.SMITH || place > 0 && job == Job.GUARD;
            case GATHER -> job == Job.FARMER || job == Job.COOK || job == Job.PRIEST || job == Job.MAGE;
            case DELVE -> job.fights || job == Job.MAGE || job == Job.HUNTER || job == Job.MINER || place > 0 && job == Job.PRIEST;
            case EXPLORE, WANDER -> job == Job.HUNTER || job == Job.MAGE || job == Job.TAMER || job == Job.MERCHANT || job == Job.GUARD;
            case TRADE -> place == 0 ? job == Job.MERCHANT : job.fights || job == Job.HUNTER;
            case ENVOY -> place == 0 ? job == Job.LORD || job == Job.PRIEST || job == Job.MERCHANT : job.fights;
            case WAR -> job.fights || job == Job.SMITH || job == Job.HUNTER || place > 1 && job == Job.PRIEST;
        };
    }

    /** People of a place who can be spared, are not somewhere else, and are not before the eyes of somebody now. @param named only these, if there are any */
    private List<Soul> pick(ServerLevel level, Realm realm, Purpose purpose, int many, List<Long> named) {
        List<Soul> folk = new ArrayList<>();
        Map<BlockPos, Neighbour> page = this.neighbours.get(realm.centre());
        if (page == null) return folk;
        long gone = page.values().stream().filter(n -> this.out.contains(n.seed)).count();
        // nobody leaves a place empty
        int spare = named.isEmpty() ? (int) Math.max(0, Math.min(6, page.size() / 4) - gone) : 5;
        List<Neighbour> who = new ArrayList<>(page.values());
        net.minecraft.util.Util.shuffle(who, level.getRandom());
        Bonds bonds = Bonds.of(level.getServer());
        while (folk.size() < Math.min(many, spare)) {
            Neighbour next = null;
            for (Neighbour n : who) {
                Soul soul = bonds.soul(n.seed);
                if (this.out.contains(n.seed) || !(named.isEmpty() ? suits(n.who().job(), purpose, folk.size()) : named.contains(n.seed)) || soul != null && soul.life != Soul.Life.SPOT || !Folks.free(level, realm, n.spot, n.seed) && (named.isEmpty() || Folks.ready(level, realm, n.spot, n.seed) == null)) continue;
                next = n;
                break;
            }
            if (next == null) break;
            who.remove(next);
            Soul soul = new Soul(next.seed, next.who());
            if (named.isEmpty() && twin(folk, soul)) continue;
            soul.spot = GlobalPos.of(level.dimension(), next.spot);
            soul.realm = realm;
            folk.add(soul);
        }
        return folk;
    }

    /** They set out. */
    Party found(ServerLevel level, Purpose purpose, @Nullable Realm home, @Nullable Realm goal, List<Soul> folk, Vec3 at, BlockPos site) {
        Party p = new Party(++this.last, purpose, home, goal, at, site);
        long now = level.getGameTime();
        for (Soul soul : folk) {
            Kit.outfit(level, soul, home);
            Kit.provisions(soul, purpose);
            soul.life = Soul.Life.SPOT;
            p.folk.add(soul);
        }
        p.set = p.folk.size();
        p.since = p.last = now;
        p.ends = now + 2 * DAY;
        p.need = Work.need(purpose, p.set);
        this.all.add(p);
        this.sort();
        return p;
    }

    /** All are home, or nobody is left: nothing more of it, but what they have to tell. */
    void over(ServerLevel level, Party p, boolean arrived) {
        if (p.guide != null) {
            Guide guide = p.guide;
            p.guide = null;
            guide.close(false);
        }
        this.litter.addAll(p.litter);
        p.litter.clear();
        this.all.remove(p);
        if (p.home != null) this.home(level, p);
        boolean told = p.sent;
        p.sent = false;
        this.sort();
        if (told && outcome != null) outcome.done(level, p.home, p.goal, p.purpose, arrived && !p.folk.isEmpty(), p.folk.size());
    }

    /** What they bring makes them better off, and the others hear about it. */
    private void home(ServerLevel level, Party p) {
        int day = Minds.day(level);
        String met = "";
        boolean liked = true;
        for (Soul s : p.folk) for (Map.Entry<UUID, Met> e : this.met.getOrDefault(s.id, Map.of()).entrySet()) if (e.getValue().day >= day - 1 && !e.getValue().how.isEmpty()) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(e.getKey());
            if (player == null) continue;
            met = player.getGameProfile().name();
            liked = !e.getValue().how.equals("foe") && !e.getValue().how.equals("rude");
        }
        // what they say of somebody counts for the whole place; for the dead, somebody asks for money
        if (!p.folk.isEmpty()) p.news.forEach((player, points) -> this.word(p.home, player, Math.clamp(points, -45, 20), points <= -25 ? -points * 2 : 0));
        for (Soul s : p.folk) {
            Kit.home(level, s, p);
            this.tales.put(s.id, new Tale(p.purpose, day, p.tally(Party.Tally.GOT), p.tally(Party.Tally.SLAIN), Math.max(0, p.set - p.folk.size()), met, liked));
        }
        if (this.tales.size() > 200) this.tales.values().removeIf(t -> t.day < day - 6);
    }

    @Nullable
    Tale tale(ServerLevel level, long soul) {
        Tale t = this.tales.get(soul);
        return t == null || t.day < Minds.day(level) - 5 ? null : t;
    }

    // ---- what they remember of players

    Met met(long soul, UUID player) {
        Map<UUID, Met> of = this.met.get(soul);
        return of == null ? Met.NEVER : of.getOrDefault(player, Met.NEVER);
    }

    void meet(ServerLevel level, long soul, UUID player, String how, @Nullable String said) {
        Met old = this.met(soul, player);
        int day = Minds.day(level);
        this.met.computeIfAbsent(soul, _ -> new HashMap<>()).put(player, new Met(old.times + (old.day == day ? 0 : 1), day, how, said == null ? old.said : said));
        this.setDirty();
    }

    /** The place will know of it, as soon as the player is there to feel it. */
    void word(Realm place, UUID player, int regard, int bounty) {
        this.words.add(new Word(place.centre(), player, regard, bounty));
        this.setDirty();
    }

    /** Nobody is left of this one but a name. */
    void dead(ServerLevel level, Soul soul) {
        this.met.remove(soul.id);
        this.tales.remove(soul.id);
        if (soul.spot != null && level.getServer().getLevel(soul.spot.dimension()) instanceof ServerLevel home) Folks.buried(home, soul.spot.pos());
        dragonrealms.saga.Sagas.of(level.getServer()).forget(soul.id);
    }

    // ---- as time goes by

    static void tick(ServerLevel level) {
        if (!RoamConfig.ON.get()) return;
        long now = level.getGameTime(), from = clock();
        Parties p = of(level);
        for (Party party : List.copyOf(p.all)) if (!dragonrealms.Safely.run("A party", () -> p.step(level, party, now)) && ++party.faults == 60) dragonrealms.Safely.run("The way home of a party", () -> p.over(level, party, false));
        long t = clock();
        if (now % 40 == 5) {
            List<Guide> seen = p.all.stream().filter(x -> x.guide != null).map(x -> x.guide).toList();
            for (int i = 0; i < seen.size(); i++) for (int j = i + 1; j < seen.size(); j++) seen.get(i).cross(seen.get(j));
        }
        if (now % 100 == 37) p.sow(level);
        slow(t, null, "sow");
        if (now % 40 == 19) p.sweep(level);
        spent += clock() - from;
    }

    private void step(ServerLevel level, Party party, long now) {
        long t = clock();
        if (party.guide != null) party.guide.tick();
        t = slow(t, party, "bodies");
        if ((now + party.id * 7L) % 20 == 0) this.second(level, party, now);
        slow(t, party, "second");
    }

    // ---- what it costs: only for those who ask

    private static boolean measures;
    private static long spent, longest, asked;
    private static String slowest = "";
    private static final Map<String, Integer> late = new TreeMap<>();

    /** The work of this thread alone, whatever else the machine is busy with. */
    private static long clock() {
        return measures ? java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime() : 0;
    }

    private static long slow(long from, @Nullable Party p, String what) {
        if (!measures) return 0;
        long now = clock(), took = now - from;
        String name = what + (p == null ? "" : " " + p.stage + " " + p.purpose);
        if (took > longest) {
            longest = took;
            slowest = name;
        }
        if (took > 4_000_000) late.merge(name, 1, Integer::sum);
        return now;
    }

    static String cost(ServerLevel level) {
        long ticks = Math.max(1, level.getGameTime() - asked);
        String text = !measures ? "measuring from now on" : String.format(Locale.ROOT, "parties %.3f ms in each of %d ticks, %.2f ms at most (%s), over 4 ms: %s", spent / 1.0E6 / ticks, ticks, longest / 1.0E6, slowest, late);
        measures = true;
        asked = level.getGameTime();
        spent = longest = 0;
        late.clear();
        return text;
    }

    /** What they have put up stays for others to take away. */
    void leave(Party p) {
        this.litter.addAll(p.litter);
        p.litter.clear();
        p.fire = null;
    }

    /** Some who could leave a place, for those who try things out. */
    List<Long> names(Realm realm, int many) {
        return this.neighbours.getOrDefault(realm.centre(), Map.of()).values().stream().filter(n -> !this.out.contains(n.seed)).limit(many).map(Neighbour::seed).toList();
    }

    int known(Realm realm) {
        return this.neighbours.getOrDefault(realm.centre(), Map.of()).size();
    }

    /** One of the companions of a player has got something: if they are all out together with others, it counts for the player. */
    /** Whether a player goes along with others now. */
    public static boolean out(ServerPlayer player) {
        return Fellows.of(player) != null;
    }

    /** Whether the world may be touched here by people: nothing of a player and nothing made by hands is near, no place and no ruin, and the rules allow it. */
    public static boolean wild(ServerLevel level, BlockPos at) {
        return Land.allowed(level) && Land.free(level, at, dragonrealms.bond.Scramble.lent(level));
    }

    /** Whether somebody has put this block there: anything made by hands, and since version 27 also earth and stone that a player has placed. */
    public static boolean built(ServerLevel level, BlockPos at, net.minecraft.world.level.block.state.BlockState state) {
        return Land.built(level, at, state);
    }

    /** Whether it does not lie or grow anywhere by itself. */
    public static boolean made(net.minecraft.world.level.block.state.BlockState state) {
        return Land.hands(state);
    }

    /** Stone that companions have put there to shore something up: they may take it away again. */
    public static void shore(ServerLevel level, BlockPos at) {
        Land.shore(level, at);
    }

    /** They have dug it out. */
    public static void gone(ServerLevel level, BlockPos at) {
        Land.gone(level, at);
    }

    public static void helped(ServerPlayer player, ItemStack stack) {
        Party p = Fellows.of(player);
        if (p != null && p.guide != null && p.guide.outing != null && Outing.common(p.purpose, stack)) Fellows.helped(player, stack.getCount());
    }

    static double near(ServerLevel level, Vec3 at) {
        double best = 1.0E9;
        for (ServerPlayer player : level.players()) if (!player.isSpectator()) best = Math.min(best, Math.hypot(player.getX() - at.x, player.getZ() - at.z));
        return best;
    }

    private int bodies() {
        int n = 0;
        for (Party p : this.all) if (p.guide != null) n += p.guide.folk.size();
        return n;
    }

    /** Once in a second for each of them. */
    private void second(ServerLevel level, Party p, long now) {
        this.setDirty();
        p.foes.values().removeIf(until -> until < now);
        if (p.folk.isEmpty()) {
            this.over(level, p, false);
            return;
        }
        if (p.stage == Party.Stage.REST) return;
        double near = near(level, p.at);
        if (p.guide != null) {
            boolean ticks = level.isPositionEntityTicking(BlockPos.containing(p.at));
            p.waits = ticks ? 0 : p.waits + 1;
            // the land around may only be late, and whoever travels with them must not lose them for that
            if (near <= GO && p.waits < (p.fellows.isEmpty() ? 6 : 60)) return;
            p.waits = 0;
            // out of sight, out of the world
            Guide guide = p.guide;
            p.guide = null;
            guide.close(false);
            p.last = now;
            return;
        }
        if (near < COME && this.bodies() + p.folk.size() <= RoamConfig.BODIES.get() && level.isPositionEntityTicking(BlockPos.containing(p.at)) && this.appear(level, p, near)) {
            p.waits = 0;
            return;
        }
        if (Fellows.expects(level, p)) {
            p.last = now;
            // whoever goes with them is here again: they are where they were, whether anybody looks or not
            for (UUID id : p.fellows.keySet()) if (level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player && player.level() == level && near < COME && level.isPositionEntityTicking(BlockPos.containing(p.at))) {
                BlockPos at = p.fire != null ? p.fire : Ways.ground(level, p.at.x, p.at.z);
                if (at != null && this.stand(level, p, at)) return;
            }
            return;
        }
        if (now - p.last < 100) return;
        Journey.advance(level, this, p, (int) Math.min(DAY, now - p.last));
        p.last = now;
    }

    /** Where they should be, or some steps from there if somebody would see them appear. */
    private boolean appear(ServerLevel level, Party p, double near) {
        RandomSource dice = level.getRandom();
        // at the fire they are where the fire is
        if (p.fire != null) return this.stand(level, p, p.fire);
        for (int i = 0; i < 10; i++) {
            double wide = i == 0 ? 0 : 4 + i * 3 + p.waits * 2, turn = dice.nextDouble() * Math.PI * 2;
            BlockPos at = Ways.ground(level, p.at.x + Math.cos(turn) * wide, p.at.z + Math.sin(turn) * wide);
            if (at == null || level.getFluidState(at.below()).is(net.minecraft.tags.FluidTags.WATER) || Realms.of(level).at(Vec3.atCenterOf(at)) != null && p.home != null && !p.home.contains(Vec3.atCenterOf(at))) continue;
            Vec3 there = Vec3.atBottomCenterOf(at);
            if (near(level, there) < 18 || !Folks.unseen(level, there) && near(level, there) < 72) continue;
            if (this.stand(level, p, at)) return true;
        }
        p.waits = Math.min(20, p.waits + 1);
        return false;
    }

    private boolean stand(ServerLevel level, Party p, BlockPos at) {
        p.at = Vec3.atBottomCenterOf(at);
        Guide guide = new Guide(level, p);
        p.guide = guide;
        if (guide.embody(Ways.spread(level, at, p.folk.size()))) return true;
        guide.close(false);
        p.guide = null;
        return false;
    }

    // ---- there is always somebody on the road

    private void sow(ServerLevel level) {
        this.tell(level);
        this.morning(level);
        // two on the same stretch of road
        for (int i = 0; i < this.all.size(); i++) for (int j = i + 1; j < this.all.size(); j++) {
            Party a = this.all.get(i), b = this.all.get(j);
            if (a.guide != null || b.guide != null || a.stage != Party.Stage.GO || b.stage != Party.Stage.GO || a.folk.isEmpty() || b.folk.isEmpty() || a.flat(b.at) > 14) continue;
            Journey.cross(level, a, b);
        }
        if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD || RoamConfig.PARTIES.get() == 0) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive()) continue;
            int here = 0;
            for (Party p : this.all) if (p.stage != Party.Stage.REST && p.flat(player.position()) < AROUND) here++;
            // not all at once
            if (here >= RoamConfig.PARTIES.get() || level.getRandom().nextInt(here == 0 ? 3 : 8) > 0) continue;
            this.sow(level, player, null, null);
            return;
        }
        // whoever is far away from everybody and has nobody to tell it to, rests
        for (Party p : this.all) if (p.free() && p.stage != Party.Stage.REST && p.guide == null && p.fellows.isEmpty() && near(level, p.at) > 700) {
            p.stage(Party.Stage.REST, level.getGameTime());
            this.leave(p);
        }
    }

    /** by place: the last day on which somebody left before the eyes of a player */
    private final Map<BlockPos, Integer> left = new HashMap<>();

    /** In the morning some of a place meet in the street and set out: whoever is there sees them go. */
    private void morning(ServerLevel level) {
        int hour = Folks.hour(level), day = Minds.day(level);
        if (!RoamConfig.PLACES.get() || hour < 400 || hour > 4200) return;
        for (ServerPlayer player : level.players()) {
            Realm realm = player.isSpectator() ? null : Realms.of(level).at(player.position());
            if (realm == null || this.left.getOrDefault(realm.centre(), -1) == day || level.getRandom().nextInt(6) > 0) continue;
            this.left.put(realm.centre(), day);
            // not every day
            if (level.getRandom().nextInt(5) < 2) continue;
            Purpose purpose = Work.fits(realm, level.getRandom());
            List<Long> who = new ArrayList<>();
            dragonrealms.people.Citizen first = null;
            for (Neighbour n : this.neighbours.getOrDefault(realm.centre(), Map.of()).values()) {
                if (who.size() >= 2 + level.getRandom().nextInt(3) || !suits(n.who().job(), purpose, who.size())) continue;
                var body = Folks.ready(level, realm, n.spot, n.seed);
                if (body == null || body.isSleeping() || first != null && first.distanceToSqr(body) > 50 * 50) continue;
                if (first == null) first = body;
                who.add(n.seed);
            }
            if (who.size() >= 2) leave(level, realm, purpose, who);
        }
    }

    /** A party comes by, somewhere around a player and out of sight. @param purpose null for whatever fits; free: adventurers or not, null for either */
    @Nullable
    Party sow(ServerLevel level, ServerPlayer player, @Nullable Purpose purpose, @Nullable Boolean free) {
        RandomSource dice = level.getRandom();
        Vec3 here = player.position(), at = null;
        for (int i = 0; i < 12 && at == null; i++) {
            double turn = dice.nextDouble() * Math.PI * 2, far = 85 + dice.nextInt(75);
            Vec3 there = here.add(Math.cos(turn) * far, 0, Math.sin(turn) * far);
            Realm realm = Realms.of(level).at(new Vec3(there.x, here.y, there.z));
            if (realm != null || Ways.wet(level, there.x, there.z)) continue;
            at = there;
        }
        if (at == null) return null;
        // half of them are at work already, the others come past
        boolean works = dice.nextInt(5) < 2;
        BlockPos site;
        if (works) site = BlockPos.containing(at);
        else {
            Vec3 way = here.subtract(at).horizontal().normalize().yRot((dice.nextFloat() - 0.5F) * 0.7F);
            site = BlockPos.containing(at.add(way.scale(190 + dice.nextInt(80))));
        }
        List<Soul> folk = List.of();
        Realm home = null;
        if (RoamConfig.PLACES.get() && (free == null ? dice.nextInt(100) < 55 : !free)) {
            List<Realm> fit = new ArrayList<>();
            for (Realm r : Realms.of(level).all()) if (this.neighbours.containsKey(r.centre()) && r.race() != dragonheroes.Race.TRITON && Math.hypot(r.centre().getX() - at.x, r.centre().getZ() - at.z) < 1300) fit.add(r);
            if (!fit.isEmpty()) {
                home = fit.get(dice.nextInt(fit.size()));
                if (purpose == null) purpose = Work.fits(home, dice);
                folk = this.pick(level, home, purpose, 1 + dice.nextInt(2) + dice.nextInt(3), List.of());
                if (folk.isEmpty()) home = null;
            }
        }
        if (free != null && !free && folk.isEmpty()) return null;
        Party p;
        if (home != null) {
            p = this.found(level, purpose, home, null, folk, at, site);
            p.from = home.centre();
        } else {
            p = this.rovers(level, player, at, site);
            if (p == null) return null;
            p.purpose = purpose != null ? purpose : p.outlaw ? Purpose.WANDER : Work.calls(level, p, dice);
            p.need = Work.need(p.purpose, p.folk.size());
            p.from = BlockPos.containing(at);
            p.at = at;
            p.site = site;
            p.done = 0;
            Arrays.fill(p.tally, 0);
            p.ends = level.getGameTime() + 3L * DAY;
            p.last = level.getGameTime();
        }
        p.stage(works && p.purpose != Purpose.WANDER ? Party.Stage.WORK : Party.Stage.GO, level.getGameTime());
        if (Camp.late(level)) {
            p.then = p.stage;
            p.stage(Party.Stage.CAMP, level.getGameTime());
        }
        this.setDirty();
        return p;
    }

    /** Adventurers: rather those who have met this player before, and new ones as long as there is room for them in the world. */
    @Nullable
    private Party rovers(ServerLevel level, ServerPlayer player, Vec3 at, BlockPos site) {
        RandomSource dice = level.getRandom();
        long now = level.getGameTime();
        List<Party> rest = new ArrayList<>();
        int many = 0;
        for (Party p : this.all) if (p.free()) {
            many += p.folk.size();
            if (p.stage != Party.Stage.REST || now - p.since < 4000) continue;
            rest.add(p);
            if (p.folk.stream().anyMatch(s -> this.met(s.id, player.getUUID()).times > 0)) for (int i = 0; i < 3; i++) rest.add(p);
        }
        if (!rest.isEmpty() && (many >= RoamConfig.ROVERS.get() || dice.nextInt(5) < 3)) return rest.get(dice.nextInt(rest.size()));
        if (many >= RoamConfig.ROVERS.get()) return null;
        boolean outlaw = RoamConfig.HOSTILE.get() && dice.nextInt(100) < RoamConfig.OUTLAWS.get();
        return this.band(level, player, at, site, outlaw, outlaw ? Threat.of(player) < 5 ? 1 + dice.nextInt(2) : 2 + dice.nextInt(Threat.of(player) < 14 ? 2 : 3) : 1 + (dice.nextInt(4) > 0 ? 1 : 0) + dice.nextInt(3) / 2 + dice.nextInt(5) / 4);
    }

    Party band(ServerLevel level, ServerPlayer player, Vec3 at, BlockPos site, boolean outlaw, int size) {
        RandomSource dice = level.getRandom();
        BlockPos start = level.getRespawnData().pos();
        int strength = Math.clamp(3 + (int) (Math.hypot(at.x - start.getX(), at.z - start.getZ()) / 260), 3, 34);
        // the robbers of the road are of the size of whom they rob
        if (outlaw) strength = Math.max(2, Math.min(strength + 2, Threat.of(player)));
        List<Soul> folk = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            Soul one = Kit.stranger(level, dice, outlaw, Math.max(1, strength + dice.nextInt(7) - 3), i);
            // two of the same name would never know who is called
            for (int n = 0; n < 5 && twin(folk, one); n++) one = Kit.stranger(level, dice, outlaw, Math.max(1, strength + dice.nextInt(7) - 3), i);
            folk.add(one);
        }
        Party p = this.found(level, Purpose.WANDER, null, null, folk, at, site);
        p.outlaw = outlaw;
        return p;
    }

    private static boolean twin(List<Soul> folk, Soul one) {
        return folk.stream().anyMatch(s -> s.shortName().equals(one.shortName()));
    }

    /** What had been left standing goes away as soon as the place is there. */
    private void sweep(ServerLevel level) {
        if (this.litter.isEmpty()) return;
        if (this.litter.removeIf(l -> {
            return level.isLoaded(l.at()) && Mine.closes(level, l);
        })) this.setDirty();
    }

    /** What has been told at home comes to those whom it is about. */
    private void tell(ServerLevel level) {
        if (this.words.isEmpty()) return;
        for (Word w : List.copyOf(this.words)) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(w.player);
            if (player == null || player.level() != level) continue;
            this.words.remove(w);
            this.setDirty();
            for (Realm r : Realms.of(level).all()) if (r.centre().equals(w.place)) {
                if (w.regard > 0) dragonrealms.crime.Law.regard(player, r, w.regard, 70);
                else if (w.regard < 0) {
                    var s = Realms.of(level).standing(r, player);
                    Realms.of(level).set(r, player, s.withRegard(s.regard() + w.regard).withBounty(s.bounty() + w.bounty));
                }
                Speech.word(player, r, w.regard, w.bounty);
            }
        }
    }

    /** Everything stops: what has been put into the world for a while stays on the list, and the bodies are gone. */
    static void stopping(net.minecraft.server.MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) for (Party p : of(level).all) if (p.guide != null) {
            Guide guide = p.guide;
            p.guide = null;
            guide.close(true);
            of(level).setDirty();
        }
    }

    List<Party> all() {
        return this.all;
    }

    static int surface(ServerLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }
}
