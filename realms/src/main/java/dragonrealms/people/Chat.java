package dragonrealms.people;

import dragonheroes.Chimes;
import dragonrealms.DragonRealms;
import dragonrealms.crime.Law;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.realm.Job;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Talking for the sake of it: how they are, what they think of others, jokes, and questions that they ask back. */
final class Chat {

    /**
     * Something that they want to know. Each answer pleases some and annoys others.
     *
     * @param likes   by answer: those who like to hear it
     * @param minds   by answer: those who do not
     */
    private record Question(Trait[][] likes, Trait[][] minds) {
    }

    private static Trait[] t(Trait... all) {
        return all;
    }

    private static Question q(Trait[] a, Trait[] notA, Trait[] b, Trait[] notB, Trait[] c, Trait[] notC) {
        return new Question(new Trait[][]{a, b, c}, new Trait[][]{notA, notB, notC});
    }

    private static final List<Question> QUESTIONS = List.of(
            // are dragons wicked, or just hungry?
            q(t(Trait.KIND, Trait.CURIOUS), t(Trait.GRUMPY), t(Trait.BRAVE, Trait.GRUMPY), t(Trait.KIND), t(Trait.CHEERFUL, Trait.SHY), t()),
            // a purse in the street
            q(t(Trait.HONEST, Trait.PIOUS, Trait.KIND), t(), t(Trait.GREEDY), t(Trait.HONEST, Trait.PIOUS), t(Trait.CHEERFUL, Trait.LAZY), t(Trait.GRUMPY)),
            // do I work too much?
            q(t(Trait.HONEST, Trait.PIOUS), t(), t(Trait.LAZY, Trait.KIND), t(Trait.GREEDY), t(Trait.CHEERFUL), t(Trait.GRUMPY, Trait.SHY)),
            // where do you come from?
            q(t(Trait.CURIOUS, Trait.GOSSIP), t(), t(Trait.BRAVE), t(Trait.SHY, Trait.KIND), t(Trait.SHY), t(Trait.SUSPICIOUS, Trait.GOSSIP, Trait.CURIOUS)),
            // what do you believe in?
            q(t(Trait.PIOUS), t(), t(Trait.BRAVE), t(Trait.PIOUS), t(Trait.CHEERFUL, Trait.LAZY), t(Trait.PIOUS)),
            // should I go away and make my fortune?
            q(t(Trait.BRAVE, Trait.CURIOUS, Trait.GREEDY), t(), t(Trait.SHY, Trait.LAZY, Trait.KIND), t(Trait.BRAVE), t(Trait.HONEST), t()),
            // can you keep a secret?
            q(t(Trait.GOSSIP, Trait.HONEST), t(Trait.SUSPICIOUS), t(Trait.GREEDY), t(Trait.HONEST, Trait.SUSPICIOUS), t(Trait.SUSPICIOUS, Trait.SHY), t(Trait.GOSSIP)),
            // my neighbour snores and I cannot sleep
            q(t(Trait.KIND, Trait.HONEST), t(), t(Trait.GRUMPY, Trait.BRAVE), t(Trait.KIND), t(Trait.CHEERFUL), t()),
            // is a hero born or made?
            q(t(Trait.PIOUS), t(Trait.HONEST), t(Trait.HONEST, Trait.BRAVE), t(), t(Trait.GRUMPY, Trait.CHEERFUL), t()),
            // the sea or the mountains?
            q(t(Trait.CURIOUS, Trait.CHEERFUL), t(), t(Trait.BRAVE, Trait.GRUMPY), t(), t(Trait.LAZY, Trait.SHY), t(Trait.BRAVE)),
            // do you tell a friend an ugly truth?
            q(t(Trait.HONEST, Trait.BRAVE), t(Trait.SHY), t(Trait.KIND, Trait.SHY), t(Trait.GRUMPY), t(Trait.CHEERFUL, Trait.LAZY), t(Trait.HONEST)),
            // what do you do with your money?
            q(t(Trait.GREEDY, Trait.SUSPICIOUS), t(Trait.CHEERFUL), t(Trait.CHEERFUL, Trait.LAZY), t(Trait.GREEDY), t(Trait.KIND, Trait.PIOUS), t(Trait.GREEDY)),
            // what are you afraid of?
            q(t(Trait.BRAVE), t(Trait.HONEST, Trait.SUSPICIOUS), t(Trait.KIND, Trait.SHY), t(), t(Trait.CHEERFUL, Trait.CURIOUS), t()),
            // with onion or without?
            q(t(Trait.KIND, Trait.HONEST), t(Trait.GRUMPY), t(Trait.GRUMPY, Trait.SUSPICIOUS), t(Trait.KIND), t(Trait.LAZY, Trait.CHEERFUL), t()),
            // somebody has stolen a hen from me
            q(t(Trait.KIND, Trait.PIOUS), t(Trait.GRUMPY, Trait.GREEDY), t(Trait.HONEST, Trait.BRAVE), t(Trait.SHY), t(Trait.CHEERFUL, Trait.GREEDY), t(Trait.HONEST, Trait.PIOUS)),
            // is there somebody who waits for you?
            q(t(Trait.KIND, Trait.PIOUS), t(), t(Trait.BRAVE, Trait.CURIOUS), t(), t(Trait.CHEERFUL, Trait.SHY), t()),
            // what is worse, war or hunger?
            q(t(Trait.KIND, Trait.SHY, Trait.PIOUS), t(Trait.BRAVE), t(Trait.LAZY, Trait.GREEDY), t(), t(Trait.GOSSIP, Trait.CHEERFUL), t(Trait.GRUMPY)));
    /** the one after which they tell something that is not for everybody */
    private static final int SECRET = 6;

