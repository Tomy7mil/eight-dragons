package dragonrealms.people;

import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import dragonrealms.realm.SpotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/** The people of one place who are here now, and where they do things. Not saved: the spots bring everything back. */
public final class Town {
    private static final Map<ServerLevel, Map<BlockPos, Town>> ALL = new WeakHashMap<>();

    public final Realm realm;
    final ServerLevel level;
    private final Map<BlockPos, SpotBlockEntity> spots = new LinkedHashMap<>();
    /** by spot; those who have none, by themselves */
    private final Map<Object, Citizen> people = new LinkedHashMap<>();
    private final Map<BlockPos, Room> rooms = new HashMap<>();
    private final List<Body> bodies = new ArrayList<>();
    private boolean wet, market, feast, funeral;
    private long day = Long.MIN_VALUE;
    private List<Tidings.News> news = List.of();
    private final List<Burial> buried = new ArrayList<>();
    @Nullable
    private Citizen musician;
    @Nullable
    private BlockPos fire;
    private long fireUntil;
    private final java.util.Set<Citizen> runners = new java.util.HashSet<>();
    private final java.util.Set<java.util.UUID> helped = new java.util.HashSet<>();
    private final Map<java.util.UUID, Long> remarks = new HashMap<>(), gifts = new HashMap<>();
    /** what the people have heard of, once somebody has asked */
    @Nullable
    List<Hints.Place> places;
    @Nullable
    private Kin kin;
    /** computing ways is what costs most: only so many in a tick */
    private long pathTick;
    private int paths;

    private Town(ServerLevel level, Realm realm) {
        this.level = level;
        this.realm = realm;
    }

    public static Town of(ServerLevel level, Realm realm) {
        return ALL.computeIfAbsent(level, _ -> new HashMap<>()).computeIfAbsent(realm.centre(), _ -> new Town(level, realm));
    }

    static void tickAll(ServerLevel level) {
        Map<BlockPos, Town> here = ALL.get(level);
        long from = System.nanoTime();
        if (here != null) for (Town town : List.copyOf(here.values())) if (!town.people.isEmpty()) dragonrealms.Safely.run("A town", town::tick);
        spent += System.nanoTime() - from;
    }

    /** what the heads of all take, in nanoseconds since the last time that somebody asked */
    static long spent, whole;
    private static long asked;

    static String cost(ServerLevel level) {
        long ticks = Math.max(1, level.getGameTime() - asked);
        String text = String.format(java.util.Locale.ROOT, "minds %.3f ms, minds and bodies %.3f ms in each of %d ticks", spent / 1.0E6 / ticks, whole / 1.0E6 / ticks, ticks);
        asked = level.getGameTime();
        spent = 0;
        whole = 0;
        return text;
    }

    /** a day of feast or market because somebody said so */
    String forced = "";

    /** what they teach each other */
    final Yard yard = new Yard(this);

    private void tick() {
        long time = this.level.getGameTime() + Math.floorMod(this.realm.centre().hashCode(), 20);
        if (time % 10 == 3 && !this.bodies.isEmpty()) this.bodies();
        if (time % 10 == 7) this.smoke();
        if (time % 20 == 11) this.hour();
        if (time % 20 == 15) Thieves.tick(this.level, this);
        if (time % 40 == 19) this.plans.tick(this.level);
    }

    // ---- the days

    /** once a second: what day it is, and whether it rains */
    private void hour() {
        long clock = this.level.getDefaultClockTime(), day = Math.floorDiv(clock, 24000L);
        int hour = Routine.hour(this.level);
        this.wet = this.level.isRaining() && this.level.canSeeSky(this.realm.centre().above(20));
        this.market = Math.floorMod(day + this.realm.seed(), 5L) == 0 && hour > 500 && hour < 11500 || this.forced.equals("market");
        this.feast = PeopleConfig.FEASTS.get() && this.people.size() > 5 && (Math.floorMod(day + (this.realm.seed() >> 8), 11L) == 4 || day == this.party) && hour > 10600 && hour < 16400 || this.forced.equals("feast");
        this.funeral = hour > 8800 && hour < 10400;
        if (this.day != day) {
            // new clothes are for the morning
            this.dress();
            if (this.day != Long.MIN_VALUE) Dreams.day(this.level, this);
            this.day = day;
            this.buried.removeIf(b -> b.day < day);
        }
        this.yard.tick(this.level);
        this.news = Tidings.of(this.level).here(this.level, this.realm);
        this.fortune = null;
        if (this.musician != null && (this.musician.isRemoved() || !this.musician.isAlive())) this.musician = null;
    }

