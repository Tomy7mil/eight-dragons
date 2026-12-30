package dragonrealms.date;

import dragonrealms.DragonRealms;
import dragonrealms.bond.Bonds;
import dragonrealms.bond.Companion;
import dragonrealms.bond.Dear;
import dragonrealms.bond.Soul;
import dragonrealms.bond.Tie;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Minds;
import dragonrealms.people.Said;
import dragonrealms.people.Talk;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.people.Trait;
import dragonrealms.people.Wares;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Asking somebody out and being asked: to a table, to the fields, to look at the sky, or to dance. */
public final class Invites {
    private static final String LOVE = "date_love", FRIENDS = "date_friends";
    /** when people have supper: the hour of the clock at which one meets; from and until when one can sit down at once */
    static final int HOUR = 12300, FROM = 10800, UNTIL = 20500;
    private static final int COST = 4;

    private Invites() {
    }

    public static void register() {
        Talk.options(LOVE, 10, (player, who) -> options(player, who, true));
        Talk.options(FRIENDS, 10, (player, who) -> options(player, who, false));
        Talk.home(LOVE, dragonrealms.people.Topic.US);
        Talk.home(FRIENDS, dragonrealms.people.Topic.US);
        Talk.opener(-2, Invites::opens);
    }

    private static Choice choice(String id, Component label, @Nullable Component hint, boolean open, Supplier<Answer> action) {
        return new Choice(DragonRealms.id("date/" + id), label, hint, open, action);
    }

    private static Component any(Citizen who, String key, Object... with) {
        int n = Said.count("date.dragon_realms." + key);
        return Component.translatable("date.dragon_realms." + key + "." + who.getRandom().nextInt(Math.max(1, n)), with);
    }

    /** One line that opens a page of its own. */
    public static Choice door(ServerPlayer player, Citizen who, boolean love) {
        Plan plan = Dates.of(player.level()).plan(player);
        boolean this_ = plan != null && plan.soul == who.soul();
        return choice(love ? "go" : "go_friend", Story.text(love ? "go" : "go.friend"), this_ ? Story.text("go.set") : love ? Story.text("go.hint") : Story.text("go.friend.hint"), true, () -> {
            Folks.turn(who, love ? LOVE : FRIENDS);
            return Answer.nothing();
        }).door().now(this_ ? 70 : love ? 46 : 26);
    }

    // ---- places

    @Nullable
    private static BlockPos tavern(ServerPlayer player, Citizen who) {
        Realm realm = realm(player, who);
        if (realm == null) return null;
        List<BlockPos> all = Folks.taverns(player.level(), realm, player.position());
        return all.isEmpty() || !all.getFirst().closerToCenterThan(player.position(), 220) ? null : Venue.tavern(player.level(), all, 90);
    }

    @Nullable
    private static Realm realm(ServerPlayer player, Citizen who) {
        Realm here = Realms.of(player.level()).at(player.position());
        return here != null ? here : who.realm();
    }

