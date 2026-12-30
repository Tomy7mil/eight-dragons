package dragonrealms.people;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonheroes.Chimes;
import dragonrealms.DragonRealms;
import dragonrealms.build.Districts;
import dragonrealms.build.Gates;
import dragonrealms.crime.Law;
import dragonrealms.crime.Payloads;
import dragonrealms.crime.Worth;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Some of the honest people are not. By day they trade like anybody; now and then something changes hands. Whoever finds them out can call the guard, or keep
 * quiet for a price: money, things, a share, what they know, a favour, or that they go away. They do not all take it the same way.
 */
public final class Thieves extends SavedData {
    /** What a thief has in mind about somebody who knows. */
    private enum Plot {NONE, CHEAT, FLEE, TRAP, DENOUNCE}

    /** What there is between a thief and a player who has found them out. */
    private static final class Deal {
        static final Codec<Deal> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("evidence", 0).forGetter(d -> d.evidence), Codec.INT.optionalFieldOf("burden", 0).forGetter(d -> d.burden), Codec.INT.optionalFieldOf("share", 0).forGetter(d -> d.share),
                Codec.INT.optionalFieldOf("due", 0).forGetter(d -> d.due), Codec.INT.optionalFieldOf("owed", 0).forGetter(d -> d.owed), Codec.INT.optionalFieldOf("plot", 0).forGetter(d -> d.plot.ordinal()), Codec.INT.optionalFieldOf("when", 0).forGetter(d -> d.when),
                Codec.STRING.optionalFieldOf("service", "").forGetter(d -> d.service)).apply(i, Deal::new));
        /** 1 hearsay, 2 the things in the pockets, 3 seen with one's own eyes */
        int evidence;
        /** how much has been asked of them already */
        int burden;
        /** emeralds of every payment, the day of the next one, and what has not been collected */
        int share, due, owed;
        Plot plot = Plot.NONE;
        /** the day on which it happens; and what they have promised to do, with its day after a colon */
        int when;
        String service = "";

        Deal() {
        }

        private Deal(int evidence, int burden, int share, int due, int owed, int plot, int when, String service) {
            this.evidence = evidence;
            this.burden = burden;
            this.share = share;
            this.due = due;
            this.owed = owed;
            this.plot = Plot.values()[Math.floorMod(plot, Plot.values().length)];
            this.when = when;
            this.service = service;
        }
    }

    /** One thief: what is hidden at home, and until which day they are not seen. */
    private static final class Rogue {
        static final Codec<Rogue> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("soul").forGetter(r -> r.soul), ItemStack.CODEC.listOf().optionalFieldOf("loot", List.of()).forGetter(r -> r.loot.stream().filter(s -> !s.isEmpty()).toList()),
                Codec.INT.optionalFieldOf("away", 0).forGetter(r -> r.away), Codec.INT.optionalFieldOf("honest", 0).forGetter(r -> r.honest), Codec.unboundedMap(UUIDUtil.STRING_CODEC, Deal.CODEC).optionalFieldOf("deals", Map.of()).forGetter(r -> r.deals)).apply(i, Rogue::new));
        final long soul;
        final List<ItemStack> loot;
        int away, honest;
        final Map<UUID, Deal> deals;

        Rogue(long soul, List<ItemStack> loot, int away, int honest, Map<UUID, Deal> deals) {
            this.soul = soul;
            this.loot = new ArrayList<>(loot);
            this.away = away;
            this.honest = honest;
            this.deals = new HashMap<>(deals);
        }
    }

    /** How a player stands with the guild. @param points what they have stolen for it, more or less; tribute: the day of the last one */
    private record Member(int points, int tribute) {
        static final Codec<Member> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("points").forGetter(Member::points), Codec.INT.optionalFieldOf("tribute", 0).forGetter(Member::tribute)).apply(i, Member::new));
    }

    private static final Codec<Thieves> CODEC = RecordCodecBuilder.create(i -> i.group(Rogue.CODEC.listOf().fieldOf("rogues").forGetter(t -> List.copyOf(t.all.values())), Codec.unboundedMap(UUIDUtil.STRING_CODEC, Member.CODEC).optionalFieldOf("guild", Map.of()).forGetter(t -> t.guild)).apply(i, Thieves::new));
    private static final SavedDataType<Thieves> TYPE = new SavedDataType<>(DragonRealms.id("thieves"), Thieves::new, CODEC, null);
    private static final String MENU = "hush";
    /** days between payments; days in the cell; and a day so far away that it never comes */
    private static final int EVERY = 3, JAIL = 4, FOREVER = Integer.MAX_VALUE;

    private final Map<Long, Rogue> all = new HashMap<>();
    private final Map<UUID, Member> guild = new HashMap<>();
    /** players who have been robbed, and until when they are left in peace */
    private static final Map<UUID, Long> ROBBED = new HashMap<>();
    /** gates that somebody opens tonight, by the centre of the place: the player who comes, and when it shuts again */
    private static final Map<BlockPos, UUID> DOORS = new HashMap<>();
    private static final Map<BlockPos, Long> OPEN = new HashMap<>();

    /** Set by whoever keeps the companions: somebody has to go with a player for some days, like it or not. */
    public interface Service {
        /** @return false if there is no room for one more */
        boolean serve(ServerPlayer player, Citizen who, int days);
    }

    @Nullable
    public static Service service;

    private Thieves() {
    }

    private Thieves(List<Rogue> rogues, Map<UUID, Member> guild) {
        for (Rogue r : rogues) this.all.put(r.soul, r);
        this.guild.putAll(guild);
    }

    // ---- the guild keeps its books here too

    /** What a player has done for the guild, or -1 if they are not of it. */
    static int points(ServerPlayer player) {
        Member m = of(player.level()).guild.get(player.getUUID());
        return m == null ? -1 : m.points;
    }

    static void points(ServerPlayer player, int points) {
        Thieves all = of(player.level());
        Member m = all.guild.get(player.getUUID());
        all.guild.put(player.getUUID(), new Member(points, m == null ? Minds.day(player.level()) : m.tribute));
        all.setDirty();
    }

    /** Whether there is a part of the takings waiting for who has got to the top. */
    static boolean tribute(ServerPlayer player, int every) {
        Member m = of(player.level()).guild.get(player.getUUID());
        return m != null && Minds.day(player.level()) - m.tribute >= every;
    }

    static void tributePaid(ServerPlayer player) {
        Thieves all = of(player.level());
        all.guild.computeIfPresent(player.getUUID(), (_, m) -> new Member(m.points, Minds.day(player.level())));
        all.setDirty();
    }

    /** Some thief owes this player a favour: has asked for nothing, or has a deal with them. */
    static boolean favoured(ServerPlayer player) {
        for (Rogue r : of(player.level()).all.values()) {
            Deal d = r.deals.get(player.getUUID());
            if (d != null && (d.share > 0 || d.burden > 0) || Minds.since(player, r.soul, Deed.KEPT_SECRET) >= 0) return true;
        }
        return false;
    }

    static void clear() {
        ROBBED.clear();
        DOORS.clear();
        OPEN.clear();
    }

    private static Thieves of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private static Rogue rogue(ServerLevel level, long soul) {
        Thieves all = of(level);
        all.setDirty();
        return all.all.computeIfAbsent(soul, s -> new Rogue(s, List.of(), 0, 0, Map.of()));
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("thief." + DragonRealms.ID + "." + key, with);
    }

    private static Component any(Citizen who, String key, Object... with) {
        String k = "thief." + DragonRealms.ID + "." + key;
        int n = Said.count(k);
        return Component.translatable(n == 0 ? k : k + "." + who.getRandom().nextInt(n), with);
    }

    // ---- who

    /** Comes out of the seed, as everything else: some four of every hundred in towns and cities, and hardly ever anybody in a hamlet. */
    static boolean is(Guise who) {
        if (who.job().fights || who.job() == Job.LORD || who.job() == Job.PRIEST || who.age().child()) return false;
        var traits = Trait.of(who);
        if (traits.contains(Trait.HONEST) || traits.contains(Trait.PIOUS)) return false;
        int d = who.dice(71) % 100;
        return d < (who.kind().small() ? 3 : 7) + (traits.contains(Trait.GREEDY) ? 6 : 0) + (who.job() == Job.BEGGAR ? 8 : 0);
    }

    static boolean is(Citizen who) {
        if (!who.fair() || who.guest || who.town == null || who.spot == null || !is(who.guise())) return false;
        Rogue r = of((ServerLevel) who.level()).all.get(who.soul());
        return r == null || r.honest <= Minds.day((ServerLevel) who.level());
    }

    /** In a cell, or gone for good. */
    /** Whether a player and this one have something to do with each other that is not over. */
    static boolean tied(ServerLevel level, long soul) {
        Rogue r = of(level).all.get(soul);
        return r != null && !r.deals.isEmpty();
    }

    static boolean away(ServerLevel level, long soul) {
        Rogue r = of(level).all.get(soul);
        return r != null && r.away > Minds.day(level);
    }

    /** Once a day at most, and never those who have nothing. */
    static boolean robs(ServerPlayer player) {
        // nobody steals from a shadow of the guild
        return Guild.rank(player) < 3 && ROBBED.getOrDefault(player.getUUID(), 0L) < player.level().getGameTime();
    }

    // ---- what they take

    static void took(ServerLevel level, Citizen thief, ItemStack loot, @Nullable ServerPlayer from, @Nullable Citizen owner) {
        Rogue r = rogue(level, thief.soul());
        r.loot.add(loot.copy());
        while (r.loot.size() > 6) r.loot.removeFirst();
        if (from != null) {
            ROBBED.put(from.getUUID(), level.getGameTime() + 24000 * 2);
            catches(from, thief, 3);
        }
        if (thief.town != null) Tidings.tell(level, thief.town.realm, Tidings.Sort.THEFT, owner == null ? 0 : owner.soul(), "", loot.getHoverName(), null);
    }

    /** Something out of the pockets of a neighbour. */
    static ItemStack lift(ServerLevel level, Citizen thief, @Nullable Citizen owner) {
        if (owner == null) return ItemStack.EMPTY;
        List<ItemStack> pockets = owner.pockets().stream().filter(s -> !s.isEmpty()).toList();
        if (pockets.isEmpty()) return ItemStack.EMPTY;
        ItemStack stack = pockets.get(thief.getRandom().nextInt(pockets.size()));
        ItemStack loot = stack.copy();
        stack.setCount(0);
        return loot;
    }

    static List<ItemStack> loot(Citizen who) {
        Rogue r = who.level() instanceof ServerLevel level ? of(level).all.get(who.soul()) : null;
        return r == null ? List.of() : r.loot;
    }

    static void mark(ServerPlayer player, Citizen who, int ticks) {
        PacketDistributor.sendToPlayer(player, new Payloads.Mark(who.getId(), ticks));
    }

    // ---- finding out

    /** Somebody has seen something. @return whether they did not know it that well before */
    static boolean catches(ServerPlayer player, Citizen who, int evidence) {
        Deal deal = rogue(player.level(), who.soul()).deals.computeIfAbsent(player.getUUID(), _ -> new Deal());
        if (deal.evidence >= evidence) return false;
        deal.evidence = evidence;
        return true;
    }

    @Nullable
    private static Deal deal(ServerPlayer player, Citizen who) {
        Rogue r = of(player.level()).all.get(who.soul());
        return r == null ? null : r.deals.get(player.getUUID());
    }

    static int evidence(ServerPlayer player, Citizen who) {
        Deal deal = deal(player, who);
        return deal == null ? 0 : deal.evidence;
    }

    /** A hand in their pockets has met what is not theirs. */
    public static void searched(ServerPlayer player, Citizen who) {
        if (is(who) && !loot(who).isEmpty() && catches(player, who, 2)) player.sendOverlayMessage(text("found", who.getDisplayName()).withColor(0xFFC860));
    }

    /** The name of a thief of the place that this one has heard whispers about, or nothing. */
    static String whispers(ServerPlayer player, Citizen who) {
        if (who.town == null) return "";
        for (Citizen c : who.town.people()) if (c != who && is(c) && Kin.pair(c.soul(), who.soul()) % 3 == 0) {
            catches(player, c, 1);
            return c.getDisplayName().getString();
        }
        return "";
    }

    /** Something that is not told to everybody, and is true. */
    @Nullable
    static Component secret(ServerPlayer player, Citizen who) {
        if (who.town == null) return null;
        String thief = whispers(player, who);
        if (!thief.isEmpty()) return any(who, "secret.thief", thief);
        BlockPos way = Districts.ivy(who.town.realm);
        return way != null ? text("secret.ivy", Hints.steps(who.position(), way)) : null;
    }

    /** The victim, or anybody else, has laid a hand on one who runs. @return whether this was a thief at work */
    public static boolean grab(ServerPlayer player, Citizen who) {
        if (who.heist == null || !who.heist.guilty()) return false;
        catches(player, who, 3);
        who.heist.restore(player);
        who.heist.caught();
        return true;
    }

    /** At it, or running with it: whoever strikes one now has nothing to answer for. */
    public static boolean guilty(Citizen who) {
        return who.heist != null && (who.heist.guilty() || who.act() == Act.HANDS_UP);
    }

    // ---- the guard

    /** They give themselves up and are taken to the cell; for some days nobody sees them. */
    static void arrest(ServerLevel level, Citizen thief, Citizen guard) {
        if (thief.town == null || thief.routine.follows()) return;
        if (thief.heist != null && thief.heist.mark() != null) thief.heist.restore(thief.heist.mark());
        thief.heist = null;
        thief.act(Act.HANDS_UP);
        guard.say("thief." + DragonRealms.ID + ".arrest." + guard.getRandom().nextInt(3));
        level.playSound(null, guard, Chimes.WHISTLE, SoundSource.NEUTRAL, 1.2F, 1);
        Realm realm = thief.town.realm;
        BlockPos cell = Districts.cell(realm);
        BlockPos to = cell != null ? cell : guard.spot != null ? guard.spot : guard.blockPosition();
        // as long as the way takes on foot, with a prisoner behind
        long until = level.getGameTime() + Math.clamp((long) (500 + 14 * Math.sqrt(to.distSqr(thief.blockPosition()))), 1100, 3000);
        // may have been called from the other end of the place a moment ago
        guard.routine.near = Routine.near(level, guard);
        thief.routine.near = Routine.near(level, thief);
        guard.routine.leads(to, thief);
        thief.routine.follow(guard, until);
        thief.taken = until;
        // from this moment on, whatever happens on the way: nobody has to look for the walk to end
        locked(level, thief);
        thief.town.tell(Tidings.tell(level, realm, Tidings.Sort.ARREST, thief.soul(), "", thief.getDisplayName(), null), thief.position());
    }

    /** Behind bars, once the walk is over. */
    static void jail(ServerLevel level, Citizen thief) {
        thief.discard();
    }

    private static void locked(ServerLevel level, Citizen thief) {
        Rogue r = rogue(level, thief.soul());
        r.away = Minds.day(level) + JAIL;
        r.honest = r.away + 10;
        r.loot.clear();
        r.deals.clear();
        of(level).setDirty();
    }

    /** What has just been taken goes back to where it came from. */
    static void giveBack(ServerLevel level, Citizen thief, ItemStack loot, ServerPlayer mark) {
        Rogue r = rogue(level, thief.soul());
        for (int i = r.loot.size() - 1; i >= 0; i--) if (ItemStack.matches(r.loot.get(i), loot)) {
            r.loot.remove(i);
            break;
        }
        ItemStack last = loot.copy();
        Wares.give(mark, loot.copy());
        mark.sendOverlayMessage(text("back", last.getCount(), last.getHoverName()).withColor(0xA8E8A0));
        Chimes.tell(mark, Chimes.COINS);
    }

    // ---- keeping quiet has a price

    private static Identifier id(String path) {
        return DragonRealms.id("hush/" + path);
    }

    /** What is asked for, and how hard it is on them. */
    private interface Terms {
        Answer done();
    }

    static void register() {
        Talk.options(Topic.MORE, 20, (player, who) -> evidence(player, who) <= 0 || !is(who) || demands(player, who).isEmpty() ? List.of() : List.of(Talk.door(who, MENU, text("menu")).unkind()));
        Talk.home(MENU, Topic.MORE);
        Talk.options(MENU, 0, Thieves::demands);
        // to a guard one can always say who it was
        Talk.options(Topic.HELP, 54, (player, who) -> {
            List<Choice> all = new ArrayList<>();
            if (!who.job().fights || who.town == null) return all;
            for (Citizen c : who.town.people()) if (evidence(player, c) >= 2 && is(c) && all.size() < 3) all.add(new Choice(id("tell/" + c.getId()), text("tell", c.getDisplayName()), null, true, () -> tell(player, who, c)).now(58));
            return all;
        });
        // caught with the hand in the bag: they speak first
        Talk.opener(0, (player, who) -> {
            if (who.heist == null || who.act() != Act.HANDS_UP) return null;
            who.parley.turn(MENU);
            return Answer.say(any(who, "caught"));
        });
        Talk.opener(5, (player, who) -> {
            Deal deal = deal(player, who);
            if (deal == null || deal.owed <= 0 || !is(who)) return null;
            return pays(player, who, deal);
        });
    }

    private static List<Choice> demands(ServerPlayer player, Citizen who) {
        List<Choice> all = new ArrayList<>();
        Deal deal = deal(player, who);
        if (deal == null || deal.evidence == 0 || !is(who)) return all;
        Rogue r = rogue(player.level(), who.soul());
        Realm realm = who.town.realm;
        if (deal.evidence == 1) {
            // only hearsay: first of all one has to be sure
            all.add(new Choice(id("bluff"), text("bluff"), Wit.odds(Wit.scare(player, who)), true, () -> bluff(player, who, deal)));
            return all;
        }
        int purse = purse(who);
        all.add(new Choice(id("money"), text("money"), emeralds(purse), true, () -> press(player, who, deal, 2, () -> {
            Wares.give(player, new ItemStack(Items.EMERALD, purse));
            empty(who);
            Chimes.tell(player, Chimes.COINS);
            return Answer.say(any(who, "money.yes"));
        }, () -> {
            int half = Math.max(1, purse / 2);
            Wares.give(player, new ItemStack(Items.EMERALD, half));
            empty(who);
            Chimes.tell(player, Chimes.COINS);
            return Answer.say(any(who, "money.yes"));
        }, text("money.half", Math.max(1, purse / 2)))));
        if (!r.loot.isEmpty()) all.add(new Choice(id("loot"), text("loot"), r.loot.getLast().getHoverName(), true, () -> press(player, who, deal, 1, () -> {
            for (ItemStack s : r.loot) if (!s.isEmpty()) Wares.give(player, s.copy());
            r.loot.clear();
            return Answer.say(any(who, "loot.yes"));
        }, null, null)));
        all.add(new Choice(id("thing"), text("thing"), null, true, () -> choose(player, who, deal)));
        if (deal.share == 0) {
            int share = 3 + purse / 3;
            all.add(new Choice(id("share"), text("share"), text("share.hint", share, EVERY), true, () -> press(player, who, deal, 3, () -> share(player, who, deal, share), () -> share(player, who, deal, Math.max(2, share / 2)), text("share.half", Math.max(2, share / 2)))));
        }
        all.add(new Choice(id("info"), text("info"), null, true, () -> press(player, who, deal, 1, () -> inform(player, who), null, null)));
        if (deal.service.isEmpty()) all.add(new Choice(id("service"), text("service"), null, true, () -> serve(player, who, deal)));
        all.add(new Choice(id("leave"), text("leave"), null, true, () -> press(player, who, deal, 4, () -> {
            deal.plot = Plot.FLEE;
            deal.when = Minds.day(player.level());
            Law.regard(player, realm, 3, 60);
            return Answer.bye(any(who, "leave.yes"));
        }, null, null)));
        if (service != null) all.add(new Choice(id("join"), text("join"), text("join.hint"), true, () -> press(player, who, deal, 4, () -> {
            if (!service.serve(player, who, 3)) return Answer.say(any(who, "join.full"));
            return Answer.bye(any(who, "join.yes"));
        }, null, null)));
        all.add(new Choice(id("quiet"), text("quiet"), null, true, () -> {
            r.deals.remove(player.getUUID());
            r.honest = Minds.day(player.level()) + 6;
            Minds.remember(player, who, Deed.KEPT_SECRET);
            who.heist = null;
            return Answer.bye(any(who, "quiet.said"));
        }));
        all.add(new Choice(id("guard"), text("guard"), null, true, () -> guard(player, who)));
        return all;
    }

    private static Component emeralds(int n) {
        return Component.translatable("talk." + DragonRealms.ID + ".emeralds", n);
    }

    /** What they have at hand, and a bit from under the mattress. */
    private static int purse(Citizen who) {
        int have = 0;
        for (ItemStack s : who.pockets()) if (s.is(Items.EMERALD)) have += s.getCount();
        for (ItemStack s : loot(who)) if (s.is(Items.EMERALD)) have += s.getCount();
        return Math.min(24, have + 4 + who.guise().dice(72) % 6);
    }

    private static void empty(Citizen who) {
        for (ItemStack s : who.pockets()) if (s.is(Items.EMERALD)) s.setCount(0);
        rogue((ServerLevel) who.level(), who.soul()).loot.removeIf(s -> s.is(Items.EMERALD));
    }

    /** Without having seen anything one may still act as if one had. */
    private static Answer bluff(ServerPlayer player, Citizen who, Deal deal) {
        if (Wit.roll(who, Wit.scare(player, who))) {
            deal.evidence = 2;
            return Answer.say(any(who, "bluff.yes"));
        }
        deal.evidence = 0;
        Minds.remember(player, who, Deed.INSULT);
        return Answer.bye(any(who, "bluff.no"));
    }

    /**
     * The tug of war: what is known, how frightening one looks and what kind of person it is, against how much is asked and has been asked already.
     *
     * @param heavy from 1, a trifle, to 4, their whole life
     * @param half  what they offer instead, or null if there is nothing in between
     */
    private static Answer press(ServerPlayer player, Citizen who, Deal deal, int heavy, Terms full, @Nullable Terms half, @Nullable Component offer) {
        float will = 0.2F * deal.evidence + Wit.scare(player, who) * 0.9F - heavy * 0.13F - deal.burden * 0.06F + (who.getRandom().nextFloat() - 0.5F) * 0.3F;
        Skill.teach(player, "talk", 3);
        if (will > 0.42F) {
            sealed(player, who, deal, heavy);
            // the ones who are cornered too often begin to think
            if (deal.burden >= 7) plot(player, who, deal);
            return full.done();
        }
        if (will > 0.2F && half != null) return Answer.ask(any(who, "haggle", offer), List.of(new Choice(id("take"), text("take"), null, true, () -> {
            sealed(player, who, deal, heavy - 1);
            return half.done();
        }), new Choice(id("insist"), text("insist"), Wit.odds(Wit.scare(player, who)), true, () -> {
            if (Wit.roll(who, Wit.scare(player, who))) {
                sealed(player, who, deal, heavy + 1);
                return full.done();
            }
            return refuses(player, who, deal);
        })));
        // says yes, and thinks something else
        if (will > -0.02F) {
            sealed(player, who, deal, heavy);
            plot(player, who, deal);
            return Answer.bye(any(who, "sure"));
        }
        return refuses(player, who, deal);
    }

    private static void sealed(ServerPlayer player, Citizen who, Deal deal, int heavy) {
        deal.burden += Math.max(1, heavy);
        Minds.remember(player, who, Deed.BLACKMAIL);
        who.heist = null;
        of(player.level()).setDirty();
    }

    /** What they do behind one's back, each in their own way. */
    private static void plot(ServerPlayer player, Citizen who, Deal deal) {
        deal.plot = who.mind.is(Trait.BRAVE) || who.mind.is(Trait.GRUMPY) ? Plot.TRAP : who.mind.is(Trait.SHY) ? Plot.FLEE : who.mind.is(Trait.SUSPICIOUS) ? Plot.DENOUNCE : Plot.values()[1 + who.getRandom().nextInt(4)];
        deal.when = Minds.day(player.level());
    }

    private static Answer refuses(ServerPlayer player, Citizen who, Deal deal) {
        who.heist = null;
        Minds.remember(player, who, Deed.THREAT);
        if (deal.evidence < 3 && who.getRandom().nextInt(2) == 0) {
            deal.plot = Plot.DENOUNCE;
            deal.when = Minds.day(player.level());
        }
        return Answer.bye(any(who, "no"));
    }

    // ---- what one can ask for

    private static Answer choose(ServerPlayer player, Citizen who, Deal deal) {
        List<ItemStack> things = new ArrayList<>();
        for (ItemStack s : who.pockets()) if (!s.isEmpty() && !s.is(Items.EMERALD)) things.add(s);
        // something of what they sell, from the back of the shop
        for (ItemStack s : Wares.shelf(who, 3)) things.add(s);
        if (things.isEmpty()) return Answer.say(any(who, "thing.none"));
        List<Choice> all = new ArrayList<>();
        for (int i = 0; i < Math.min(5, things.size()); i++) {
            ItemStack s = things.get(i);
            Component name = Component.literal(s.getCount() + " × ").append(s.getHoverName());
            int heavy = Worth.of(s) > 12 ? 3 : Worth.of(s) > 4 ? 2 : 1;
            all.add(new Choice(id("thing/" + i), name, null, true, () -> press(player, who, deal, heavy, () -> {
                Wares.give(player, s.copy());
                s.setCount(0);
                return Answer.say(any(who, "thing.yes"));
            }, null, null)));
        }
        return Answer.ask(any(who, "thing.which"), all);
    }

    private static Answer share(ServerPlayer player, Citizen who, Deal deal, int share) {
        deal.share = share;
        deal.due = Minds.day(player.level()) + EVERY;
        return Answer.say(any(who, "share.yes", share));
    }

    /** What thieves know: every bit of it can be used. */
    private static Answer inform(ServerPlayer player, Citizen who) {
        Realm realm = who.town.realm;
        List<Choice> all = new ArrayList<>();
        MutableComponent ways = Component.empty();
        for (String way : new String[]{"ivy", "sewer", "tunnel"}) {
            BlockPos at = way.equals("ivy") ? Districts.ivy(realm) : way.equals("sewer") ? Districts.sewer(realm) : Districts.tunnel(realm);
            if (at != null) ways.append(ways.getSiblings().isEmpty() ? "" : " ").append(text("info.ways." + way, Hints.steps(who.position(), at)));
        }
        if (!ways.getSiblings().isEmpty()) all.add(new Choice(id("info/ways"), text("info.ways"), null, true, () -> Answer.say(ways)));
        all.add(new Choice(id("info/hours"), text("info.hours"), null, true, () -> {
            long day = who.town.guards().stream().filter(c -> c.guise().dice(12) % 2 != 0).count(), night = who.town.guards().size() - day;
            return Answer.say(text("info.hours.said", day, night));
        }));
        if (Districts.vault(realm) != null) all.add(new Choice(id("info/vault"), text("info.vault"), null, true, () -> Answer.say(text("info.vault.said", Hints.steps(who.position(), Districts.vault(realm))))));
        all.add(new Choice(id("info/rich"), text("info.rich"), null, true, () -> {
            Citizen rich = who.town.people().stream().filter(c -> c != who && c.fair() && c.spot != null).max(java.util.Comparator.comparingDouble(c -> c.pockets().stream().mapToDouble(Worth::of).sum())).orElse(null);
            if (rich == null) return Answer.say(any(who, "thing.none"));
            ItemStack best = rich.pockets().stream().max(java.util.Comparator.comparingDouble(Worth::of)).orElse(ItemStack.EMPTY);
            return Answer.say(text("info.rich.said", rich.getDisplayName(), rich.guise().title(), best.getHoverName(), Hints.steps(who.position(), rich.blockPosition())));
        }));
        return Answer.ask(any(who, "info.what"), all);
    }

    private static Answer serve(ServerPlayer player, Citizen who, Deal deal) {
        Realm realm = who.town.realm;
        int today = Minds.day(player.level());
        List<Choice> all = new ArrayList<>();
        for (Job job : new Job[]{Job.SMITH, Job.MAGE, Job.LORD}) all.add(new Choice(id("steal/" + job.id()), text("service.steal." + job.id()), text("service.tomorrow"), true, () -> press(player, who, deal, 3, () -> {
            deal.service = "steal_" + job.id() + ":" + (today + 1);
            return Answer.bye(any(who, "service.steal.yes"));
        }, null, null)));
        if (realm.kind().walled()) all.add(new Choice(id("door"), text("service.door"), text("service.tonight"), true, () -> press(player, who, deal, 2, () -> {
            DOORS.put(realm.centre(), player.getUUID());
            return Answer.bye(any(who, "service.door.yes"));
        }, null, null)));
        all.add(new Choice(id("noise"), text("service.noise"), text("service.now"), true, () -> press(player, who, deal, 2, () -> {
            distract(player, who);
            return Answer.bye(any(who, "service.noise.yes"));
        }, null, null)));
        return Answer.ask(any(who, "service.which"), all);
    }

    /** All the guards nearby run to the other end of the place. */
    private static void distract(ServerPlayer player, Citizen who) {
        Vec3 centre = Vec3.atCenterOf(who.town.realm.centre()), way = centre.subtract(player.position()).multiply(1, 0, 1);
        Vec3 far = player.position().add(way.lengthSqr() < 9 ? new Vec3(45, 0, 0) : way.normalize().scale(55));
        BlockPos at = Room.start(player.level(), BlockPos.containing(far.x, centre.y, far.z));
        Vec3 to = at == null ? centre : Vec3.atBottomCenterOf(at);
        player.level().playSound(null, to.x, to.y, to.z, net.minecraft.sounds.SoundEvents.DECORATED_POT_SHATTER, SoundSource.NEUTRAL, 3, 0.8F);
        for (Citizen g : who.town.guards()) if (g.awake() && !g.fight.on() && g.distanceToSqr(player) < 60 * 60) g.fight.search(to, 1200);
    }

    // ---- the other way

    private static Answer guard(ServerPlayer player, Citizen who) {
        Citizen guard = who.town.nearest(who, 160, c -> c.job().fights && c.awake());
        if (guard == null) {
            // nobody to call: at least everybody knows
            expose(player, who);
            jail(player.level(), who);
            return Answer.bye(any(who, "guard.said"));
        }
        guard.routine.leave();
        if (guard.distanceToSqr(who) > 26 * 26) {
            BlockPos at = Room.start(player.level(), who.blockPosition().relative(who.getDirection(), 6));
            if (at != null && Routine.unseen(player.level(), guard.position())) guard.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        }
        expose(player, who);
        arrest(player.level(), who, guard);
        return Answer.bye(any(who, "guard.said"));
    }

    private static Answer tell(ServerPlayer player, Citizen guard, Citizen thief) {
        expose(player, thief);
        arrest(player.level(), thief, guard);
        return Answer.bye(any(guard, "tell.said", thief.getDisplayName()));
    }

    /** The reward of who tells the truth. */
    private static void expose(ServerPlayer player, Citizen who) {
        if (who.heist != null && who.heist.mark() != null) who.heist.restore(who.heist.mark());
        who.heist = null;
        int reward = 5 + who.guise().dice(73) % 6;
        Wares.give(player, new ItemStack(Items.EMERALD, reward));
        Law.regard(player, who.town.realm, 12, 80);
        Minds.remember(player, who, Deed.DENOUNCED);
        player.sendSystemMessage(text("reward", reward, who.getDisplayName(), who.town.realm.name()).withColor(0xA8E8A0));
        Chimes.tell(player, Chimes.TRUST_UP);
        Skill.teach(player, "justice", 25);
    }

    // ---- what comes of it

    private static Answer pays(ServerPlayer player, Citizen who, Deal deal) {
        int sum = deal.owed;
        deal.owed = 0;
        Wares.give(player, new ItemStack(Items.EMERALD, sum));
        Chimes.tell(player, Chimes.COINS);
        of(player.level()).setDirty();
        return Answer.say(any(who, "pays", sum));
    }

    /** Every few seconds, for the thieves of a place who are here. */
    static void tick(ServerLevel level, Town town) {
        int today = Minds.day(level), hour = Routine.hour(level);
        door(level, town);
        Guild.tick(level, town);
        for (Citizen who : List.copyOf(town.people())) {
            if (!who.isAlive() || !is(who)) continue;
            if (who.heist == null && PeopleConfig.THIEVES.get() && who.visitor == null && who.awake() && !who.fear.on() && !who.routine.follows() && who.routine.near < 70 && who.tickCount > who.nextTheft) {
                boolean first = who.nextTheft == 0;
                who.nextTheft = who.tickCount + (hour > 12500 && hour < 23000 ? 3500 : 7000) + who.getRandom().nextInt(9000);
                if (!first) {
                    who.heist = Heist.plan(level, who);
                    if (who.heist != null) who.routine.leave();
                }
            }
            Rogue r = of(level).all.get(who.soul());
            if (r == null) continue;
            for (ServerPlayer player : level.players()) {
                Deal deal = r.deals.get(player.getUUID());
                if (deal == null || !town.realm.contains(player.position())) continue;
                if (deal.share > 0 && today >= deal.due) {
                    deal.due = today + EVERY;
                    if (deal.plot != Plot.CHEAT) deal.owed = Math.min(deal.share * 3, deal.owed + deal.share);
                    else if (who.getRandom().nextInt(2) == 0) deal.plot = Plot.NONE;       // late, but it comes
                    of(level).setDirty();
                }
                boolean close = who.distanceToSqr(player) < 40 * 40 && who.awake() && who.heist == null && who.visitor == null;
                if (deal.owed > 0 && close) comes(level, who, player, () -> pays(player, who, deal));
                else if (due(deal, today) && close) brings(level, who, player, deal);
                else if (deal.plot != Plot.NONE && deal.plot != Plot.CHEAT) act(level, town, who, player, deal, today, hour);
            }
        }
    }

    /** Walks up to a player and says what there is to say. */
    private static void comes(ServerLevel level, Citizen who, ServerPlayer player, java.util.function.Supplier<Answer> words) {
        if (who.distanceToSqr(player) < 20 && who.hasLineOfSight(player)) {
            if (player.containerMenu == player.inventoryMenu) Talk.address(player, who, words.get());
        } else who.routine.visit(player);
    }

    private static boolean due(Deal deal, int today) {
        return !deal.service.isEmpty() && Integer.parseInt(deal.service.substring(deal.service.indexOf(':') + 1)) <= today;
    }

    private static void brings(ServerLevel level, Citizen who, ServerPlayer player, Deal deal) {
        String what = deal.service.substring(0, deal.service.indexOf(':'));
        comes(level, who, player, () -> {
            deal.service = "";
            of(level).setDirty();
            Job job = Job.byId(what.substring(what.indexOf('_') + 1));
            if (who.getRandom().nextInt(6) == 0) return Answer.say(any(who, "service.steal.failed"));
            ItemStack got = job == Job.LORD ? dragonheroes.Growth.thing(who.getRandom().nextBoolean() ? "dragon_heroes:golden_rune_2|diamond*3" : "diamond*3") : Wares.good(job, who.getRandom());
            if (got.isEmpty()) return Answer.say(any(who, "service.steal.failed"));
            // the name first: what has been given is an empty stack
            Component name = got.getHoverName();
            Wares.give(player, got);
            Tidings.tell(level, who.town.realm, Tidings.Sort.THEFT, 0, "", name, null);
            return Answer.say(any(who, "service.steal.done", name));
        });
    }

    /** The night brings out what each of them had in mind. */
    private static void act(ServerLevel level, Town town, Citizen who, ServerPlayer player, Deal deal, int today, int hour) {
        switch (deal.plot) {
            case FLEE -> {
                if (hour < 13500 || hour > 22500 || !Routine.unseen(level, who.position())) return;
                deal.plot = Plot.NONE;
                rogue(level, who.soul()).away = FOREVER;
                Settling.died(level, who);
                who.discard();
                player.sendSystemMessage(text("left", who.getDisplayName(), town.realm.name()).withColor(0xC8D8E8));
            }
            case DENOUNCE -> {
                if (today <= deal.when && hour < 11000) return;
                deal.plot = Plot.NONE;
                Law.accused(player, town.realm, who.getDisplayName());
            }
            case TRAP -> {
                if (deal.when >= 0) {
                    if (who.distanceToSqr(player) > 40 * 40) return;
                    // an appointment
                    comes(level, who, player, () -> {
                        deal.when = -1;
                        of(level).setDirty();
                        return Answer.say(any(who, "trap"));
                    });
                    if (today <= deal.when + 1) return;     // did not find a moment: they come without a word
                }
                if (hour < 13200 || hour > 22800) return;
                deal.plot = Plot.NONE;
                ambush(level, town, who, player);
            }
            default -> {
            }
        }
        of(level).setDirty();
    }

    /** Two friends of theirs with knives, where the light does not reach. */
    private static void ambush(ServerLevel level, Town town, Citizen who, ServerPlayer player) {
        int n = 0;
        for (int i = 0; i < 2 + (dragonheroes.Stat.level(dragonheroes.Hero.of(player)) > 25 ? 1 : 0); i++) {
            Citizen bandit = Bandit.come(level, town, player.position(), 9, 16);
            if (bandit == null) continue;
            bandit.fight.chase(player);
            n++;
        }
        if (n == 0) return;
        player.sendOverlayMessage(text("ambush", who.getDisplayName()).withColor(0xFF6048));
        Chimes.tell(player, Chimes.WHISTLE);
    }

    // ---- trials

    /** Asks for one thing as if it had been chosen in the window, and tells how it went; only for /reino mind hush. */
    static String trial(ServerPlayer player, Citizen who, String what) {
        Rogue r = rogue(player.level(), who.soul());
        Deal deal = r.deals.computeIfAbsent(player.getUUID(), _ -> new Deal());
        r.honest = 0;
        for (Plot plot : Plot.values()) if (plot.name().equalsIgnoreCase(what)) {
            deal.evidence = 3;
            deal.plot = plot;
            deal.when = Minds.day(player.level()) - 1;
            return who.guise().name() + " thinks of " + plot;
        }
        if (what.equals("due")) {
            deal.due = Minds.day(player.level());
            if (!deal.service.isEmpty()) deal.service = deal.service.substring(0, deal.service.indexOf(':') + 1) + deal.due;
            return "today is the day: " + deal.share + " " + deal.service;
        }
        deal.evidence = what.equals("bluff") ? 1 : 3;
        deal.burden = 0;
        if (r.loot.isEmpty()) r.loot.add(new ItemStack(Items.CLOCK));
        StringBuilder s = new StringBuilder(who.guise().name() + " " + who.mind.traits() + ":");
        List<Choice> now = demands(player, who);
        String next = what;
        for (int i = 0; i < 4 && !now.isEmpty(); i++) {
            String key = next;
            Choice c = now.stream().filter(x -> x.id().getPath().endsWith(key)).findFirst().orElse(i == 0 ? null : now.getFirst());
            if (c == null) return s + " no such thing among " + now.stream().map(x -> x.id().getPath()).toList();
            Answer a = c.action().get();
            s.append(" [").append(c.label().getString()).append("] ").append(a.line() == null ? "-" : a.line().getString());
            now = a.ask() == null ? List.of() : a.ask();
            next = "take";
        }
        return s + " | burden " + deal.burden + " share " + deal.share + " plot " + deal.plot + " service " + deal.service;
    }

    // ---- the gate by night

    private static void door(ServerLevel level, Town town) {
        BlockPos centre = town.realm.centre();
        UUID who = DOORS.get(centre);
        if (who == null || !level.isDarkOutside()) return;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(who);
        if (player == null || player.level() != level || player.distanceToSqr(Vec3.atCenterOf(Gates.pos(town.realm))) > 26 * 26) return;
        DOORS.remove(centre);
        OPEN.put(centre, level.getGameTime() + 900);
        Gates.set(level, town.realm, true);
        player.sendOverlayMessage(text("door").withColor(0xA8E8C8));
        Chimes.tell(player, Chimes.WHISTLE, 0.6F, 1.2F);
    }

    /** Whether somebody holds the gate of this place open now, although it is night. */
    public static boolean opens(ServerLevel level, Realm realm) {
        Long until = OPEN.get(realm.centre());
        return until != null && until > level.getGameTime();
    }
}