    /** a day on which everybody goes to the stalls */
    boolean market() {
        return this.market;
    }

    /** the evening of a feast */
    boolean feasts() {
        return this.feast;
    }

    boolean wet() {
        return this.wet;
    }

    /** the game time until which nobody goes out who does not have to */
    private long alert;

    /** There is danger before the gate: those who do not fight stay at home for so long, or 0 when it is over. */
    void alert(int ticks) {
        this.alert = this.level.getGameTime() + ticks;
    }

    boolean alerted() {
        return this.level.getGameTime() < this.alert;
    }

    /** how the place is doing, as it was a moment ago */
    private dragonrealms.accord.Fortunes.@Nullable Fortune fortune;

    dragonrealms.accord.Fortunes.Fortune fortune() {
        if (this.fortune == null) this.fortune = dragonrealms.accord.Fortunes.of(this.level, this.realm);
        return this.fortune;
    }

    List<Tidings.News> news() {
        return this.news;
    }

    private record Burial(long soul, long day) {
    }

    /** Whether somebody whom this one was fond of is being buried now. */
    boolean mourns(Citizen who) {
        if (!this.funeral || this.buried.isEmpty()) return false;
        for (Burial b : this.buried) if (b.day == this.day && (Kin.pair(b.soul, who.soul()) % 100 < 24 || who.mind.is(Trait.PIOUS))) return true;
        return false;
    }

    /** where there is something to look at, or null */
    @Nullable
    private Vec3 show;

    void show(@Nullable Vec3 at) {
        this.show = at;
    }

    @Nullable
    Vec3 show() {
        return this.show;
    }

    // ---- music

    @Nullable
    Citizen musician() {
        return this.musician;
    }

    void plays(Citizen who) {
        this.musician = who;
    }

    void stops(Citizen who) {
        if (this.musician == who) this.musician = null;
    }

    /** Everybody puts on what the place can pay for now. */
    public void dress() {
        for (Citizen c : this.people.values()) if (!c.guest) c.means(this.fortune().step());
    }

    // ---- stories and quarrels

    @Nullable
    private Citizen teller, loud;
    private boolean settled;

    @Nullable
    Citizen teller() {
        if (this.teller != null && (this.teller.isRemoved() || !this.teller.isAlive())) this.teller = null;
        return this.teller;
    }

    void tells(Citizen who) {
        this.teller = who;
    }

    int listeners() {
        int n = 0;
        for (Citizen c : this.people.values()) if (this.teller != null && c != this.teller && c.act() == Act.LISTEN && c.distanceToSqr(this.teller) < 36) n++;
        return n;
    }

    /** who has begun the quarrel that everybody hears, or null */
    @Nullable
    Citizen quarrel() {
        if (this.loud != null && (this.loud.isRemoved() || !this.loud.isAlive())) this.loud = null;
        return this.loud;
    }

    /** game time from which on nerves are thin enough again */
    private long calm;

    boolean mayQuarrel() {
        return this.level.getGameTime() > this.calm;
    }

    void quarrels(Citizen who) {
        this.calm = this.level.getGameTime() + 9000;
        this.loud = who;
        this.settled = false;
    }

    boolean settled() {
        return this.settled;
    }

    void settles() {
        this.settled = true;
    }

    void hushes(Citizen who) {
        if (this.teller == who) this.teller = null;
        if (this.loud == who) this.loud = null;
    }

    /** a child of a player who is about, or null. Looked for once in a second at most */
    private net.minecraft.world.entity.@Nullable LivingEntity kid;
    private long kidAt = -99;

