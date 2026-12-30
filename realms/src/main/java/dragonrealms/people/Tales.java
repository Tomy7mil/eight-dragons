package dragonrealms.people;

import dragonheroes.Hero;
import dragonheroes.Title;
import dragonheroes.Vocation;
import dragonrealms.DragonRealms;
import dragonrealms.accord.Accords;
import dragonrealms.accord.Affairs;
import dragonrealms.accord.Fortunes;
import dragonrealms.faith.Devotion;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.realm.Job;
import dragonrealms.realm.Livelihood;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** What people have to tell when one asks: their life, their house, their work, the place where they live and its neighbours, and what they think of who asks. Nobody tells the same twice while there is something else to tell. */
final class Tales {
    static final String ME = "me", PLACE = "place", FAVOUR = "favour";
    private static final String KEY = "tale." + DragonRealms.ID + ".";

    private Tales() {
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable(KEY + key, with);
    }

    /** One out of a numbered list, another one every time for the same player. */
    static Component pick(ServerPlayer player, Citizen who, String key, Object... with) {
        int n = Said.count(key);
        return Component.translatable(n == 0 ? key : key + "." + Minds.fresh(player, who, key.replace("." + DragonRealms.ID + ".", ":"), n), with);
    }

    private static Component any(ServerPlayer player, Citizen who, String key, Object... with) {
        return pick(player, who, KEY + key, with);
    }

    /** The same, or nothing if nobody has written anything about it. */
    @Nullable
    private static Component maybe(ServerPlayer player, Citizen who, String key, Object... with) {
        int n = Said.count(KEY + key);
        // once is enough for something of which there is only one way to say it
        if (n == 0 || Minds.told(player, who, (KEY + key).replace("." + DragonRealms.ID + ".", ":") + "#" + (n - 1)) && n == 1) return null;
        return any(player, who, key, with);
    }

    private static Component two(Component one, @Nullable Component other) {
        return other == null ? one : Component.empty().append(one).append(" ").append(other);
    }

    private static Identifier id(String path) {
        return DragonRealms.id("tale/" + path);
    }

    static Component name(Realm realm) {
        return Component.literal(realm.name()).withColor(0xFFE0A0);
    }

    static Component name(Guise who) {
        return Component.literal(who.name()).withColor(0xE8C878);
    }

    private static boolean day(ServerPlayer player, Citizen who, String what) {
        return Minds.told(player, who, what + Minds.day(player.level()));
    }

    static void register() {
        Talk.menu(Topic.TALK, ME, 13, text("menu.me"), (_, who) -> talks(who) ? 0 : -1);
        // those who go with a player have a life too
        Talk.menu(Talk.MATE, Topic.TALK, ME, 13, text("menu.me"), (_, who) -> who.guise().age().child() ? -1 : 0);
        Talk.menu(Topic.TALK, PLACE, 14, text("menu.place"), (_, who) -> who.town != null && who.role().isEmpty() ? 0 : -1);
        ask(ME, "life", 0, (_, _) -> true, Tales::life);
        ask(ME, "family", 1, (_, _) -> true, Tales::family);
        ask(ME, "work", 2, (_, _) -> true, Tales::work);
        Talk.option(ME, id("dream"), 3, text("ask.dream"), (_, _) -> true, (player, who) -> {
            Voices.murmur(who);
            return Dreams.ask(player, who);
        });
        ask(ME, "you", 4, (_, _) -> true, Tales::you);
        ask(ME, "advice", 5, (_, _) -> true, Tales::advice);
        Talk.menu(Topic.HELP, FAVOUR, 60, text("ask.favour"), (player, who) -> who.town != null && talks(who) && Minds.liking(player, who) >= 5 ? 0 : -1);
        Talk.options(FAVOUR, 0, Tales::favours);
        ask(PLACE, "lives", 0, (_, _) -> true, Tales::lives);
        ask(PLACE, "needs", 1, (_, _) -> true, Tales::needs);
        ask(PLACE, "near", 2, (_, _) -> true, Tales::near);
        ask(PLACE, "past", 3, (_, _) -> true, Tales::past);
        ask(PLACE, "rules", 4, (_, _) -> true, Tales::rules);
        Talk.options(Topic.HELP, 0, Tales::debts);
    }

    private interface Line {
        Component say(ServerPlayer player, Citizen who);
    }

