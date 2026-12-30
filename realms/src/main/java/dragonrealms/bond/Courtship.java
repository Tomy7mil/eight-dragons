package dragonrealms.bond;

import dragonheroes.Chimes;
import dragonrealms.people.Act;
import dragonrealms.people.Age;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Minds;
import dragonrealms.people.Said;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.people.Trait;
import dragonrealms.people.Wares;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Love between grown people who are free: words, flowers, walks, a dinner, a dance, and one day a question. Slow, and never sure. */
public final class Courtship {
    static final int CONFESS = 35, PROPOSE = 70, WAIT = 2;

    private Courtship() {
    }

    /** Whether there may ever be anything between these two. */
    static boolean free(ServerPlayer player, Citizen who) {
        return who.guise().age() == Age.ADULT && bar(player, who) == null;
    }

    /**
     * What stands between two grown people, as {@code love.bar.<it>}, or null: nothing. What is not for anybody to wish for, such as family or somebody who is not
     * free to say no, is "never" and is not even spoken of.
     */
    @org.jspecify.annotations.Nullable
    static String bar(ServerPlayer player, Citizen who) {
        if (who.guise().age() != Age.ADULT) return "never";
        Bonds bonds = Bonds.of(player);
        long id = who.soul();
        // whoever was a child in this world is family, for everybody and for ever
        if (id == 0 || bonds.related(player.getUUID(), id)) return "never";
        Soul soul = bonds.soul(id);
        if (soul != null && soul.forced) return "never";
        Tie tie = bonds.tie(player.getUUID(), id);
        if (tie.past.contains(Tie.FAMILY)) return "never";
        if (tie.couple()) return null;
        if (who.job() == Job.PRIEST) return "vows";
        if (Minds.spouse(who) != 0) return "married";
        if (tie.stage == Tie.Stage.PARTED && Friendship.day(player) - tie.since < 4) return "time";
        // somebody of another player, or a player who has somebody already
        if (bonds.loved(id, player.getUUID())) return "other";
        return bonds.taken(player.getUUID()) ? "taken" : null;
    }

    /** The heart of somebody: what has been between two, and a good part of a great friendship. With five hearts it is enough to say it. */
    static int heart(ServerPlayer player, Citizen who, Tie tie) {
        return heart(player, who.soul(), tie);
    }

    static int heart(ServerPlayer player, long soul, Tie tie) {
        return Math.min(100, tie.love + Math.max(0, Minds.own(player, soul) - 40) * 3 / 5);
    }

    private static int liking(ServerPlayer player, Citizen who) {
        return Minds.own(player, who.soul());
    }

    static boolean today(Tie tie, String what, int day, int days) {
        for (String s : tie.past) if (s.startsWith(what + ":") && day - Integer.parseInt(s.substring(what.length() + 1)) < days) return true;
        return false;
    }

    static void mark(Tie tie, String what, int day) {
        tie.past.removeIf(s -> s.startsWith(what + ":"));
        tie.past.add(what + ":" + day);
    }

    /** A bit closer, or not. */
    static void warm(ServerPlayer player, Soul soul, Tie tie, int points) {
        tie.love = Math.clamp(tie.love + points, 0, 100);
        Bonds.of(player).setDirty();
        if (points > 0 && soul.body instanceof Companion body && body.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.HEART, body.getX(), body.getY(1.1), body.getZ(), 2 + points / 5, 0.3, 0.2, 0.3, 0);
    }

    /** The same, for a gesture that means more to some than to others. */
    static void warm(ServerPlayer player, Soul soul, Tie tie, int points, Dear.Way way) {
        warm(player, soul, tie, Dear.worth(soul, points, way));
    }

    // ---- what can be done

    /** A flower in the hand of somebody who may mean something by it. */
    static List<Choice> flowers(ServerPlayer player, Citizen who) {
        ItemStack held = player.getMainHandItem();
        if (!held.is(BlockItemTags.FLOWERS.item()) && !held.is(BondContent.BOUQUET.get())) return List.of();
        Tie tie = Bonds.of(player).tie(player.getUUID(), who.soul());
        int day = Friendship.day(player);
        boolean again = today(tie, "flower", day, 1);
        return tie.quarrel > day ? List.of() : List.of(Words.choice("flower", Words.text("love.flower"), again ? Words.text("love.flower.done") : held.getHoverName(), !again, () -> flower(player, who)).icon(held.copyWithCount(1)).now(68));
    }

