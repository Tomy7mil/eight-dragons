package dragonrealms.bond;

import dragonrealms.DragonRealms;
import dragonrealms.people.Citizen;
import dragonrealms.people.Minds;
import dragonrealms.people.Said;
import dragonrealms.people.Talk;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.people.Topic;
import dragonrealms.people.Wares;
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
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** What one can say to friends and companions. */
final class Words {
    private static final String LOVE = "love";
    /** the same ones as on the wheel, in the same order */
    private static final java.util.Map<Orders, net.minecraft.world.item.Item> ORDERS = new java.util.LinkedHashMap<>();

    static {
        ORDERS.put(Orders.FOLLOW, Items.LEATHER_BOOTS);
        ORDERS.put(Orders.WAIT, Items.CLOCK);
        ORDERS.put(Orders.GUARD, Items.SHIELD);
        ORDERS.put(Orders.WOOD, Items.IRON_AXE);
        ORDERS.put(Orders.MINE, Items.IRON_PICKAXE);
        ORDERS.put(Orders.HOUSE, net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("red_bed")));
    }

    private Words() {
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("bond.dragon_realms." + key, with);
    }

    static Choice choice(String id, Component label, @Nullable Component hint, boolean open, Supplier<Answer> action) {
        return new Choice(DragonRealms.id("bond/" + id), label, hint, open, action);
    }

    static Component pick(Citizen who, String key) {
        return Said.pick("bond.dragon_realms." + key, who.getRandom());
    }

    /** Grown people who are free to have friends. */
    private static boolean folk(Citizen who) {
        return !who.bonded() && who.guise().age() == dragonrealms.people.Age.ADULT && !who.outlaw() && !who.isCaptive() && !who.role().equals("ward");
    }

    static void register() {
        Talk.opener(1, (player, who) -> !(who instanceof Companion c) || c.bond() == null ? null : Answer.say(hello(player, c)));
        Talk.home(LOVE, Topic.US);
        Talk.options(LOVE, 10, Courtship::options);
        Talk.options(Topic.TALK, 40, (player, who) -> !folk(who) || Friendship.level(player, who.soul()).ordinal() < Friendship.Level.FRIEND.ordinal() ? List.of() : List.of(choice("secret", text("secret"), null, true, () -> Friendship.secret(player, who))));
        Talk.options(Topic.GIVE, 10, (player, who) -> folk(who) ? Friendship.gifts(player, who) : List.of());
        Talk.options(Topic.US, 10, (player, who) -> folk(who) ? together(player, who) : List.of());
        Talk.options(Topic.US, 50, (player, who) -> folk(who) ? strangers(player, who) : List.of());
        for (Topic topic : Topic.values()) Talk.options(Talk.MATE, topic, 10, (player, who) -> who instanceof Companion c && c.bond() != null ? mates(player, c, topic) : List.of());
        dragonrealms.people.Thieves.service = Bonds::serve;
        Talk.options(Topic.WORK, 10, Wedding::weddings);
        Talk.options(Topic.MORE, 10, Wedding::parts);
        dragonrealms.date.Invites.register();
        Talk.options(Topic.WORK, 60, Nursery::adoption);
    }

    // ---- those who are not of the band

    /** Emeralds for a day of somebody who fights for money. */
    static int wage(ServerPlayer player, Citizen who) {
        int level = Math.clamp(dragonheroes.Stat.level(dragonheroes.Hero.of(player)) / 2 + 2, 1, 25), like = Minds.liking(player, who);
        return Math.max(2, Math.round((4 + level * 0.35F) * (who.job().fights ? 1.4F : 1) * (1 - Math.clamp(like, 0, 80) * 0.006F)));
    }

    private static List<Choice> strangers(ServerPlayer player, Citizen who) {
        List<Choice> all = new ArrayList<>();
        if (!Willing.free(who) && who.job() != Job.LORD) return all;
        boolean room = Band.room(player);
        if (Willing.comes(player, who)) {
            all.add(come(player, who));
            return all;
        }
        if (who.job() == Job.LORD) {
            all.add(choice("come", text("willing.ask"), Component.translatable("talk.dragon_realms.walk.tied.lord"), false, Answer::nothing));
            return all;
        }
        // what is still missing, said clearly
        all.add(choice("come", text("willing.ask"), Willing.share(player, who), true, () -> Answer.say(Component.empty().append(pick(who, "willing.no")).append("\n").append(Component.empty().append(Willing.lacks(player, who)).withColor(0xFFE08A)))));
        int wage = wage(player, who);
        boolean able = Minds.liking(player, who) > -10 && who.job() != Job.PRIEST;
        all.add(choice("hire", text("hire"), !able ? text("hire.no") : room ? text("hire.cost", wage) : text("full"), room && able, () -> {
            if (!Band.room(player)) return Answer.say(pick(who, "full"));
            if (!Wares.pay(player, wage)) return Answer.say(text("hire.poor", wage));
            Band.join(player, who, 1, wage, false);
            return new Answer(null, false);
        }));
        return all;
    }

    private static Choice come(ServerPlayer player, Citizen who) {
        boolean room = Band.room(player);
        return choice("come", text("come"), room ? text("willing.yes") : text("full"), room, () -> {
            if (!Willing.join(player, who)) return Answer.say(pick(who, "full"));
            return new Answer(null, false);
        }).now(58);
    }

    /** What two do together, from an evening out to a kiss: the closer they are, the more there is. */
    private static List<Choice> together(ServerPlayer player, Citizen who) {
        List<Choice> all = new ArrayList<>();
        Tie tie = Bonds.of(player).tie(player.getUUID(), who.soul());
        boolean grown = who.guise().age() == dragonrealms.people.Age.ADULT;
        String bar = grown ? Courtship.bar(player, who) : "never";
        // those who belong together find it at once, the others behind a door
        if (tie.couple() && bar == null) all.addAll(Courtship.options(player, who));
        else if (grown && Minds.own(player, who.soul()) >= 14) all.add(dragonrealms.date.Invites.door(player, who, false));
        if (!who.bonded() && Friendship.level(player, who.soul()).ordinal() >= Friendship.Level.CLOSE.ordinal()) all.add(choice("rest", text("rest"), text("rest.hint"), true, () -> Friendship.rest(player, who)));
        if (grown && !tie.couple() && Minds.own(player, who.soul()) >= 12) {
            // said openly, or one would wait for it for ever
            if (bar != null && !bar.equals("never") && Friendship.level(player, who.soul()).ordinal() >= Friendship.Level.FRIEND.ordinal()) all.add(choice("love", text("love"), text("love.bar." + bar), false, Answer::nothing));
            if (bar == null) all.add(Talk.door(who, LOVE, text("love")));
        }
        return all;
    }

    // ---- those who are

    private static List<Choice> mates(ServerPlayer player, Companion who, Topic topic) {
        Soul soul = who.bond();
        boolean own = Band.commands(player, soul);
        return switch (topic) {
            case TALK -> List.of(choice("how", text("how"), null, true, () -> Answer.say(how(player, who))).now(28));
            case GIVE -> Friendship.gifts(player, who);
            case WORK -> own && soul.life == Soul.Life.BAND ? orders(player, who, soul) : own ? List.of(pack(player, who)) : List.of();
            case HELP -> own && soul.life == Soul.Life.BAND ? quest(player, who, soul) : List.of();
            case US -> {
                List<Choice> all = new ArrayList<>();
                if (own) all.addAll(home(player, who, soul));
                all.addAll(together(player, who));
                yield all;
            }
            case LEARN -> List.of();
            case MORE -> own ? ends(player, who, soul) : List.of();
        };
    }

    /** The six orders of the wheel for this one alone, what they carry, and where they could be sent. The client gives the orders itself, as the wheel does. */
    private static List<Choice> orders(ServerPlayer player, Companion who, Soul soul) {
        List<Choice> all = new ArrayList<>();
        boolean busy = who.chores.busy();
        ORDERS.forEach((what, icon) -> all.add(new Choice(DragonRealms.id("order/" + what.name().toLowerCase(java.util.Locale.ROOT)), what.title(), what.hint(), true, Answer::nothing).icon(icon).on(!busy && what.name().equals(soul.order.name())).board()));
        all.add(pack(player, who).board());
        // the smallest of a family stay at home
        if (who.guise().age() == dragonrealms.people.Age.ADULT) all.add(new Choice(DragonRealms.id("order/expedition"), text("expedition"), text("expedition.hint"), true, Answer::nothing).icon(Items.FILLED_MAP).board());
        return all;
    }

    private static Choice pack(ServerPlayer player, Companion who) {
        return choice("pack", text("pack"), text("pack.hint"), true, () -> {
            PackMenu.open(player, who);
            return new Answer(null, false);
        }).icon(Items.IRON_CHESTPLATE).now(70);
    }

    /** To live at home, or to come along again. */
    private static List<Choice> home(ServerPlayer player, Companion who, Soul soul) {
        if (soul.life == Soul.Life.HOME) return List.of(choice("go", text("home.go"), Band.room(player) ? null : text("full"), Band.room(player), () -> House.go(player, soul) ? Answer.bye(pick(who, "yes.follow")) : Answer.nothing()).now(80));
        boolean family = soul.birth != null || Bonds.of(player).tie(player.getUUID(), soul.id).married();
        // to the bed that the player has given them, or to the hearth of the family
        return soul.house == null && (!family || Bonds.of(player).hearth(player.getUUID()) == null) ? List.of() : List.of(choice("stay", text("home.stay"), null, true, () -> {
            if (soul.house != null) House.settle(player, soul);
            else House.stay(player, soul);
            return Answer.bye(pick(who, "yes.home"));
        }));
    }

    private static List<Choice> quest(ServerPlayer player, Companion who, Soul soul) {
        Quest quest = Quest.of(soul);
        if (soul.quest == 0 && !soul.forced && soul.wage == 0 && Minds.own(player, soul.id) >= 30) return List.of(choice("quest", text("quest"), null, true, () -> {
            soul.quest = 1;
            soul.progress = 0;
            Bonds.of(player).setDirty();
            return Answer.say(quest.story());
        }).now(90));
        if (soul.quest != 1) return List.of();
        boolean ready = quest.asks() && quest.ready(player);
        return List.of(choice("quest", ready ? text("quest.give") : text("quest.how"), quest.count(soul), true, () -> {
            if (!quest.asks() || !quest.ready(player)) return Answer.say(Component.empty().append(quest.story()).append(" ").append(quest.task(soul)));
            quest.take(player, who);
            return new Answer(null, false);
        }).now(ready ? 96 : 50));
    }

    /** To part, for the band or for good. */
    private static List<Choice> ends(ServerPlayer player, Companion who, Soul soul) {
        boolean child = soul.birth != null, family = child || Bonds.of(player).tie(player.getUUID(), soul.id).married();
        if (family) return child ? List.of() : List.of(part(player, who, soul));
        // a friend who only has a room here may go back to the old life as well
        if (soul.life != Soul.Life.BAND && soul.life != Soul.Life.HOME) return List.of();
        return List.of(choice("bye", text("dismiss"), soul.until > 0 && !soul.forced ? text("dismiss.paid") : null, true, () -> Answer.ask(pick(who, "dismiss.sure"), List.of(choice("bye/yes", text("dismiss.yes"), null, true, () -> {
            Band.leave((ServerLevel) who.level(), soul, "bye");
            return new Answer(null, false);
        }).unkind(), choice("bye/no", text("dismiss.no"), null, true, () -> Answer.say(pick(who, "dismiss.stays")))))).unkind());
    }

    /** The end of a marriage. */
    private static Choice part(ServerPlayer player, Companion who, Soul soul) {
        return choice("part", text("part"), null, true, () -> Answer.ask(pick(who, "part.sure"), List.of(choice("part/yes", text("part.yes"), null, true, () -> {
            Tie tie = Bonds.of(player).bind(player.getUUID(), soul.id);
            tie.stage = Tie.Stage.PARTED;
            tie.since = Friendship.day(player);
            tie.love = 0;
            Minds.like(player, soul.id, -40, "part");
            Band.leave((ServerLevel) who.level(), soul, "part.bye");
            return new Answer(null, false);
        }).unkind(), choice("part/no", text("part.no"), null, true, () -> Answer.say(pick(who, "part.stays")))))).unkind();
    }

    private static Component hello(ServerPlayer player, Companion who) {
        if (who.bond().forced) return pick(who, "hello.forced");
        UUID owner = who.bond().owner;
        Bonds bonds = Bonds.of(player);
        // the family of the one they go with
        if (owner != null && !owner.equals(player.getUUID()) && bonds.family(owner, player.getUUID())) return Said.pick("bond.dragon_realms.hello.kin", who.getRandom(), player.getDisplayName(), bonds.crest(owner).called());
        return pick(who, Minds.own(player, who.bond().id) >= 55 ? "hello.friend" : "hello");
    }

    private static Component how(ServerPlayer player, Companion who) {
        float share = who.getHealth() / who.getMaxHealth();
        if (share < 0.4F) return pick(who, "how.hurt");
        if (who.bond().forced) return pick(who, "how.forced");
        int like = Minds.own(player, who.bond().id);
        return pick(who, like >= 60 ? "how.love" : like >= 20 ? "how.good" : "how.new");
    }
}
