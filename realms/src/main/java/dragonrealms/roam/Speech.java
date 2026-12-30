package dragonrealms.roam;

import dragonheroes.Chimes;
import dragonheroes.Hero;
import dragonheroes.Stat;
import dragonrealms.DragonRealms;
import dragonrealms.bond.Band;
import dragonrealms.bond.Friendship;
import dragonrealms.crime.Law;
import dragonrealms.crime.Worth;
import dragonrealms.people.*;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.people.Topic;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import dragonrealms.saga.Sagas;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** What is said on the road, and what one can answer. */
final class Speech {
    /** the page of the window of those who are met out there */

    private Speech() {
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("roam." + DragonRealms.ID + "." + key, with);
    }

    /** One of a list of lines. */
    static Component any(Citizen who, String key, Object... with) {
        String k = "roam." + DragonRealms.ID + "." + key;
        int n = Said.count(k);
        return Component.translatable(n == 0 ? k : k + "." + who.getRandom().nextInt(n), with);
    }

    static void tell(ServerPlayer player, String key, int color, Object... with) {
        player.sendSystemMessage(text(key, with).withColor(color));
    }

    static Component purpose(Party p) {
        return p.goal != null ? text("purpose." + p.purpose.name().toLowerCase(Locale.ROOT), p.goal.name()) : text("purpose." + (p.outlaw ? "wander" : p.purpose.name().toLowerCase(Locale.ROOT)));
    }

    /** A small line under the eyes: what is wanted of the player. */
    static void hint(ServerPlayer player, Meetings.@Nullable Mood mood) {
        String key = mood == null ? "hint.warned" : mood == Meetings.Mood.ROB || mood == Meetings.Mood.FOE ? "hint.danger" : mood == Meetings.Mood.PLEA ? "hint.plea" : "hint.hail";
        player.sendOverlayMessage(text(key).withColor(mood == null ? 0xFF5040 : mood == Meetings.Mood.ROB || mood == Meetings.Mood.FOE ? 0xFF8A50 : 0xFFE08A));
    }

    /** What a place has heard of a player from those who have come home. */
    static void word(ServerPlayer player, Realm place, int regard, int bounty) {
        tell(player, bounty > 0 ? "word.crime" : regard < 0 ? "word.bad" : "word.good", regard < 0 ? 0xFF9A78 : 0xA8E8A0, place.name(), bounty);
        Chimes.tell(player, regard < 0 ? Chimes.TRUST_DOWN : Chimes.TRUST_UP);
    }

    /** The road is free of these ones. */
    static void freed(ServerPlayer player, Party p) {
        tell(player, "freed", 0xE8D8A0);
        dragonheroes.Dealings.teach(player, "defend", 20);
    }

    static void reward(ServerPlayer player, Wanderer who, ItemStack gift) {
        if (!gift.isEmpty()) {
            tell(player, "reward", 0xA8E8A0, who.bond() == null ? "" : who.bond().shortName(), gift.getCount(), gift.getHoverName());
            Folks.give(player, gift);
        }
        Chimes.tell(player, Chimes.TRUST_UP);
    }

    static void shared(ServerPlayer player, Party p, List<ItemStack> part) {
        MutableComponent all = Component.empty();
        int n = 0;
        for (ItemStack s : part) all.append(n++ == 0 ? "" : ", ").append(s.getCount() + " × ").append(s.getHoverName());
        tell(player, n == 0 ? "shared.none" : "shared", 0xA8E8A0, all);
    }

    // ---- choices

    private static Choice choice(String id, Component label, @Nullable Component hint, boolean open, Supplier<Answer> action) {
        return new Choice(DragonRealms.id("roam/" + id), label, hint, open, action);
    }