    static List<Choice> options(ServerPlayer player, Citizen who) {
        List<Choice> all = new ArrayList<>();
        if (!free(player, who)) return all;
        Bonds bonds = Bonds.of(player);
        Tie tie = bonds.tie(player.getUUID(), who.soul());
        int day = Friendship.day(player), like = liking(player, who);
        boolean angry = tie.quarrel > day, couple = tie.couple();
        if (angry) {
            all.add(Words.choice("sorry", Words.text("love.sorry"), Words.text("love.sorry.hint"), true, () -> sorry(player, who)).now(90));
            return all;
        }
        all.addAll(Family.options(player, who).stream().filter(c -> Nursery.expecting(tie) >= 0).map(c -> c.now(60)).toList());
        all.add(dragonrealms.date.Invites.door(player, who, true));
        if (couple) {
            all.add(Words.choice("hug", Words.text("love.hug"), null, true, () -> dragonrealms.date.Moment.begin(player, who, dragonrealms.date.Moment.Kind.HUG)).now(44));
            all.add(Words.choice("kiss", Words.text("love.kiss"), null, true, () -> dragonrealms.date.Moment.begin(player, who, dragonrealms.date.Moment.Kind.KISS)).now(45));
        }
        all.add(Words.choice("compliment", Words.text(couple ? "love.sweet" : "love.compliment"), today(tie, "word", day, 1) ? Words.text("love.compliment.done") : null, !today(tie, "word", day, 1), () -> compliment(player, who)));
        if (couple && who instanceof Companion mate && mate.bond().life == Soul.Life.BAND) all.add(Words.choice("hand", Words.text(dragonrealms.date.Hands.on(player, mate) ? "love.hand.off" : "love.hand"), null, true, () -> dragonrealms.date.Hands.toggle(player, mate)));
        all.add(Words.choice("us", Words.text("love.us"), Words.text("love.us.hint"), true, () -> Answer.say(dragonrealms.date.Story.words(player, who))));
        if (!couple) all.add(Words.choice("confess", Words.text("love.confess"), heart(player, who, tie) < CONFESS ? Words.text("love.confess.share", heart(player, who, tie) * 100 / CONFESS) : Words.text("love.confess.hint"), like >= 25, () -> confess(player, who)));
        if (Nursery.expecting(tie) < 0) all.addAll(Family.options(player, who));
        if (tie.stage == Tie.Stage.COURTING) {
            boolean ring = player.getInventory().countItem(BondContent.PROMISE.get()) > 0;
            all.add(Words.choice("propose", Words.text("love.propose"), Words.text(ring ? "love.propose.hint" : "love.propose.ring"), ring, () -> propose(player, who)));
        }
        return all;
    }

    private static Answer compliment(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.meet(who);
        Tie tie = bonds.bind(player.getUUID(), soul.id);
        mark(tie, "word", Friendship.day(player));
        float luck = 0.5F + liking(player, who) * 0.005F + tie.love * 0.003F + (Minds.is(who, Trait.SHY) ? -0.1F : 0) + (Minds.is(who, Trait.CHEERFUL) ? 0.1F : 0) - (Minds.is(who, Trait.GRUMPY) ? 0.12F : 0);
        if (tie.couple() || player.getRandom().nextFloat() < luck) {
            warm(player, soul, tie, 5, Dear.Way.WORDS);
            Friendship.like(player, soul.id, 2, "word");
            if (tie.married()) return Answer.say(Words.pick(who, "love.sweet.back"));
            return Answer.say(Words.pick(who, tie.couple() ? "love.sweet.back" : "love.compliment.good"));
        }
        warm(player, soul, tie, 1);
        return Answer.say(Words.pick(who, "love.compliment.bad"));
    }

    private static Answer flower(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.meet(who);
        Tie tie = bonds.bind(player.getUUID(), soul.id);
        ItemStack held = player.getMainHandItem();
        boolean bouquet = held.is(BondContent.BOUQUET.get());
        mark(tie, "flower", Friendship.day(player));
        if (!player.isCreative()) held.shrink(1);
        warm(player, soul, tie, bouquet ? 12 : 6, Dear.Way.GIFTS);
        Friendship.like(player, soul.id, bouquet ? 6 : 3, "flower");
        return Answer.say(Words.pick(who, "love.flower.good"));
    }

    // ---- going out

    /** Back from a walk: the more they have seen together, the better it was. */
    static void walked(ServerPlayer player, Soul soul) {
        Tie tie = Bonds.of(player).bind(player.getUUID(), soul.id);
        int points = Math.clamp(Math.round(soul.walked / 22), 1, 12);
        warm(player, soul, tie, points, Dear.Way.TIME);
        Friendship.like(player, soul.id, Math.max(2, points / 2), "walk");
    }