    private static void ask(String menu, String what, int order, java.util.function.BiPredicate<ServerPlayer, Citizen> when, Line line) {
        Talk.option(menu, id(what), order, text("ask." + what), when, (player, who) -> {
            Voices.murmur(who);
            // to be listened to does everybody good
            if (!who.bonded()) Minds.like(player, who, 1, "tale:" + what);
            who.mind.meet(Mind.Need.COMPANY);
            Skill.teach(player, "talk", 1);
            return Answer.say(line.say(player, who));
        });
    }

    static boolean talks(Citizen who) {
        return !who.guise().age().child() && !who.outlaw() && !who.isCaptive() && (who.role().isEmpty() || who.role().equals("kin"));
    }

    // ---- who they are

    private static Component life(ServerPlayer player, Citizen who) {
        Component first = any(player, who, "life." + who.job().id()), more = null;
        int d = who.getRandom().nextInt(3);
        if (d == 0) for (Trait trait : who.mind.traits()) if (who.getRandom().nextBoolean()) more = maybe(player, who, "life.trait." + trait.name().toLowerCase(Locale.ROOT));
        if (d == 1) more = maybe(player, who, "life.race." + who.race().id());
        Fates.Fate f = Fates.known(player.level(), who.soul());
        if (f != null && !f.past.isEmpty() && who.getRandom().nextInt(2) == 0) more = maybe(player, who, "life.did." + f.past.getLast());
        return two(first, more);
    }

    private static Component family(ServerPlayer player, Citizen who) {
        ServerLevel level = player.level();
        Tidings.News news = who.mind.latest();
        if (news != null && news.sort() == Tidings.Sort.KILLED && news.soul() != 0 && (news.soul() == Minds.spouse(who) || Kin.pair(news.soul(), who.soul()) % 100 < 14)) return any(player, who, "family.grief", news.what());
        List<Component> all = new ArrayList<>();
        if (who.town != null && who.spot != null) {
            long spouse = Minds.spouse(who);
            Guise with = spouse == 0 ? null : who.town.guise(spouse);
            if (with != null) all.add(any(player, who, "family.spouse", name(with), Component.empty().append(with.title())));
            List<Guise> house = who.town.kin().house(who.spot).stream().map(p -> who.town.kin().guise(p)).filter(g -> g != null && g.seed() != spouse).toList();
            if (!house.isEmpty()) all.add(any(player, who, "family.house", name(house.get(who.getRandom().nextInt(house.size())))));
        }
        if (who.realm() != null && who.guise().dice(320) % 3 == 0) {
            List<Realm> near = Fortunes.neighbours(level, who.realm());
            if (!near.isEmpty()) all.add(any(player, who, "family.far", name(Dreams.kin(who.guise())), name(near.get(who.guise().dice(311) % Math.min(3, near.size())))));
        }
        if (all.isEmpty()) return any(player, who, "family.alone");
        return all.size() > 1 ? two(all.get(0), all.get(1)) : all.getFirst();
    }

    private static Component work(ServerPlayer player, Citizen who) {
        Component first = who.honour().isEmpty() ? any(player, who, "work." + who.job().id()) : any(player, who, "work." + who.honour());
        if (who.town == null || who.job().fights || who.job() == Job.LORD) return first;
        int stock = who.town.fortune().stock(Wares.kind(who.job()));
        return stock < 30 ? two(first, any(player, who, "work.short")) : stock > 85 && who.getRandom().nextBoolean() ? two(first, any(player, who, "work.plenty")) : first;
    }

    /** What they think of who asks, as openly as they are. */
    private static Component you(ServerPlayer player, Citizen who) {
        int like = Minds.liking(player, who);
        Component first = any(player, who, "you." + (like <= -25 ? 0 : like < 5 ? 1 : like < 25 ? 2 : like < 55 ? 3 : 4));
        Hero hero = Hero.of(player);
        List<Component> more = new ArrayList<>();
        Tidings.News feat = Tidings.of(player.level()).feat(player.level(), player.getUUID());
        if (feat != null) more.add(any(player, who, "you.feat", feat.what()));
        if (hero.born()) {
            Component race = hero.look().race() == who.race() ? maybe(player, who, "you.kin") : maybe(player, who, "you.race." + hero.look().race().id());
            if (race != null) more.add(race);
            Vocation vocation = Vocation.byId(hero.vocation());
            Component trade = vocation == null ? null : maybe(player, who, "you.vocation." + hero.vocation());
            if (trade != null) more.add(trade);
            Title title = Title.byId(hero.title());
            if (title != null) more.add(any(player, who, "you.title", title.title()));
        }
        Devotion d = Devotion.of(player);
        if (d.faith() == who.faith()) more.add(any(player, who, "you.faith"));
        if (Fates.known(player.level(), who.soul()) instanceof Fates.Fate f && player.getUUID().equals(f.helper) && f.done >= 0) return any(player, who, "you.dream");
        return more.isEmpty() ? first : two(first, more.get(who.getRandom().nextInt(more.size())));
    }