    /** What somebody wants for a day, or nothing from who is dear to them. */
    static int wage(ServerPlayer player, Wanderer who) {
        int own = Minds.own(player, who.soul());
        if (own >= 28 || own >= 12 && (Minds.since(player, who.soul(), Deed.TRAVELLED) >= 0 || Minds.since(player, who.soul(), Deed.HELPED) >= 0 || Minds.since(player, who.soul(), Deed.SAVED) >= 0)) return 0;
        return Math.clamp(2 + Sagas.of(player.level().getServer()).of(who.soul(), who.guise()).level() / 4, 2, 12);
    }

    private static Component emeralds(int n) {
        return Component.translatable("talk." + DragonRealms.ID + (n == 1 ? ".emerald" : ".emeralds"), n);
    }

    static void register() {
        Talk.opener(0, (player, who) -> who instanceof Wanderer w && w.guide() != null ? open(w.guide().meetings, player, w) : null);
        for (Topic topic : Topic.values()) Talk.options(Talk.PARTY, topic, 5, (player, who) -> who instanceof Wanderer w && w.guide() != null ? page(player, w, w.guide(), topic) : List.of());
        // who has been out has something to tell at home
        Talk.options(Topic.TALK, 32, (player, who) -> {
            Parties.Tale tale = who instanceof Wanderer || who.realm() == null ? null : Parties.of(player.level()).tale(player.level(), who.soul());
            return tale == null ? List.of() : List.of(choice("tale", text("ask.tale"), null, true, () -> Answer.say(tale(player, who, tale))));
        });
    }

    private static Component tale(ServerPlayer player, Citizen who, Parties.Tale t) {
        MutableComponent all = Component.empty().append(any(who, "tale." + t.purpose().name().toLowerCase(Locale.ROOT), t.got()));
        if (t.lost() > 0) all.append(" ").append(any(who, "tale.lost", t.lost()));
        else if (t.slain() > 0) all.append(" ").append(any(who, "tale.slain", t.slain()));
        if (!t.met().isEmpty()) all.append(" ").append(t.met().equals(player.getGameProfile().name()) ? any(who, t.liked() ? "tale.you" : "tale.you.bad") : any(who, "tale.other", t.met()));
        return all;
    }

    /** What they say when a player speaks to them first. */
    private static Answer open(Meetings m, ServerPlayer player, Wanderer who) {
        Meetings.One o = m.one(player);
        Party p = m.g().party;
        Plea plea = m.g().plea;
        if (plea != null && plea.kind() == Plea.Kind.LOST && plea.whom == who) return Answer.ask(any(who, "lost.found", p.first().shortName()), List.of(choice("lead", text("say.lead"), null, true, () -> {
            plea.helper = player.getUUID();
            who.begin(null);
            return Answer.bye(any(who, "lost.led"));
        }), choice("later", text("say.later"), null, true, () -> Answer.bye(any(who, "lost.wait")))));
        if (o.stage == Meetings.Stage.SEEN && !p.fellow(player.getUUID())) {
            // the player has come up before anybody could call out
            if (o.mood == Meetings.Mood.PASS && o.since == 0) o.mood = m.g().plea != null ? Meetings.Mood.PLEA : p.outlaw ? Meetings.Mood.ROB : Meetings.Mood.GREET;
            if (o.mood.asks()) {
                o.stage = Meetings.Stage.ASKED;
                o.patience = 500;
                if (o.mood == Meetings.Mood.ROB) for (Wanderer w : m.g().folk) w.reveal();
            } else o.stage = Meetings.Stage.KNOWN;
        }
        if (o.stage == Meetings.Stage.ASKED && o.mood != Meetings.Mood.WARM) {
            o.speaker = who;
            o.shown = true;
            return first(m, player, who, o);
        }
        if (o.stage == Meetings.Stage.WARNED) return Answer.bye(any(who, "warn"));
        o.stage = Meetings.Stage.KNOWN;
        if (plea != null && plea.helper == null) return plead(m, player, who, plea);
        return Answer.say(hello(m, player, who));
    }