    private static boolean fed(ServerPlayer player) {
        int food = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.has(DataComponents.FOOD)) food += s.getCount();
        }
        return food >= 2 || player.isCreative();
    }

    private static void eaten(ServerPlayer player) {
        if (player.isCreative()) return;
        int left = 2;
        for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (!s.has(DataComponents.FOOD) || s.is(net.minecraft.world.item.Items.GOLDEN_APPLE) || s.is(net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE)) continue;
            int take = Math.min(left, s.getCount());
            s.shrink(take);
            left -= take;
        }
    }

    /** They would come: not somebody who can hardly stand the player, nor twice in a row. */
    @Nullable
    private static String lacks(ServerPlayer player, Citizen who, boolean love) {
        Tie tie = Dear.tie(player, who.soul());
        int day = Dear.day(player), like = Minds.own(player, who.soul());
        if (tie.quarrel > day) return "angry";
        if (like < (love ? 18 : 14)) return "stranger";
        if (Dear.lately(tie, "supper", day, 1) || Dear.lately(tie, "sky", day, 1)) return "again";
        return Dates.of(player.level()).busy(who.soul()) ? "busy" : null;
    }

    private static List<Choice> options(ServerPlayer player, Citizen who, boolean love) {
        List<Choice> all = new ArrayList<>();
        ServerLevel level = player.level();
        Dates dates = Dates.of(level);
        Plan plan = dates.plan(player);
        if (plan != null && plan.soul == who.soul()) {
            all.add(choice("later", Story.text("later"), Story.text("later.hint"), true, () -> {
                plan.day = Math.max(plan.day, Plan.today(level)) + 1;
                dates.setDirty();
                return Answer.bye(any(who, "later.said"));
            }));
            all.add(choice("off", Story.text("cancel"), null, true, () -> {
                dates.drop(plan);
                if (Plan.today(level) == plan.day) Minds.like(player, who, -1, "cancelled");
                return Answer.bye(any(who, "cancel.said"));
            }));
            return all;
        }
        String lacks = lacks(player, who, love);
        int hour = Folks.hour(level);
        boolean free = plan == null && lacks == null && Dates.in(player) == null, now = hour >= FROM && hour < UNTIL, dry = !level.isRaining();
        Component why = plan != null ? Story.text("lacks.plan") : lacks != null ? Story.text("lacks." + lacks) : null;
        BlockPos tavern = tavern(player, who);
        Component when = now ? Story.text("when.now") : Story.text(hour >= UNTIL ? "when.tomorrow" : "when.tonight");
        all.add(choice("tavern", Story.text("do.tavern"), why != null ? why : tavern == null ? Story.text("lacks.tavern") : Story.text("cost", when, COST), free && tavern != null, () -> {
            if (!Wares.pay(player, COST)) return Answer.say(Component.translatable("bond.dragon_realms.love.dinner.poor"));
            return agree(player, who, "tavern", GlobalPos.of(level.dimension(), tavern), love, false, false);
        }));
        GlobalPos home = Dear.hearth(player);
        boolean mine = home != null && home.dimension().equals(level.dimension());
        all.add(choice("home", Story.text("do.home"), why != null ? why : !mine ? Story.text("lacks.home") : when, free && mine, () -> agree(player, who, "home", home, love, false, false)));
        boolean day = hour > 1500 && hour < 12600;
        all.add(choice("wild", Story.text("do.wild"), why != null ? why : !day || !dry ? Story.text("lacks.day") : !fed(player) ? Story.text("lacks.food") : Story.text("when.go"), free && day && dry && fed(player), () -> {
            Answer a = out(player, who, "wild", love, false);
            if (a.line() == null || !a.stays()) eaten(player);
            return a;
        }));
        boolean sky = hour > 10800 && hour < 21500;
        all.add(choice("sky", Story.text(hour < 13400 ? "do.sunset" : "do.stars"), why != null ? why : !sky || !dry ? Story.text("lacks.sky") : Story.text("when.go"), free && sky && dry && level.dimension() == net.minecraft.world.level.Level.OVERWORLD, () -> out(player, who, "sky", love, false)));
        boolean danced = Dear.lately(Dear.tie(player, who.soul()), "dance", Dear.day(player), 1), music = Dear.music(player) || Dear.tie(player, who.soul()).couple();
        all.add(choice("dance", Story.text("do.dance"), lacks != null && !lacks.equals("again") ? Story.text("lacks." + lacks) : danced ? Story.text("lacks.danced") : !music ? Story.text("lacks.music") : Story.text("when.steps"), (lacks == null || lacks.equals("again")) && !danced && music && Dates.in(player) == null, () -> Dance.ask(player, who)));
        if (!(who instanceof Companion)) all.add(choice("walk", Component.translatable("bond.dragon_realms.love.walk"), lacks != null && !lacks.equals("again") ? Story.text("lacks." + lacks) : Component.translatable("bond.dragon_realms.love.walk.hint"), (lacks == null || lacks.equals("again")) && !Dear.lately(Dear.tie(player, who.soul()), "walk", Dear.day(player), 1), () -> Dear.walk(player, who) ? new Answer(null, false) : Answer.say(Component.translatable("bond.dragon_realms.love.walk.no.0"))));
        return all;
    }

    // ---- yes

    private static Plan plan(ServerPlayer player, Soul soul, String place, GlobalPos at, boolean love, boolean family, boolean asked, int day, int hour) {
        Realm realm = Realms.of(player.level()).at(Vec3.atCenterOf(at.pos()));
        return new Plan(player.getUUID(), soul.id, place, realm == null ? "" : realm.name(), at, day, hour, love, family, asked, "set");
    }

    /** For this evening, at once if it is time, or for tomorrow if it is too late. */
    static Answer agree(ServerPlayer player, Citizen who, String place, GlobalPos at, boolean love, boolean family, boolean asked) {
        ServerLevel level = player.level();
        Soul soul = Bonds.of(player).meet(who);
        int hour = Folks.hour(level), day = Plan.today(level);
        boolean now = hour >= FROM && hour < UNTIL;
        Plan plan = plan(player, soul, place, at, love, family, asked, hour >= UNTIL ? day + 1 : day, now ? hour : HOUR);
        Dates.of(level).add(plan);
        if (now && at.pos().closerToCenterThan(player.position(), 90)) {
            Folks.shut(who);
            if (Dates.start(player, plan, soul)) return Answer.bye(any(who, "yes.now." + Story.mood(soul), Story.text("in." + place, soul.title(), plan.town)));
            if (Dates.of(level).plan(player) == null) return new Answer(null, false);
        }
        return Answer.bye(any(who, (hour >= UNTIL ? "yes.tomorrow" : now ? "yes.now." + Story.mood(soul) : "yes.tonight"), Story.text("in." + place, soul.title(), plan.town)));
    }

    /** Out into the open, at once. */
    private static Answer out(ServerPlayer player, Citizen who, String place, boolean love, boolean asked) {
        ServerLevel level = player.level();
        int hour = Folks.hour(level);
        Venue view = Venue.view(level, player.blockPosition(), place.equals("sky"), hour);
        if (view == null) return Answer.say(Story.text("noview"));
        Soul soul = Bonds.of(player).meet(who);
        Plan plan = plan(player, soul, place, GlobalPos.of(level.dimension(), view.pos()), love, false, asked, Plan.today(level), hour);
        Dates.of(level).add(plan);
        Folks.shut(who);
        if (!Dates.start(player, plan, soul)) {
            Dates.of(level).drop(plan);
            return new Answer(null, false);
        }
        Citizen now = soul.body instanceof Citizen c && !c.isRemoved() ? c : who;
        Said.tell(now, any(who, "yes.go", Folks.steps(player.position(), view.pos())));
        return new Answer(null, false);
    }

    // ---- when they ask

    /** What somebody who comes up to a player to ask them out has in mind, or null. Friends too, those with a house and somebody in it to their own table. */
    @Nullable
    public static String wishes(ServerPlayer player, Citizen who) {
        ServerLevel level = player.level();
        if (Dates.of(level).plan(player) != null || Dates.in(player) != null || lacks(player, who, false) != null) return null;
        boolean love = loves(player, who);
        int hour = Folks.hour(level);
        if (love && !level.isRaining() && hour > 10800 && hour < 12800 && who.getRandom().nextInt(3) == 0) return "sky";
        if (!love && Minds.own(player, who.soul()) >= 24 && Folks.mate(level, who) != null && who.getRandom().nextInt(3) > 0) return "theirs";
        return tavern(player, who) == null ? null : "tavern";
    }

    /** Whether they ask as somebody who feels more than friendship. */
    public static boolean loves(ServerPlayer player, Citizen who) {
        return Dear.tie(player, who.soul()).couple() || Dear.free(player, who) && Dear.heart(player, who.soul()) >= 14;
    }

    /** "Would you like to...?" */
    public static Answer asks(ServerPlayer player, Citizen who, String place) {
        boolean love = loves(player, who);
        Soul soul = Bonds.of(player).meet(who);
        ServerLevel level = player.level();
        int hour = Folks.hour(level);
        String when = place.equals("sky") || hour >= FROM ? "now" : "tonight";
        Component line = Component.empty().append(Component.translatable("date.dragon_realms.asks." + (love ? Story.mood(soul) : "friend") + "." + who.getRandom().nextInt(2), Story.call(player, soul))).append(" ").append(Story.text("asks." + place + "." + when));
        return Answer.ask(line, List.of(choice("asked/yes", Story.text(when.equals("now") ? "asked.go" : "asked.yes"), null, true, () -> {
            if (place.equals("sky")) return out(player, who, "sky", love, true);
            BlockPos at = place.equals("theirs") ? Folks.bed(who) : tavern(player, who);
            return at == null ? Answer.bye(Story.text("noview")) : agree(player, who, place, GlobalPos.of(level.dimension(), at), love, place.equals("theirs"), true);
        }), choice("asked/later", Story.text("asked.later"), null, !place.equals("sky"), () -> {
            BlockPos at = place.equals("theirs") ? Folks.bed(who) : tavern(player, who);
            if (at == null) return Answer.bye(any(who, "asked.no.said"));
            Dates.of(level).add(plan(player, soul, place, GlobalPos.of(level.dimension(), at), love, place.equals("theirs"), true, Plan.today(level) + 1, HOUR));
            return Answer.bye(any(who, "later.said"));
        }), choice("asked/no", Story.text("asked.no"), null, true, () -> Answer.bye(any(who, "asked.no.said")))));
    }

    // ---- what has to be said first

    /** They have waited for nothing, they have heard something, or it is their day. */
    @Nullable
    private static Answer opens(ServerPlayer player, Citizen who) {
        if (who.guise().age() != dragonrealms.people.Age.ADULT || Bonds.of(player).soul(who.soul()) == null) return null;
        Soul soul = Bonds.of(player).soul(who.soul());
        Tie tie = Dear.tie(player, soul.id);
        if (has(tie, "stood")) return stood(player, who, soul);
        if (has(tie, "heard") && tie.couple()) return heard(player, who, soul);
        int day = Dear.day(player);
        if (tie.couple() && day > tie.since && Story.left(tie, day) == 0 && !Dear.lately(tie, "kept", day, 1)) {
            Dear.mark(Dear.bind(player, soul.id), "kept", day);
            return Answer.say(Component.translatable("date.dragon_realms.day." + (tie.married() ? "married" : "courting") + "." + who.getRandom().nextInt(2), Story.call(player, soul), day - tie.since));
        }
        return null;
    }

    private static boolean has(Tie tie, String what) {
        for (String s : tie.past) if (s.startsWith(what + ":")) return true;
        return false;
    }

    private static void drop(Tie tie, String what) {
        tie.past.removeIf(s -> s.startsWith(what + ":"));
    }

    private static Choice amends(ServerPlayer player, Citizen who, Soul soul, String what, String id, Topics.Tone tone, int bonus) {
        return choice(what + "/" + id, Story.text(what + "." + id), null, true, () -> {
            Tie tie = Dear.bind(player, soul.id);
            drop(tie, what);
            boolean good = Topics.taste(soul, tone) + bonus >= 0;
            if (good) {
                tie.quarrel = 0;
                Dear.like(player, soul.id, 4, "mended");
                if (tie.couple()) Dear.warm(player, soul, 3, Dear.Way.WORDS);
                return Answer.say(any(who, what + ".good"));
            }
            tie.quarrel = tie.couple() ? Dear.day(player) + 1 : 0;
            Dear.like(player, soul.id, -2, "excuses");
            return Answer.say(any(who, what + ".bad"));
        });
    }

    private static Answer stood(ServerPlayer player, Citizen who, Soul soul) {
        List<Choice> all = new ArrayList<>(List.of(amends(player, who, soul, "stood", "sorry", Topics.Tone.WARM, 2), amends(player, who, soul, "stood", "truth", Topics.Tone.FRANK, 1), amends(player, who, soul, "stood", "joke", Topics.Tone.FUN, -1)));
        ItemStack held = player.getMainHandItem();
        if (!held.isEmpty() && (Dear.loves(soul.guise, held) || held.is(dragonrealms.bond.BondContent.BOUQUET.get()))) all.add(choice("stood/gift", Story.text("stood.gift", held.getHoverName()), null, true, () -> {
            Tie tie = Dear.bind(player, soul.id);
            drop(tie, "stood");
            tie.quarrel = 0;
            if (!player.isCreative()) held.shrink(1);
            Dear.like(player, soul.id, 8, "mended");
            return Answer.say(any(who, "stood.good"));
        }));
        return Answer.ask(any(who, "stood.ask", Story.call(player, soul)), all);
    }

    private static Answer heard(ServerPlayer player, Citizen who, Soul soul) {
        return Answer.ask(any(who, "heard.ask", Story.call(player, soul)), List.of(amends(player, who, soul, "heard", "love", Topics.Tone.WARM, 1), amends(player, who, soul, "heard", "truth", Topics.Tone.FRANK, 1), amends(player, who, soul, "heard", "joke", Topics.Tone.FUN, -1)));
    }

    /** Whether they have the heart of a trait, for others. */
    static boolean is(Soul soul, Trait trait) {
        return soul.traits().contains(trait);
    }

    static Vec3 middle(ServerPlayer player) {
        return player.position();
    }
}