    /** Something useful, if there is something to be said; or else what their grandmother used to say. */
    private static Component advice(ServerPlayer player, Citizen who) {
        ServerLevel level = player.level();
        List<Component> all = new ArrayList<>();
        Realm realm = who.realm();
        if (realm != null) {
            var standing = Realms.of(level).standing(realm, player);
            if (standing.bounty() > 0) all.add(any(player, who, "advice.wanted"));
            for (Realm r : Fortunes.neighbours(level, realm)) if (Accords.hostile(level, realm, r)) all.add(any(player, who, "advice.war", name(r), Affairs.keeper(who)));
        }
        if (player.getHealth() < player.getMaxHealth() * 0.5F) all.add(any(player, who, "advice.hurt"));
        if (player.getArmorValue() < 6) all.add(any(player, who, "advice.bare"));
        if (level.isDarkOutside()) all.add(any(player, who, "advice.night"));
        if (player.getFoodData().getFoodLevel() < 10) all.add(any(player, who, "advice.hungry"));
        if (!all.isEmpty() && who.getRandom().nextInt(3) > 0) return all.get(who.getRandom().nextInt(all.size()));
        Component own = who.getRandom().nextBoolean() ? maybe(player, who, "advice." + who.job().id()) : null;
        return own != null ? own : any(player, who, "advice");
    }

    // ---- where they live

    private static Component lives(ServerPlayer player, Citizen who) {
        var fortune = who.town.fortune();
        Component step = any(player, who, "place.step." + fortune.step(), who.town.realm.name());
        // what one sees there says it better than numbers
        return two(any(player, who, "place.lives." + fortune.makes.id()), step);
    }

    private static Component needs(ServerPlayer player, Citizen who) {
        var fortune = who.town.fortune();
        Livelihood want = fortune.want();
        int stock = fortune.stock(want);
        if (stock > 60) return any(player, who, "place.needs.none");
        return two(any(player, who, stock < 30 ? "place.needs.much" : "place.needs.some", want.goods()), any(player, who, "place.needs.how", Affairs.keeper(who)));
    }

    /** One neighbour after the other, the one with whom there is most to tell first. */
    private static Component near(ServerPlayer player, Citizen who) {
        ServerLevel level = player.level();
        Realm realm = who.town.realm;
        Accords accords = Accords.of(level);
        List<Realm> all = new ArrayList<>(Fortunes.neighbours(level, realm));
        if (all.isEmpty()) return any(player, who, "near.none");
        all.sort(java.util.Comparator.comparingInt(r -> switch (accords.state(realm, r)) {
            case WAR -> 0;
            case TRUCE -> 1;
            case ALLY, RIVAL -> 2;
            case FRIEND -> 3;
            case NEUTRAL -> 4;
        }));
        Realm chosen = all.getFirst();
        for (Realm r : all) if (!day(player, who, "near:" + r.centre().asLong() + ":")) {
            chosen = r;
            break;
        }
        Minds.tell(player, who, "near:" + chosen.centre().asLong() + ":" + Minds.day(level));
        Accords.State state = accords.state(realm, chosen);
        Component first = any(player, who, "near." + state.name().toLowerCase(Locale.ROOT), name(chosen));
        Accords.Cause cause = accords.cause(realm, chosen);
        if (cause != null && state != Accords.State.NEUTRAL) return two(first, any(player, who, cause.reason().weight > 0 ? "near.why.good" : "near.why.bad", cause.text()));
        return two(first, any(player, who, "near.where", Hints.where(who.position(), chosen.centre()), Livelihood.of(chosen).title()));
    }

    /** Everybody in a place tells the same two stories about how it began. */
    private static Component past(ServerPlayer player, Citizen who) {
        Realm realm = who.town.realm;
        int n = Math.max(1, Said.count(KEY + "past")), k = (int) Math.floorMod(realm.seed() >> 5, (long) n);
        boolean again = Minds.told(player, who, "past");
        Minds.tell(player, who, "past");
        return again ? any(player, who, "past.race." + realm.race().id(), realm.name()) : text("past." + k, realm.name());
    }