    private static Component hello(Meetings m, ServerPlayer player, Wanderer who) {
        Party p = m.g().party;
        String name = player.getGameProfile().name(), key = p.fellow(player.getUUID()) ? "hello.fellow" : Minds.own(player, who.soul()) >= 28 ? "hello.friend" : p.stage == Party.Stage.CAMP ? "hello.camp" : p.stage == Party.Stage.WORK ? "hello.work" : m.liking(player) <= -15 ? "hello.cold" : "hello";
        m.met(player, "greeted".equals(key) ? "greeted" : m.liking(player) <= -15 ? "rude" : "greeted", null);
        return any(who, key, name, purpose(p));
    }

    /** The question that they have called out, with what one can answer. */
    static Answer first(Meetings m, ServerPlayer player, Wanderer who, Meetings.One o) {
        String name = player.getGameProfile().name();
        Party p = m.g().party;
        return switch (o.mood) {
            case ROB, FOE -> demand(m, player, who, o, any(who, o.spared ? p.outlaw ? "spare.rob" : "spare" : o.mood == Meetings.Mood.ROB ? "rob.ask" : "foe.ask", name, p.home == null ? "" : p.home.name()));
            case HAIL, SHOO -> asked(m, player, who, o, any(who, o.mood == Meetings.Mood.SHOO ? "shoo.ask" : "hail.ask", name));
            case PLEA -> m.g().plea == null ? Answer.say(hello(m, player, who)) : plead(m, player, who, m.g().plea);
            default -> {
                o.stage = Meetings.Stage.KNOWN;
                yield friendly(m, player, who);
            }
        };
    }

    /** Whoever comes over has something to say: they share what they have, warn of something, or want company. */
    private static Answer friendly(Meetings m, ServerPlayer player, Wanderer who) {
        Guide g = m.g();
        Party p = g.party;
        String name = player.getGameProfile().name();
        var dice = who.getRandom();
        if (player.getFoodData().getFoodLevel() < 13 && m.first(player, "bread")) {
            Folks.give(player, new ItemStack(p.first().pack.countItem(Items.COOKED_BEEF) > 0 ? Items.COOKED_BEEF : Items.BREAD, 3));
            return Answer.say(any(who, "give.food", name));
        }
        if (p.goal == null && !p.outlaw && p.stage != Party.Stage.BACK && p.stage != Party.Stage.CAMP && Fellows.of(player) == null && dice.nextInt(5) < 3 && m.first(player, "offer")) {
            boolean wander = p.purpose == Purpose.WANDER;
            return Answer.ask(any(who, wander ? "offer.hunt" : "offer", name, purpose(p)), List.of(choice("yes", text("say.offer.yes"), null, true, () -> {
                if (wander) hunts(player, g);
                Fellows.join(player, g);
                return Answer.bye(any(who, "ok.join", name, purpose(p)));
            }), choice("no", text("say.offer.no"), null, true, () -> Answer.say(any(who, "offer.no")))));
        }
        Component hint = Folks.around(player, who);
        return Answer.say(hint == null ? hello(m, player, who) : Component.empty().append(any(who, "by_the_way", name)).append(" ").append(hint));
    }

    /** From now on it is a hunt. */
    private static void hunts(ServerPlayer player, Guide g) {
        Party p = g.party;
        p.purpose = Purpose.HUNT;
        p.need = Work.need(Purpose.HUNT, p.folk.size() + 1);
        p.done = 0;
        p.stage(Party.Stage.WORK, player.level().getGameTime());
        g.stop();
        g.work = null;
    }

    /** All right, whoever you are. */
    private static Answer welcome(Meetings m, ServerPlayer player, Wanderer who, Meetings.One o, String key) {
        String name = player.getGameProfile().name();
        m.peace(player, o, "greeted");
        o.mood = Meetings.Mood.GREET;
        dragonheroes.Dealings.teach(player, "befriend", 4);
        return Answer.say(any(who, key, name, purpose(m.g().party)));
    }