    /** A jukebox that plays, or people who dance. */
    static boolean music(ServerPlayer player) {
        ServerLevel level = player.level();
        if (level.getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(14, 5, 14), c -> c.act() == Act.DANCE).size() >= 2) return true;
        for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-7, -2, -7), player.blockPosition().offset(7, 3, 7))) {
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof JukeboxBlock && state.getValue(JukeboxBlock.HAS_RECORD)) return true;
        }
        return false;
    }

    // ---- the questions

    private static Answer confess(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.meet(who);
        Tie tie = bonds.bind(player.getUUID(), soul.id);
        if (heart(player, who, tie) < CONFESS || liking(player, who) < 30) {
            int day = Friendship.day(player);
            if (!today(tie, "asked", day, 1)) tie.love = Math.max(0, tie.love - 4);
            mark(tie, "asked", day);
            return Answer.say(Words.pick(who, tie.love >= CONFESS / 2 ? "love.confess.almost" : "love.confess.no"));
        }
        return dragonrealms.date.Moment.begin(player, who, dragonrealms.date.Moment.Kind.CONFESS);
    }

    /** What follows from a yes. */
    static void together(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.meet(who);
        Tie tie = bonds.bind(player.getUUID(), soul.id);
        if (tie.couple()) return;
        jealous(player, soul.id);
        tie.stage = Tie.Stage.COURTING;
        tie.love = Math.max(tie.love, CONFESS);
        dragonheroes.Chronicle.learn(player, "love");
        tie.since = Friendship.day(player);
        warm(player, soul, tie, 8);
        soul.remember("love");
        Chimes.tell(player, Chimes.BOND);
    }

    private static Answer propose(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.meet(who);
        Tie tie = bonds.bind(player.getUUID(), soul.id);
        int day = Friendship.day(player);
        if (tie.love < PROPOSE || day - tie.since < WAIT) return Answer.say(Words.pick(who, "love.propose.soon"));
        return dragonrealms.date.Moment.begin(player, who, dragonrealms.date.Moment.Kind.PROPOSE);
    }

    /** They have said yes to the ring. */
    static void promised(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.meet(who);
        Tie tie = bonds.bind(player.getUUID(), soul.id);
        if (tie.stage != Tie.Stage.COURTING) return;
        if (!player.isCreative()) player.getInventory().clearOrCountMatchingItems(s -> s.is(BondContent.PROMISE.get()), false, 1, player.inventoryMenu.getCraftSlots());
        tie.stage = Tie.Stage.ENGAGED;
        tie.since = Friendship.day(player);
        warm(player, soul, tie, 10);
        soul.remember("ring");
        Chimes.tell(player, Chimes.BOND);
    }

    /** The others find out: a player who already has somebody and gives the heart to another one. */
    private static void jealous(ServerPlayer player, long now) {
        Bonds bonds = Bonds.of(player);
        for (Map.Entry<Long, Tie> e : List.copyOf(bonds.ties(player.getUUID()).entrySet())) {
            Tie tie = e.getValue();
            Soul other = bonds.soul(e.getKey());
            if (e.getKey() == now || !tie.couple() || other == null) continue;
            tie.stage = Tie.Stage.PARTED;
            tie.since = Friendship.day(player);
            tie.love = 0;
            Friendship.like(player, other.id, -30, "jealous");
            Band.tell(player, Words.text("news.jealous", other.title()));
        }
    }

    private static Answer sorry(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.meet(who);
        Tie tie = bonds.bind(player.getUUID(), soul.id);
        int day = Friendship.day(player);
        boolean gift = Tastes.of(soul.guise, player.getMainHandItem()) == Tastes.Verdict.LOVES || player.getMainHandItem().is(BondContent.BOUQUET.get());
        if (!gift && today(tie, "sorry", day, 1)) return Answer.say(Words.pick(who, "love.sorry.no"));
        mark(tie, "sorry", day);
        if (gift || player.getRandom().nextInt(3) > 0) {
            if (gift && !player.isCreative()) player.getMainHandItem().shrink(1);
            tie.quarrel = 0;
            warm(player, soul, tie, 6);
            return Answer.say(Words.pick(who, "love.sorry.yes"));
        }
        return Answer.say(Words.pick(who, "love.sorry.no"));
    }

    // ---- days that go by

    /** Once a day: who is left alone for long grows cold, and couples have words now and then. */
    static void day(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        int day = Friendship.day(player);
        for (Map.Entry<Long, Tie> e : bonds.ties(player.getUUID()).entrySet()) {
            Tie tie = e.getValue();
            Soul soul = bonds.soul(e.getKey());
            if (soul == null || !tie.couple()) continue;
            boolean together = soul.body != null && soul.body.entity().level() == player.level() && soul.body.entity().distanceToSqr(player) < 60 * 60;
            if (together) Family.hint(player, tie, soul, day);
            if (together) tie.seen = day;
            else if (day - tie.seen > 6 && !tie.married()) tie.love = Math.max(20, tie.love - 2);
            if (together && tie.quarrel <= day && player.getRandom().nextInt(tie.married() ? 40 : 60) == 0) {
                tie.quarrel = day + 2;
                Band.tell(player, Words.text("news.quarrel", soul.title()));
                if (soul.body instanceof Companion body) Said.tell(body, Said.pick("bond.dragon_realms.love.quarrel", body.getRandom()));
            }
        }
        bonds.setDirty();
    }

    static Component state(Tie tie) {
        return Words.text("stage." + tie.stage.name().toLowerCase(java.util.Locale.ROOT));
    }
}