    private static Component rules(ServerPlayer player, Citizen who) {
        if (Affairs.speaks(who)) return any(player, who, "rules.me");
        for (Job job : Affairs.KEEPERS) for (Guise g : who.town.kin().all()) if (g.job() == job) {
            Component first = any(player, who, "rules." + (job == Job.LORD ? "lord" : "other"), name(g), g.title());
            for (Trait trait : Trait.of(g)) return two(first, any(player, who, "rules.like", trait.title(g.woman())));
            return first;
        }
        return any(player, who, "rules.none");
    }

    // ---- small favours

    private static List<Choice> favours(ServerPlayer player, Citizen who) {
        List<Choice> all = new ArrayList<>();
        int own = Minds.own(player, who.soul());
        Minds.Bond bond = Minds.bond(player, who.soul());
        boolean fed = day(player, who, "food");
        all.add(new Choice(id("favour/food"), text("favour.food"), fed ? text("tomorrow") : null, !fed, () -> {
            Minds.tell(player, who, "food" + Minds.day(player.level()));
            // nobody gives what they do not have
            if (who.town.fortune().stock(Livelihood.FARMING) < 15 && !who.mind.is(Trait.KIND) || who.mind.is(Trait.GREEDY) && own < 20) return Answer.say(any(player, who, "favour.food.no"));
            Wares.give(player, new ItemStack(who.job() == Job.COOK ? Items.COOKED_BEEF : Items.BREAD, 3));
            return Answer.say(any(player, who, "favour.food.yes"));
        }));
        boolean trusts = own >= 28 && bond.debt == 0;
        all.add(new Choice(id("favour/lend"), text("favour.lend"), bond.debt > 0 ? text("favour.owed", bond.debt) : own < 28 ? text("favour.friends") : null, trusts, () -> {
            if (who.mind.is(Trait.GREEDY)) return Answer.say(any(player, who, "favour.lend.no"));
            int sum = who.job() == Job.BEGGAR ? 2 : who.job() == Job.LORD || who.job() == Job.MERCHANT ? 10 : 6;
            bond.debt = sum;
            bond.by = Minds.day(player.level()) + 4;
            Wares.give(player, new ItemStack(Items.EMERALD, sum));
            dragonheroes.Chimes.tell(player, dragonheroes.Chimes.COINS);
            return Answer.say(any(player, who, "favour.lend.yes", sum));
        }));
        boolean said = Minds.told(player, who, "word" + Minds.day(player.level()) / 3);
        all.add(new Choice(id("favour/word"), text("favour.word"), own < 28 ? text("favour.friends") : said ? text("tomorrow") : null, own >= 28 && !said, () -> {
            Minds.tell(player, who, "word" + Minds.day(player.level()) / 3);
            dragonrealms.crime.Law.regard(player, who.town.realm, who.job() == Job.LORD || who.job() == Job.PRIEST ? 7 : 4, 70);
            Tidings.tell(player.level(), who.town.realm, Tidings.Sort.WORKS, who.soul(), player.getGameProfile().name(), who.getDisplayName(), player.getUUID());
            dragonheroes.Chimes.tell(player, dragonheroes.Chimes.TRUST_UP);
            return Answer.say(any(player, who, "favour.word.yes", who.town.realm.name()));
        }));
        return all;
    }

    /** What one owes them, in things or in money, on the first page so that nobody has to look for it. */
    private static List<Choice> debts(ServerPlayer player, Citizen who) {
        Minds.Bond bond = Minds.known(player, who.soul());
        if (bond == null || who.bonded()) return List.of();
        List<Choice> all = new ArrayList<>();
        if (bond.debt > 0) all.add(new Choice(id("pay"), text("pay", bond.debt), null, dragonrealms.crime.Law.affords(player, bond.debt), () -> {
            if (!Wares.pay(player, bond.debt)) return Answer.nothing();
            boolean late = Minds.day(player.level()) > bond.by;
            bond.debt = 0;
            Minds.like(player, who.soul(), late ? 2 : 6, "debt");
            return Answer.say(any(player, who, late ? "pay.late" : "pay.said"));
        }).now(94));
        if (!bond.favour.isEmpty()) {
            ItemStack thing = dragonheroes.Growth.thing(bond.favour);
            if (thing.isEmpty() || Minds.day(player.level()) > bond.by + 2) {
                bond.favour = "";
                return all;
            }
            int have = player.getInventory().countItem(thing.getItem());
            all.add(new Choice(id("bring"), text("bring", thing.getCount(), thing.getHoverName()), text("bring.have", have, thing.getCount()), have >= thing.getCount(), () -> Callers.brought(player, who, bond, thing)).now(96));
        }
        return all;
    }

}