    private static Answer refused(Meetings m, ServerPlayer player, Wanderer who, Meetings.One o, String key) {
        if (m.dares(player) && (o.trust < -20 || Minds.is(who, Trait.GRUMPY) && o.trust < -8)) {
            m.warn(player, o);
            return Answer.bye(any(who, "warn"));
        }
        m.peace(player, o, "rude");
        return Answer.bye(any(who, key));
    }

    // ---- "Who are you?"

    private static int trust(Meetings m, ServerPlayer player, Wanderer who) {
        int t = m.liking(player) / 2 + m.regard(player) / 3;
        if (Hero.of(player).born() && dragonheroes.Traits.race(player) == who.race()) t += 8;
        if (Minds.is(who, Trait.SUSPICIOUS)) t -= 12;
        if (Minds.is(who, Trait.KIND)) t += 8;
        if (Minds.is(who, Trait.GRUMPY)) t -= 6;
        if (Folks.bloody(player)) t -= 10;
        return t;
    }

    private static Answer asked(Meetings m, ServerPlayer player, Wanderer who, Meetings.One o, Component line) {
        Party p = m.g().party;
        List<Choice> all = new ArrayList<>();
        String name = player.getGameProfile().name();
        Realm from = from(player);
        int level = Stat.level(Hero.of(player)), trust = trust(m, player, who) + o.trust;
        all.add(choice("who", from == null ? text("say.who", name) : text("say.who.from", name, from.name()), null, true, () -> {
            boolean famous = level >= 45 || Folks.feat(player);
            int t = trust + 14 + (famous ? 14 : 0) + (from != null && from.equals(p.home) ? 25 : 0);
            m.met(player, "greeted", "name");
            if (from != null && p.home != null && !from.equals(p.home) && dragonrealms.accord.Accords.of(player.level()).state(p.home, from) == dragonrealms.accord.Accords.State.WAR) t -= 40;
            o.trust += 10;
            return t >= 0 ? welcome(m, player, who, o, famous ? "ok.famous" : o.mood == Meetings.Mood.SHOO ? "ok.shoo" : "ok.name") : refused(m, player, who, o, "no.name");
        }));
        ItemStack food = food(player);
        if (!food.isEmpty()) all.add(choice("food", text("say.food"), Component.empty().append("2 × ").append(food.getHoverName()), true, () -> {
            ItemStack given = food(player);
            if (given.isEmpty()) return Answer.nothing();
            p.load(given.copyWithCount(Math.min(2, given.getCount())));
            if (!player.isCreative()) given.shrink(Math.min(2, given.getCount()));
            Minds.remember(player, who, Deed.FED);
            for (Wanderer w : m.g().folk) if (w != who) Minds.like(player, w.soul(), 3, "food");
            return welcome(m, player, who, o, "ok.food");
        }));
        all.add(choice("ask", text("say.ask"), null, true, () -> {
            o.trust += 2;
            return new Answer(Component.empty().append(any(who, "doing", purpose(p))).append(" ").append(any(who, "and.you")), true, asked(m, player, who, o, line).ask());
        }));
        if (Folks.trades(player, who)) all.add(choice("trade", text("say.trade"), null, true, () -> trust + 10 >= 0 ? welcome(m, player, who, o, "ok.trade") : refused(m, player, who, o, "no.trade")));
        float lie = Math.clamp(Wit.persuade(player, who) - 0.06F, 0.05F, 0.92F), scare = Wit.scare(player, who) * Math.clamp(Threat.side(player) / Threat.of(player, p), 0.35F, 1.4F);
        all.add(choice("bluff", p.home == null ? text("say.bluff.rover") : text("say.bluff", p.home.name()), Wit.odds(lie), true, () -> {
            m.met(player, "greeted", "lie");
            if (Wit.roll(who, lie)) return welcome(m, player, who, o, "ok.bluff");
            Minds.like(player, who.soul(), -6, "lie");
            o.trust -= 18;
            return refused(m, player, who, o, "no.bluff");
        }));
        float real = Math.clamp(scare, 0.04F, 0.95F);
        all.add(choice("scare", text("say.scare"), Wit.odds(real), true, () -> {
            for (Wanderer w : m.g().folk) Minds.like(player, w.soul(), -8, "scared");
            if (p.home != null) p.news.merge(player.getUUID(), -3, Integer::sum);
            if (Wit.roll(who, real)) {
                m.peace(player, o, "rude");
                return Answer.bye(any(who, "ok.scare"));
            }
            o.trust -= 30;
            return refused(m, player, who, o, "no.scare");
        }).unkind());
        all.add(choice("go", text("say.go"), null, true, () -> {
            m.peace(player, o, "left");
            return Answer.bye(any(who, "ok.go"));
        }));
        return Answer.ask(line, all);
    }