    /** who has haggled with whom, and on which day; and who has been asked something */
    private static final Map<String, Integer> DONE = new HashMap<>();

    private Chat() {
    }

    static void clear() {
        DONE.clear();
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("talk." + DragonRealms.ID + "." + key, with);
    }

    private static Component any(Citizen who, String key, Object... with) {
        String k = "talk." + DragonRealms.ID + "." + key;
        int n = Said.count(k);
        return Component.translatable(n == 0 ? k : k + "." + who.getRandom().nextInt(n), with);
    }

    private static Identifier id(String path) {
        return DragonRealms.id("chat/" + path);
    }

    /** Whether this has not been done between the two today; from now on it has. */
    private static boolean first(ServerPlayer player, Citizen who, String what) {
        Integer last = DONE.put(what + player.getUUID() + who.soul(), Minds.day(player.level()));
        return last == null || last != Minds.day(player.level());
    }

    private static boolean done(ServerPlayer player, Citizen who, String what) {
        Integer last = DONE.get(what + player.getUUID() + who.soul());
        return last != null && last == Minds.day(player.level());
    }

    /** Whoever has talked them into it pays less today. */
    static boolean haggled(ServerPlayer player, Citizen who) {
        return done(player, who, "won");
    }

    static void register() {
        Talk.option(Topic.TALK, id("how"), 10, 28, text("chat.how"), (_, who) -> who.fair(), (player, who) -> {
            Voices.murmur(who);
            Minds.remember(player, who, Deed.TALKED);
            who.mind.meet(Mind.Need.COMPANY);
            return Answer.say(how(player, who));
        });
        Talk.option(Tales.PLACE, id("others"), -1, text("chat.others"), (_, who) -> who.town != null && who.fair(), (player, who) -> {
            Voices.murmur(who);
            return Answer.say(others(player, who));
        });
        // once a day each: afterwards they are still there, with the reason
        Talk.options(Topic.US, 60, (player, who) -> !who.fair() ? List.of() : List.of(once(player, who, "joke", text("chat.joke"), Wit.amuse(player, who), () -> joke(player, who))));
        Talk.options(Topic.WORK, 10, (player, who) -> !who.fair() || !Wares.trades(player, who) ? List.of() : List.of(once(player, who, "haggle", text("chat.haggle"), Wit.persuade(player, who), () -> haggle(player, who))));
        Talk.options(Topic.MORE, 90, (player, who) -> !who.fair() || who.town == null || who.job().fights || who.job() == Job.LORD ? List.of() : List.of(once(player, who, "threat", text("chat.threat"), Wit.scare(player, who), () -> Answer.sure("chat/threat", text("chat.threat.sure", Report.name(who)), text("chat.threat.do"), text("chat.threat.not"), () -> threat(player, who))).unkind()));
        Talk.opener(50, Chat::question);
    }

    private static Choice once(ServerPlayer player, Citizen who, String what, Component label, float odds, java.util.function.Supplier<Answer> action) {
        boolean done = done(player, who, what);
        return new Choice(id(what), label, done ? haggled(player, who) && what.equals("haggle") ? text("haggle.won") : text("tomorrow") : Wit.odds(odds), !done, action);
    }

    // ---- what they say