    net.minecraft.world.entity.@Nullable LivingEntity kid(ServerLevel level) {
        if (level.getGameTime() - this.kidAt > 60) {
            this.kidAt = level.getGameTime();
            this.kid = null;
            for (ServerPlayer player : level.players()) if (this.realm.contains(player.position())) {
                var all = level.getEntitiesOfClass(dragonrealms.bond.Child.class, player.getBoundingBox().inflate(30), c -> c.isAlive() && !c.isSleeping());
                if (!all.isEmpty()) this.kid = all.getFirst();
            }
        }
        return this.kid;
    }

    // ---- plans
    final Plans plans = new Plans(this);

    // ---- fire

    /** One of the people looks around for a fire, another one every time. */
    private void smoke() {
        long now = this.level.getGameTime();
        if (this.fire != null) {
            if (now > this.fireUntil || !this.burns(this.fire)) {
                BlockPos next = now > this.fireUntil ? null : this.flames(this.fire, 5);
                if (next != null) this.fire = next;
                else {
                    this.fire = null;
                    this.runners.clear();
                    if (now <= this.fireUntil) this.out();
                }
            }
            return;
        }
        if (this.people.isEmpty()) return;
        int n = this.level.getRandom().nextInt(this.people.size());
        for (Citizen c : this.people.values()) if (n-- == 0) {
            if (!c.awake() || c.routine.near > 64) return;
            BlockPos found = this.flames(c.blockPosition(), 6);
            if (found != null) this.burn(found);
            return;
        }
    }

    /** There is a fire: whoever dares brings water, and the rest get out of the way. */
    void burn(BlockPos at) {
        this.fire = at.immutable();
        this.fireUntil = this.level.getGameTime() + 1800;
        this.runners.clear();
        this.level.playSound(null, at, net.minecraft.sounds.SoundEvents.BELL_BLOCK, net.minecraft.sounds.SoundSource.NEUTRAL, 1.5F, 1.2F);
    }

    /** The last flame is out. */
    private void out() {
        for (ServerPlayer player : this.level.players()) if (this.helped.remove(player.getUUID())) {
            dragonrealms.crime.Law.regard(player, this.realm, 6, 60);
            player.sendOverlayMessage(Component.translatable("people.dragon_realms.fire.thanks"));
            for (Citizen c : this.people.values()) if (c.distanceToSqr(player) < 200 && c.awake()) Minds.remember(player, c, Deed.HELPED);
        }
        this.helped.clear();
    }

    /** A player has put out a flame of it. */
    void helps(ServerPlayer player) {
        if (this.fire != null) this.helped.add(player.getUUID());
    }

    @Nullable
    BlockPos fire() {
        return this.fire;
    }

    /** Six are enough for a chain of buckets, and nobody who is afraid. */
    boolean runs(Citizen who) {
        if (this.runners.contains(who)) return true;
        return !who.mind.is(Trait.SHY) && this.runners.size() < 6 && !who.fight.on() && this.runners.add(who);
    }

    private boolean burns(BlockPos at) {
        return this.level.isLoaded(at) && this.level.getBlockState(at).getBlock() instanceof net.minecraft.world.level.block.BaseFireBlock;
    }