    /** The place that a player is at home in, more or less: where people think well of them, or the closest one that knows them. */
    @Nullable
    private static Realm from(ServerPlayer player) {
        Realm best = null;
        int most = 9;
        for (Realm r : Realms.of(player.level()).all()) {
            int regard = Realms.of(player.level()).standing(r, player).regard();
            if (regard > most) {
                most = regard;
                best = r;
            }
        }
        return best;
    }

    private static ItemStack food(ServerPlayer player) {
        ItemStack best = ItemStack.EMPTY;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.isEmpty() || !s.has(DataComponents.FOOD) || s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE) || s.is(Items.ROTTEN_FLESH) || s.is(Items.SPIDER_EYE) || s.is(Items.POISONOUS_POTATO) || s.is(Items.GOLDEN_CARROT) || s.has(DataComponents.CUSTOM_NAME)) continue;
            if (s.getCount() > best.getCount()) best = s;
        }
        return best;
    }

    // ---- "Your purse or your life!"

    private static Answer demand(Meetings m, ServerPlayer player, Wanderer who, Meetings.One o, Component line) {
        Party p = m.g().party;
        boolean rob = o.mood == Meetings.Mood.ROB;
        List<Choice> all = new ArrayList<>();
        int has = player.getInventory().countItem(Items.EMERALD), level = Stat.level(Hero.of(player)), price = Math.clamp(Math.max(3 + level / 8, has / 5), 3, 40);
        // a purse that is almost empty is still a purse
        int pays = Math.min(price, Math.max(1, has));
        all.add(choice("pay", rob ? text("say.pay") : text("say.fine"), emeralds(pays), player.isCreative() || has >= pays, () -> {
            if (!player.isCreative() && !dragonrealms.people.Wares.pay(player, pays)) return Answer.nothing();
            m.peace(player, o, "paid");
            for (Wanderer w : m.g().folk) w.begin(null);
            if (!rob && p.home != null) p.news.merge(player.getUUID(), 8, Integer::sum);
            p.first().pack.addItem(new ItemStack(Items.EMERALD, pays));
            return Answer.bye(any(who, rob ? "ok.pay" : "ok.fine"));
        }));
        int runes = pays * dragonrealms.people.Wares.RUNES;
        if (has < pays && !player.isCreative() && Hero.of(player).runes() >= runes) all.add(choice("runes", rob ? text("say.pay") : text("say.fine"), text("runes", runes), true, () -> {
            if (!Folks.payRunes(player, runes)) return Answer.nothing();
            m.peace(player, o, "paid");
            if (!rob && p.home != null) p.news.merge(player.getUUID(), 8, Integer::sum);
            return Answer.bye(any(who, rob ? "ok.pay" : "ok.fine"));
        }));
        ItemStack held = player.getMainHandItem();
        if (rob && has < pays && Worth.of(held) >= 2) all.add(choice("thing", text("say.thing", held.getHoverName()), null, true, () -> {
            ItemStack given = player.getMainHandItem();
            if (Worth.of(given) < 2) return Answer.nothing();
            p.load(given.copy());
            given.setCount(0);
            m.peace(player, o, "paid");
            return Answer.bye(any(who, "ok.pay"));
        }));
        if (rob && has == 0) {
            // whoever has nothing has nothing: some see it, some want to see it for themselves
            float empty = Math.clamp(0.4F + (Minds.is(who, Trait.KIND) ? 0.25F : 0) - (Minds.is(who, Trait.GREEDY) ? 0.15F : 0) + (Wit.persuade(player, who) - 0.4F) * 0.5F, 0.1F, 0.9F);
            all.add(choice("nothing", text("say.nothing"), Wit.odds(empty), true, () -> {
                if (Wit.roll(who, empty)) {
                    m.peace(player, o, "scared");
                    return Answer.bye(any(who, "ok.nothing"));
                }
                return new Answer(any(who, "no.nothing"), true, demand(m, player, who, o, line).ask().stream().filter(c -> !c.id().getPath().endsWith("nothing")).toList());
            }));
        }
        if (rob) {
            ItemStack food = food(player);
            if (food.getCount() >= 4) {
                float odds = Math.clamp(0.45F + (has < 3 ? 0.3F : 0) + (Minds.is(who, Trait.KIND) ? 0.2F : 0), 0.05F, 0.95F);
                all.add(choice("food", text("say.only.food"), Wit.odds(odds), true, () -> {
                    ItemStack given = food(player);
                    p.load(given.copyWithCount(Math.min(4, given.getCount())));
                    if (!player.isCreative()) given.shrink(Math.min(4, given.getCount()));
                    if (Wit.roll(who, odds)) {
                        m.peace(player, o, "paid");
                        return Answer.bye(any(who, "ok.only.food"));
                    }
                    return new Answer(any(who, "no.only.food"), true, demand(m, player, who, o, line).ask());
                }));
            }
        }
        float ratio = Math.clamp(Threat.side(player) / Threat.of(player, p), 0.4F, 1.6F), scare = Math.clamp((Wit.scare(player, who) + 0.12F) * ratio, 0.05F, 0.95F), bluff = Math.clamp(Wit.persuade(player, who) - 0.05F, 0.05F, 0.9F);
        if (!o.spared) all.add(choice("scare", rob ? text("say.scare.rob") : text("say.scare"), Wit.odds(scare), true, () -> {
            if (Wit.roll(who, scare)) {
                m.peace(player, o, "scared");
                return Answer.bye(any(who, rob ? "ok.scare.rob" : "ok.scare"));
            }
            m.warn(player, o);
            return Answer.bye(any(who, "no.scare.rob"));
        }).unkind());
        all.add(choice("bluff", rob ? text("say.bluff.rob") : text("say.sorry"), Wit.odds(bluff), true, () -> {
            if (Wit.roll(who, bluff)) {
                m.peace(player, o, rob ? "scared" : "greeted");
                return Answer.bye(any(who, rob ? "ok.bluff.rob" : "ok.sorry"));
            }
            if (rob) m.warn(player, o);
            else o.trust -= 5;
            return rob ? Answer.bye(any(who, "no.bluff.rob")) : new Answer(any(who, "no.sorry"), true, demand(m, player, who, o, line).ask().stream().filter(c -> !c.id().getPath().endsWith("bluff")).toList());
        }));
        all.add(choice("fight", text("say.fight"), null, true, () -> {
            m.warn(player, o);
            return Answer.bye(any(who, "ok.fight"));
        }).unkind());
        if (!rob || o.spared) all.add(choice("go", text("say.go.quick"), text("say.go.hint"), true, () -> {
            // walk away: they look on, and only go for whoever stays
            o.stage = Meetings.Stage.WARNED;
            o.since = m.now();
            o.patience = 260;
            return Answer.bye(any(who, "ok.go.quick"));
        }));
        return Answer.ask(line, all);
    }

    // ---- "Help us!"

    private static Answer plead(Meetings m, ServerPlayer player, Wanderer who, Plea plea) {
        Meetings.One o = m.one(player);
        List<Choice> all = new ArrayList<>();
        String whom = plea.whom == null || plea.whom.bond() == null ? "" : plea.whom.bond().shortName();
        if (plea.kind() == Plea.Kind.HURT) {
            ItemStack cure = Plea.remedy(player);
            all.add(choice("cure", cure.isEmpty() ? text("say.cure.none") : text("say.cure", cure.getHoverName()), cure.isEmpty() ? text("say.cure.hint") : null, !cure.isEmpty(), () -> {
                plea.cure(player);
                return Answer.bye(null);
            }));
        } else all.add(choice("help", text("say.help"), null, true, () -> {
            plea.helper = player.getUUID();
            o.stage = Meetings.Stage.KNOWN;
            return Answer.bye(any(who, "plea.yes"));
        }));
        all.add(choice("cannot", text("say.cannot"), null, true, () -> {
            o.stage = Meetings.Stage.KNOWN;
            return Answer.bye(any(who, "plea.no"));
        }));
        Component where = plea.whom != null && plea.kind() == Plea.Kind.LOST ? Folks.steps(who.position(), plea.whom.blockPosition()) : plea.beast != null ? Folks.steps(who.position(), plea.beast.blockPosition()) : Component.empty();
        return Answer.ask(any(who, "plea." + plea.kind().id() + ".ask", whom.isEmpty() && plea.beast != null ? plea.beast.getDisplayName() : whom, where), all);
    }

    // ---- when all is well

    private static List<Choice> page(ServerPlayer player, Wanderer who, Guide g, Topic topic) {
        List<Choice> all = new ArrayList<>();
        Party p = g.party;
        boolean fellow = p.fellow(player.getUUID()), cold = g.meetings.liking(player) <= -15;
        int own = Minds.own(player, who.soul());
        if (cold && topic != Topic.TALK) return all;
        switch (topic) {
            case TALK -> {
                all.add(choice("doing", text("ask.doing"), null, true, () -> Answer.say(Component.empty().append(any(who, "doing", purpose(p))).append(p.stage == Party.Stage.WORK && p.tally(Party.Tally.GOT) > 0 ? Component.empty().append(" ").append(text("doing.so_far", p.tally(Party.Tally.GOT))) : Component.empty()))).now(30));
                if (cold) return all;
                all.add(choice("news", text("ask.news"), null, true, () -> {
                    Component hint = who.getRandom().nextInt(4) == 0 ? null : Folks.around(player, who);
                    Minds.remember(player, who, Deed.TALKED);
                    return Answer.say(hint == null ? any(who, "news.none") : hint);
                }).now(34));
                all.add(choice("self", text("ask.self"), null, true, () -> {
                    Minds.remember(player, who, Deed.TALKED);
                    return Answer.say(about(player, who, p));
                }).now(18));
            }
            case WORK -> {
                if (Folks.trades(player, who)) all.add(choice("shop", Component.translatable("talk." + DragonRealms.ID + ".trade"), null, true, () -> {
                    Folks.shop(player, who);
                    return Answer.nothing();
                }).now(70));
            }
            case HELP -> {
                if (!fellow) return all;
                all.add(choice("now", RoamNet.Word.NOW.title(), null, true, () -> {
                    g.outing().word(player, RoamNet.Word.NOW, null);
                    return new Answer(null, false);
                }).now(72));
                all.add(choice("give", RoamNet.Word.GIVE.title(), RoamNet.Word.GIVE.hint(), p.goal == null && p.purpose.ordinal() <= Purpose.GATHER.ordinal(), () -> {
                    g.outing().word(player, RoamNet.Word.GIVE, null);
                    return new Answer(null, false);
                }).now(71));
            }
            case GIVE -> all.addAll(Friendship.gifts(player, who));
            case US -> {
                if (p.stage == Party.Stage.CAMP && !fellow) all.add(choice("fire", text("ask.fire"), text("ask.fire.hint"), true, () -> fire(player, who, p)).now(66));
                if (!fellow && !p.outlaw && p.stage != Party.Stage.BACK && !(p.goal != null && p.purpose == Purpose.WAR) && Fellows.of(player) == null) {
                    float odds = Math.clamp(0.4F + own * 0.012F + g.meetings.regard(player) * 0.006F + (Wit.persuade(player, who) - 0.4F) * 0.6F + (p.goal != null ? 0.15F : 0), 0.08F, 1);
                    boolean wander = p.goal == null && p.purpose == Purpose.WANDER;
                    all.add(choice("join", p.goal != null ? text("ask.escort", p.goal.name()) : wander ? text("ask.hunt") : text("ask.join"), odds >= 0.99F ? null : Wit.odds(odds), true, () -> {
                        if (!g.meetings.first(player, "join")) return Answer.say(any(who, "no.join.again"));
                        if (!Wit.roll(who, odds)) return Answer.say(any(who, "no.join"));
                        if (wander) hunts(player, g);
                        Fellows.join(player, g);
                        return Answer.bye(any(who, "ok.join", player.getGameProfile().name(), purpose(p)));
                    }).now(64));
                }
                // friends, and those who have been through something together
                if (own < 8 || p.goal != null) return all;
                boolean room = Band.room(player);
                int wage = wage(player, who);
                boolean dear = wage == 0;
                all.add(choice("recruit", dear ? text("ask.recruit") : text("ask.hire"), !room ? Component.translatable("bond.dragon_realms.full") : dear ? null : Component.translatable("bond.dragon_realms.hire.cost", wage), room && (dear || Law.affords(player, wage)), () -> {
                    if (!Band.room(player) || who.party == null || wage > 0 && !dragonrealms.people.Wares.pay(player, wage)) return Answer.nothing();
                    recruit(player, who, g, wage);
                    return new Answer(null, false);
                }).now(dear ? 60 : 25));
            }
            case MORE -> {
                if (fellow) all.add(choice("part", text("ask.part"), null, true, () -> {
                    g.outing().word(player, RoamNet.Word.LEAVE, null);
                    return new Answer(null, false);
                }).unkind());
            }
            default -> {
            }
        }
        return all;
    }

    /** Leaves the others and goes with the player. */
    static boolean recruit(ServerPlayer player, Wanderer who, Guide g, int wage) {
        Party p = g.party;
        var soul = who.bond();
        Folks.shut(who);
        who.begin(null);
        g.folk.remove(who);
        p.folk.remove(soul);
        if (!Band.adopt(player, who, wage > 0 ? 1 : 0, wage)) {
            g.folk.add(who);
            p.folk.add(soul);
            return false;
        }
        Parties.of(g.level).sort();
        g.replace();
        if (g.head != null) Said.tell(g.head, any(g.head, "goes", soul.shortName(), player.getGameProfile().name()));
        return true;
    }

    /** Something of themselves. */
    private static Component about(ServerPlayer player, Wanderer who, Party p) {
        var saga = Sagas.of(player.level().getServer()).of(who.soul(), who.guise());
        Component craft = saga.calling().title();
        return p.home == null ? any(who, "self", who.guise().name(), craft, saga.level()) : any(who, "self.place", who.guise().name(), p.home.name(), craft);
    }

    /** A plate and a place by the fire, once in a night. */
    private static Answer fire(ServerPlayer player, Wanderer who, Party p) {
        Guide g = who.guide();
        if (g == null || !g.meetings.first(player, "fire")) return Answer.say(any(who, "fire.again"));
        player.getFoodData().eat(8, 0.7F);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200));
        player.level().playSound(null, player, net.minecraft.sounds.SoundEvents.GENERIC_EAT.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1);
        for (Wanderer w : g.folk) Minds.like(player, w.soul(), 3, "fire");
        g.meetings.met(player, "friend", null);
        return Answer.say(any(who, "fire.ok", player.getGameProfile().name()));
    }
}