    /** How they are, and why. */
    private static Component how(ServerPlayer player, Citizen who) {
        Mind m = who.mind;
        ServerLevel level = player.level();
        int mood = m.mood();
        Tidings.News news = m.latest();
        if (news != null && news.sort() == Tidings.Sort.KILLED && news.soul() != 0 && (news.soul() == Minds.spouse(who) || Kin.pair(news.soul(), who.soul()) % 100 < 14)) return any(who, "how.grief", news.what());
        if (Minds.since(player, who, Deed.ROBBED) >= 0 && Minds.own(player, who.soul()) < 0) return any(who, "how.robbed");
        int helped = Math.max(Minds.since(player, who, Deed.HELPED), Minds.since(player, who, Deed.SAVED));
        if (helped >= 0 && who.getRandom().nextInt(2) == 0) return helped == 0 ? any(who, "how.helped.today") : text(helped == 1 ? "how.helped.yesterday" : "how.helped", helped);
        if (who.getHealth() < who.getMaxHealth() * 0.6F) return any(who, "how.hurt");
        if (who.town != null && who.town.feasts()) return any(who, "how.feast");
        if (who.town != null && who.town.wet() && who.getRandom().nextInt(2) == 0) return any(who, "how.rain");
        if (m.need(Mind.Need.FOOD) > 80) return any(who, "how.hungry");
        if (m.need(Mind.Need.COMPANY) > 85) return any(who, "how.alone");
        Guise spouse = who.town == null || who.spot == null ? null : spouse(who);
        if (spouse != null && who.getRandom().nextInt(3) == 0) return any(who, "how.spouse", spouse.name());
        if (who.getRandom().nextInt(3) == 0) for (Trait trait : m.traits()) if (who.getRandom().nextBoolean()) return any(who, "how." + trait.name().toLowerCase(java.util.Locale.ROOT));
        return any(who, mood > 30 ? "how.good" : mood < -20 ? "how.bad" : "how.so");
    }

    @Nullable
    private static Guise spouse(Citizen who) {
        var spot = who.town.kin().spouseSpot(who.spot);
        return spot == null ? null : who.town.kin().guise(spot);
    }

    /** What they think of the others. It is all true: who is married, who are friends, and who cannot stand each other. */
    private static Component others(ServerPlayer player, Citizen who) {
        List<Citizen> friends = new ArrayList<>(), rivals = new ArrayList<>(), rest = new ArrayList<>();
        for (Citizen c : who.town.people()) {
            if (c == who || !c.fair() || c.guest) continue;
            if (Kin.friends(who, c)) friends.add(c);
            else if (Kin.rivals(who, c)) rivals.add(c);
            else rest.add(c);
        }
        var dice = who.getRandom();
        // those who like to talk know a bit more than they should
        if (who.mind.is(Trait.GOSSIP) && dice.nextInt(3) == 0 && !Thieves.whispers(player, who).isEmpty()) return any(who, "others.thief", Thieves.whispers(player, who));
        Guise spouse = who.spot == null ? null : spouse(who);
        if (spouse != null && dice.nextInt(4) == 0) return any(who, "others.spouse", spouse.name());
        if (!rivals.isEmpty() && dice.nextInt(3) == 0) {
            Citizen c = rivals.get(dice.nextInt(rivals.size()));
            return any(who, "others.rival", c.getDisplayName(), c.guise().title());
        }
        if (!friends.isEmpty() && dice.nextInt(3) > 0) {
            Citizen c = friends.get(dice.nextInt(friends.size()));
            return any(who, "others.friend", c.getDisplayName(), c.guise().title());
        }
        if (rest.isEmpty()) return any(who, "others.none");
        Citizen c = rest.get(dice.nextInt(rest.size()));
        for (Trait trait : c.mind.traits()) if (dice.nextInt(2) == 0) return Component.translatable("talk." + DragonRealms.ID + ".others.is", c.getDisplayName(), trait.title(c.woman()));
        return any(who, "others.some", c.getDisplayName(), c.guise().title());
    }

    private static Answer joke(ServerPlayer player, Citizen who) {
        first(player, who, "joke");
        boolean funny = Wit.roll(who, Wit.amuse(player, who));
        Component joke = Tales.pick(player, who, "talk." + DragonRealms.ID + ".joke");
        if (!funny) {
            who.mind.touch(-3);
            return Answer.say(Component.empty().append(joke).append("\n").append(any(who, "joke.bad")));
        }
        Minds.remember(player, who, Deed.JOKE);
        who.mind.touch(15);
        who.act(Act.LAUGH);
        Skill.teach(player, "talk", 2);
        return Answer.say(Component.empty().append(joke).append("\n").append(any(who, "joke.good")));
    }