    @Nullable
    private BlockPos flames(BlockPos from, int r) {
        // braziers and hearths burn on something that is meant to burn for ever
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-r, -3, -r), from.offset(r, 3, r)))
            if (this.level.isLoaded(p) && this.level.getBlockState(p).is(net.minecraft.world.level.block.Blocks.FIRE) && !this.level.getBlockState(p.below()).is(net.minecraft.tags.BlockTags.INFINIBURN_OVERWORLD)) return p.immutable();
        return null;
    }

    /** A bucket of water over it. @return whether nothing burns there any more */
    boolean quench(BlockPos at) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 2, 2))) if (this.burns(p)) this.level.removeBlock(p, false);
        this.level.playSound(null, at, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.BLOCKS, 0.6F, 1);
        return this.flames(at, 4) == null;
    }

    // ---- what they say to players

    /** Set by the command to try things out: players in creative mode are spoken to as well. */
    static boolean TRIES;

    /** Not all at once, and never the whole day long. */
    boolean mayRemark(ServerPlayer player) {
        return this.level.getGameTime() > this.remarks.getOrDefault(player.getUUID(), 0L);
    }

    void remarked(ServerPlayer player) {
        this.remarks.put(player.getUUID(), this.level.getGameTime() + (TRIES ? 40 : 220 + this.level.getRandom().nextInt(260)));
    }

    /** One loaf a day for each player in trouble. */
    boolean gives(ServerPlayer player) {
        long day = this.level.getGameTime() / 24000;
        Long last = this.gifts.put(player.getUUID(), day);
        return last == null || last != day;
    }

    /** Has killed something a moment ago, with these hands. */
    boolean bloody(ServerPlayer player) {
        Long at = BLOOD.get(player.getUUID());
        return at != null && this.level.getGameTime() - at < 900 && at <= this.level.getGameTime();
    }

    static boolean fresh(ServerPlayer player) {
        Long at = BLOOD.get(player.getUUID());
        return at != null && player.level().getGameTime() - at < 700 && at <= player.level().getGameTime();
    }

    private static final Map<java.util.UUID, Long> BLOOD = new HashMap<>();

    /** A player has killed a person or a beast that bleeds. */
    static void blood(ServerPlayer player) {
        BLOOD.put(player.getUUID(), player.level().getGameTime());
    }

    // ---- the dead

    /** Somebody lies here. */
    void lies(Body body) {
        if (!this.bodies.contains(body)) this.bodies.add(body);
    }

    /** Whoever passes by one of them sees it. */
    private void bodies() {
        this.bodies.removeIf(net.minecraft.world.entity.Entity::isRemoved);
        for (Body body : this.bodies) {
            if (body.found || body.carrier() != null || this.level.getGameTime() - body.died < 40) continue;
            for (Citizen c : this.people.values()) {
                if (c.distanceToSqr(body) > 13 * 13 || !c.awake() || !c.fair() || c.fight.on() || !c.notices(body)) continue;
                this.found(body, c);
                break;
            }
        }
    }

    private void found(Body body, Citizen by) {
        body.found();
        this.lost(body.guise(), null);
        by.routine.leave();
        by.act(Act.GASP);
        Voices.shout(by);
        Said.tell(by, Component.translatable("people.dragon_realms.body.found." + by.getRandom().nextInt(4), body.guise().name()));
        // whoever is caught beside the dead has a lot to explain
        ServerPlayer killer = body.killer == null ? null : this.level.getServer().getPlayerList().getPlayer(body.killer);
        if (killer != null && killer.level() == this.level && killer.distanceToSqr(body) < 12 * 12 && by.sees(killer) && onCaught.test(by, killer)) return;
        if (by.job().fights) by.fight.search(body.position(), 900);
        else by.fear.fright(body.position(), 260);
        this.search(body.position(), 3, 900);
    }

    /** It is known that somebody has died: tomorrow they are buried. @param by who did it, if it is known and was a player */
    void lost(Guise dead, @Nullable ServerPlayer by) {
        Tidings.News news = Tidings.tell(this.level, this.realm, Tidings.Sort.KILLED, dead.seed(), by == null ? "" : by.getGameProfile().name(), Component.literal(dead.name()), by == null ? null : by.getUUID());
        this.buried.add(new Burial(dead.seed(), Math.floorDiv(this.level.getDefaultClockTime(), 24000L) + (Routine.hour(this.level) < 8000 ? 0 : 1)));
        Vec3 at = by == null ? null : by.position();
        for (Citizen c : this.people.values()) if (at != null && c.distanceToSqr(at) < 400 && c.awake()) c.mind.hear(this.level, news);
    }

    /** Something that those who are there see, and the rest will hear about. */
    public void tell(Tidings.News news, Vec3 at) {
        this.news = Tidings.of(this.level).here(this.level, this.realm);
        for (Citizen c : this.people.values()) if (c.distanceToSqr(at) < 500 && c.awake()) c.mind.hear(this.level, news);
    }

    /** The law: somebody has been seen beside a body. @return whether it takes the matter into its hands */
    public static java.util.function.BiPredicate<Citizen, ServerPlayer> onCaught = (_, _) -> false;

    /** game time until which nobody calls for the guard again: they are on their way */
    private long cried;

    /** @return whether a cry for help is something new now */
    boolean cries() {
        long now = this.level.getGameTime();
        if (now < this.cried && this.cried - now < 1000) return false;
        this.cried = now + 300;
        return true;
    }

    /** Somebody has cried for help there: the closest guards run, and if there are not two of them on their feet those who sleep near by get up. */
    void rouse(Vec3 at) {
        java.util.Comparator<Citizen> close = java.util.Comparator.comparingDouble(c -> c.distanceToSqr(at));
        List<Citizen> free = new ArrayList<>(this.guards().stream().filter(c -> c.awake() && !c.fight.on() && !c.routine.follows() && c.visitor == null && c.distanceToSqr(at) < 80 * 80).sorted(close).limit(3).toList());
        if (free.size() < 2) free.addAll(this.guards().stream().filter(c -> c.isSleeping() && c.distanceToSqr(at) < 50 * 50).sorted(close).limit(2).toList());
        for (Citizen c : free) c.fight.search(at, 600);
    }

    /** Some guards go there and look into every corner around. */
    void search(Vec3 at, int most, int ticks) {
        this.guards().stream().filter(c -> c.awake() && !c.fight.on() && !c.routine.follows() && c.distanceToSqr(at) < 70 * 70).sorted(java.util.Comparator.comparingDouble(c -> c.distanceToSqr(at))).limit(most).forEach(c -> c.fight.search(at, ticks));
    }

    static void forgetAll() {
        BLOOD.clear();
        ALL.clear();
    }

    /** Everybody who is here now. */
    public Collection<Citizen> people() {
        return this.people.values();
    }

    /** Those who fight, awake or not. */
    public List<Citizen> guards() {
        return this.people.values().stream().filter(c -> c.job().fights && c.isAlive()).toList();
    }

    /** Whether somebody of that trade lives here, at home or not, and is neither dead nor on a journey. */
    public boolean has(Job job) {
        for (SpotBlockEntity spot : this.spots.values()) {
            if (spot.isRemoved() || spot.job() != job) continue;
            if (Lives.of(this.level).at(spot.getBlockPos()).died != 0 || dragonrealms.bond.Bonds.away(this.level, spot, this.realm) || dragonrealms.roam.Parties.away(this.level, spot, this.realm)) continue;
            long soul = Settling.guise(this.level, spot, this.realm).seed();
            if (!Fates.away(this.level, soul) && !Thieves.away(this.level, soul)) return true;
        }
        return false;
    }

    /** the day of a feast that nobody had expected, and the clock of the world */
    private long party = Long.MIN_VALUE;

    /** This evening, or tomorrow if it is over already, there is music in the square. */
    void celebrate(int days) {
        this.party = Math.floorDiv(this.level.getDefaultClockTime(), 24000L) + (Routine.hour(this.level) > 14000 ? days : days - 1);
    }

    void meet(SpotBlockEntity spot) {
        this.spots.put(spot.getBlockPos(), spot);
    }

    Kin kin() {
        if (this.kin == null || this.level.getGameTime() > this.kin.old) this.kin = new Kin(this, this.spots.values());
        return this.kin;
    }

    // ---- a theft to be cleared up

    /** Who has done it this time: always the same one for the same number, and never somebody who fights. 0 if there is nobody. */
    public long suspect(long number) {
        long best = 0, least = Long.MAX_VALUE;
        for (Guise g : this.kin().all()) {
            if (g.job().fights || g.job() == Job.PRIEST || g.job() == Job.LORD || g.age().child() || Thieves.away(this.level, g.seed())) continue;
            long h = (g.seed() ^ number) * 0x9E3779B97F4A7C15L >>> 1;
            if (h < least) {
                least = h;
                best = g.seed();
            }
        }
        return best;
    }

    @Nullable
    public Guise guise(long soul) {
        for (Guise g : this.kin().all()) if (g.seed() == soul) return g;
        return null;
    }

    /** "to the north, some twenty paces": where that one lives, from where another one stands */
    public Component whereabouts(Citizen from, long soul) {
        BlockPos spot = this.kin().spot(soul);
        if (spot == null) spot = this.realm.centre();
        Citizen citizen = this.at(spot);
        return Hints.steps(from.position(), citizen != null ? citizen.home : spot);
    }

    /** One word about what that one is like. */
    public Component character(long soul) {
        Guise g = this.guise(soul);
        if (g == null) return Component.empty();
        var traits = Trait.of(g);
        return traits.isEmpty() ? g.title() : traits.iterator().next().title(g.woman());
    }

    /** The one whom a player has found out gives up. */
    public static void confess(ServerPlayer player, Citizen who) {
        if (who.town == null) return;
        Citizen guard = who.town.nearest(who, 60, c -> c.job().fights && c.awake() && !c.fight.on());
        if (guard != null) Thieves.arrest(player.level(), who, guard);
        else who.act(Act.HANDS_UP);
    }

    /** Somebody has died or come: who is who has changed. */
    void stirred() {
        this.kin = null;
    }

    @Nullable
    Citizen at(BlockPos spot) {
        Citizen citizen = this.people.get(spot);
        if (citizen != null && citizen.isRemoved()) {
            this.people.remove(spot);
            return null;
        }
        return citizen;
    }

    void put(Object spot, Citizen citizen) {
        this.people.put(spot instanceof BlockPos at ? at.immutable() : spot, citizen);
    }

    void forget(Object spot, Citizen citizen) {
        this.people.remove(spot, citizen);
    }

    /** Whose bed it is, by its head, or null. */
    @Nullable
    SpotBlockEntity owner(BlockPos bed) {
        for (SpotBlockEntity spot : this.spots.values()) if (spot.home().distManhattan(bed) <= 1 && this.level.getBlockState(spot.home()).getBlock() instanceof net.minecraft.world.level.block.BedBlock) return spot;
        return null;
    }

    /** Spots of a trade that are loaded, the closest first. */
    List<BlockPos> spots(Predicate<Job> job, Vec3 from) {
        List<BlockPos> found = new ArrayList<>();
        for (var it = this.spots.values().iterator(); it.hasNext(); ) {
            SpotBlockEntity spot = it.next();
            if (spot.isRemoved()) it.remove();
            else if (job.test(spot.job())) found.add(spot.getBlockPos());
        }
        found.sort(java.util.Comparator.comparingDouble(p -> p.distToCenterSqr(from)));
        return found;
    }

    @Nullable
    Citizen nearest(Citizen from, double range, Predicate<Citizen> wanted) {
        Citizen best = null;
        double close = range * range;
        for (Citizen c : this.people.values()) {
            if (c == from || !c.isAlive() || c.isRemoved()) continue;
            double d = c.distanceToSqr(from);
            if (d < close && wanted.test(c)) {
                close = d;
                best = c;
            }
        }
        return best;
    }

    /** Where one can stand and sit around a place. Looked at again after some minutes, as players build. */
    Room room(BlockPos at, int radius) {
        Room room = this.rooms.get(at);
        if (room == null || this.level.getGameTime() > room.old) this.rooms.put(at.immutable(), room = Room.look(this.level, at, radius));
        return room;
    }

    @Nullable
    private Room square;

    /** The ground in the middle of the place where people walk: not the top of the fountain or of the monument that stands there. */
    Room square() {
        if (this.square != null && this.level.getGameTime() <= this.square.old) return this.square;
        BlockPos centre = this.realm.centre();
        Room best = Room.look(this.level, centre, 18);
        for (int i = 0; i < 12 && best.floor.size() < 160; i++) {
            double turn = i * Math.PI / 4 + (i > 7 ? 0.4 : 0), far = i < 8 ? 9 : 14;
            BlockPos there = Roads.surface(this.level, centre.getX() + 0.5 + Math.cos(turn) * far, centre.getZ() + 0.5 + Math.sin(turn) * far);
            if (there == null || Math.abs(there.getY() - centre.getY()) > 6) continue;
            Room other = Room.look(this.level, centre, there, 18);
            if (other.floor.size() > best.floor.size()) best = other;
        }
        return this.square = best;
    }

    /** Whether one more way may be worked out in this tick. */
    boolean mayPath() {
        long now = this.level.getGameTime();
        if (now != this.pathTick) {
            this.pathTick = now;
            this.paths = 0;
        }
        return this.paths++ < 2;
    }
}