    private static Answer haggle(ServerPlayer player, Citizen who) {
        first(player, who, "haggle");
        if (!Wit.roll(who, Wit.persuade(player, who) - (who.mind.is(Trait.GREEDY) ? 0.12F : 0))) return Answer.say(any(who, "haggle.no"));
        first(player, who, "won");
        Skill.teach(player, "talk", 4);
        Chimes.tell(player, Chimes.COINS);
        return Answer.say(any(who, "haggle.yes"));
    }

    /** The purse or else. It works with some; most of those it works with run to the guards afterwards. */
    private static Answer threat(ServerPlayer player, Citizen who) {
        first(player, who, "threat");
        boolean scared = Wit.roll(who, Wit.scare(player, who));
        Minds.remember(player, who, Deed.THREAT);
        if (!scared) {
            Law.threatened(player, who, 0);
            return Answer.bye(any(who, "threat.no"));
        }
        int coins = 0;
        for (ItemStack stack : who.pockets()) if (stack.is(Items.EMERALD)) {
            coins += stack.getCount();
            stack.setCount(0);
        }
        if (coins > 0) Wares.give(player, new ItemStack(Items.EMERALD, coins));
        Chimes.tell(player, Chimes.CUT_PURSE);
        who.act(Act.HANDS_UP);
        // who dares tells; who does not only spreads it among friends
        boolean tells = !who.mind.is(Trait.SHY) && who.getRandom().nextInt(3) > 0;
        if (tells) Law.threatened(player, who, coins);
        else who.fear.of(player, 160);
        return Answer.bye(any(who, coins > 0 ? "threat.yes" : "threat.poor"));
    }

    // ---- what they ask

    /** Now and then, once a day at most, they are the ones who want to know. */
    @Nullable
    private static Answer question(ServerPlayer player, Citizen who) {
        if (!who.fair() || who.town == null || Minds.liking(player, who) < -25 || who.getRandom().nextInt(who.mind.is(Trait.CURIOUS) || who.mind.is(Trait.GOSSIP) ? 3 : 5) > 0 || !first(player, who, "ask")) return null;
        List<Integer> left = new ArrayList<>();
        for (int i = 0; i < QUESTIONS.size(); i++) if (answer(player, who, i) < 0) left.add(i);
        return left.isEmpty() ? null : ask(player, who, left.get(who.getRandom().nextInt(left.size())));
    }

    /** What this player told them when they asked it, or -1. */
    static int answer(ServerPlayer player, Citizen who, int n) {
        for (int i = 0; i < 3; i++) if (Minds.told(player, who, "q:" + n + ":" + i)) return i;
        return -1;
    }

    /** They have not forgotten what they were told some day, or null. */
    @Nullable
    static Component recall(ServerPlayer player, Citizen who) {
        List<String> all = new ArrayList<>();
        for (int n = 0; n < QUESTIONS.size(); n++) {
            int a = answer(player, who, n);
            if (a >= 0 && Said.count("talk." + DragonRealms.ID + ".recall." + n + "." + a) > 0 && !Minds.told(player, who, "recalled" + n)) all.add(n + "." + a);
        }
        if (all.isEmpty()) return null;
        String one = all.get(who.getRandom().nextInt(all.size()));
        Minds.tell(player, who, "recalled" + one.substring(0, one.indexOf('.')));
        return any(who, "recall." + one);
    }

    private static Answer ask(ServerPlayer player, Citizen who, int n) {
        List<Choice> all = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            int answer = i;
            all.add(new Choice(id("q" + n + "/" + i), text("ask." + n + "." + i), null, true, () -> answered(player, who, n, answer)));
        }
        return Answer.wonder(text("ask." + n), all);
    }

    private static Answer answered(ServerPlayer player, Citizen who, int n, int answer) {
        Question q = QUESTIONS.get(n);
        int taste = 1;
        for (Trait t : q.likes[answer]) if (who.mind.is(t)) taste += 3;
        for (Trait t : q.minds[answer]) if (who.mind.is(t)) taste -= 4;
        Minds.like(player, who, taste, "question");
        Minds.tell(player, who, "q:" + n + ":" + answer);
        who.mind.touch(taste * 2);
        who.mind.meet(Mind.Need.COMPANY);
        Skill.teach(player, "talk", 2);
        if (n == SECRET && answer == 0 && taste > 0) {
            Component secret = Thieves.secret(player, who);
            if (secret != null) return Answer.say(secret);
        }
        return Answer.say(any(who, taste >= 3 ? "ask.good" : taste < 0 ? "ask.bad" : "ask.so"));
    }
}
