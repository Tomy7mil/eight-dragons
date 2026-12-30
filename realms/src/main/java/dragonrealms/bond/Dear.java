package dragonrealms.bond;

import dragonrealms.people.Citizen;
import dragonrealms.people.Guise;
import dragonrealms.people.Minds;
import dragonrealms.people.Trait;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.BiConsumer;

/** What package date may know and do about the hearts of people. */
public final class Dear {
    /** What wins the heart of somebody. */
    public enum Way {
        WORDS, GIFTS, TIME, TOUCH, PLAY, DEEDS;

        public String id() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final int CONFESS = Courtship.CONFESS, PROPOSE = Courtship.PROPOSE, WAIT = Courtship.WAIT;

    private Dear() {
    }

    // ---- how people love

    private static final java.util.Map<Trait, Way[]> WAYS = java.util.Map.ofEntries(java.util.Map.entry(Trait.BRAVE, new Way[]{Way.DEEDS, Way.PLAY}), java.util.Map.entry(Trait.SHY, new Way[]{Way.TIME, Way.GIFTS}), java.util.Map.entry(Trait.GREEDY, new Way[]{Way.GIFTS}), java.util.Map.entry(Trait.KIND, new Way[]{Way.TIME, Way.TOUCH}),
            java.util.Map.entry(Trait.HONEST, new Way[]{Way.DEEDS, Way.TIME}), java.util.Map.entry(Trait.GOSSIP, new Way[]{Way.WORDS, Way.PLAY}), java.util.Map.entry(Trait.SUSPICIOUS, new Way[]{Way.DEEDS, Way.TIME}), java.util.Map.entry(Trait.CURIOUS, new Way[]{Way.TIME, Way.WORDS}),
            java.util.Map.entry(Trait.CHEERFUL, new Way[]{Way.PLAY, Way.TOUCH}), java.util.Map.entry(Trait.GRUMPY, new Way[]{Way.DEEDS, Way.GIFTS}), java.util.Map.entry(Trait.PIOUS, new Way[]{Way.TIME, Way.WORDS}), java.util.Map.entry(Trait.LAZY, new Way[]{Way.TOUCH, Way.TIME}));

    /** Two things that win this one more than all others: always the same ones. */
    public static List<Way> ways(Guise who) {
        int[] votes = new int[Way.values().length];
        for (Trait t : Trait.of(who)) {
            Way[] all = WAYS.get(t);
            for (int i = 0; i < all.length; i++) votes[all[i].ordinal()] += 20 - i * 6;
        }
        for (Way w : Way.values()) votes[w.ordinal()] += who.dice(400 + w.ordinal()) % 9;
        return java.util.Arrays.stream(Way.values()).sorted(java.util.Comparator.comparingInt(w -> -votes[w.ordinal()])).limit(2).toList();
    }

    /** What a gesture is worth to somebody. */
    static int worth(Soul soul, int points, Way way) {
        if (points <= 0) return points;
        int at = ways(soul.guise).indexOf(way);
        return Math.max(1, Math.round(points * (at == 0 ? 1.6F : at == 1 ? 1.3F : 0.8F)));
    }

    // ---- hearts

    public static Bonds bonds(ServerPlayer player) {
        return Bonds.of(player);
    }

    public static Tie tie(ServerPlayer player, long soul) {
        return Bonds.of(player).tie(player.getUUID(), soul);
    }

    public static Tie bind(ServerPlayer player, long soul) {
        return Bonds.of(player).bind(player.getUUID(), soul);
    }

    public static boolean free(ServerPlayer player, Citizen who) {
        return Courtship.free(player, who);
    }

    /** What stands between two, or null; "never" is not spoken of. */
    @Nullable
    public static String bar(ServerPlayer player, Citizen who) {
        return Courtship.bar(player, who);
    }

    public static int heart(ServerPlayer player, long soul) {
        return Courtship.heart(player, soul, tie(player, soul));
    }

    public static void warm(ServerPlayer player, Soul soul, int points, Way way) {
        Courtship.warm(player, soul, bind(player, soul.id), points, way);
    }

    public static void like(ServerPlayer player, long soul, int points, String why) {
        Friendship.like(player, soul, points, why);
    }

    public static int day(ServerPlayer player) {
        return Friendship.day(player);
    }

    /** Whether somebody who is not here may dream of that player: there has been something between them already, and nobody else stands in the way. */
    public static boolean dreams(ServerPlayer player, Soul soul) {
        Bonds bonds = Bonds.of(player);
        Tie tie = tie(player, soul.id);
        return tie.couple() || tie.love >= 12 && tie.stage == Tie.Stage.NONE && heart(player, soul.id) >= 18 && soul.grown() && soul.birth == null && !soul.forced && !tie.past.contains(Tie.FAMILY) && !bonds.related(player.getUUID(), soul.id)
                && !bonds.taken(player.getUUID()) && !bonds.loved(soul.id, player.getUUID()) && soul.guise.job() != dragonrealms.realm.Job.PRIEST;
    }

    /** Whether that has happened less than so many days ago. */
    public static boolean lately(Tie tie, String what, int day, int days) {
        return Courtship.today(tie, what, day, days);
    }

    public static void mark(Tie tie, String what, int day) {
        Courtship.mark(tie, what, day);
    }

    public static Component stage(Tie tie) {
        return Courtship.state(tie);
    }

    public static boolean music(ServerPlayer player) {
        return Courtship.music(player);
    }

    /** The heart is given: both are together from now on. */
    public static void together(ServerPlayer player, Citizen who) {
        Courtship.together(player, who);
    }

    /** The ring is on the finger. */
    public static void promised(ServerPlayer player, Citizen who) {
        Courtship.promised(player, who);
    }

    /** A walk without a goal: they come along for some minutes. */
    public static boolean walk(ServerPlayer player, Citizen who) {
        Tie tie = bind(player, Bonds.of(player).meet(who).id);
        mark(tie, "walk", day(player));
        return Band.outing(player, who, 3600);
    }

    /** Who else has to hear of it when a player goes out with this one. */
    public static List<Soul> others(ServerPlayer player, long but) {
        List<Soul> all = new java.util.ArrayList<>();
        Bonds.of(player).ties(player.getUUID()).forEach((id, tie) -> {
            if (id != but && tie.couple() && Bonds.of(player).soul(id) instanceof Soul s && s.life != Soul.Life.DEAD) all.add(s);
        });
        return all;
    }

    /** Whoever has been told to wait comes along again. */
    public static void follow(ServerPlayer player, Soul soul) {
        if (soul.order != Soul.Order.FOLLOW && Band.commands(player, soul)) Band.order(player, soul, Soul.Order.FOLLOW, null);
    }

    // ---- tastes

    public static Set<String> loved(Guise who) {
        return Tastes.loved(who);
    }

    public static Set<String> hated(Guise who) {
        return Tastes.hated(who);
    }

    public static boolean loves(Guise who, ItemStack stack) {
        return Tastes.of(who, stack) == Tastes.Verdict.LOVES;
    }

    public static boolean hates(Guise who, ItemStack stack) {
        return Tastes.of(who, stack) == Tastes.Verdict.HATES;
    }

    // ---- words

    public static void tell(ServerPlayer player, Component line) {
        Band.tell(player, line);
    }

    public static void ask(ServerPlayer to, String what, Component line, BiConsumer<ServerPlayer, Boolean> answer) {
        Vows.ask(to, what, line, answer);
    }

    public static void letter(ServerPlayer player, Soul soul, Component page) {
        Friendship.letter(player, soul, page);
    }

    public static ItemStack present(Citizen who, Random dice) {
        return Friendship.present(who, dice);
    }

    public static ItemStack present(Soul soul, Random dice) {
        return Friendship.present(soul.guise.job(), dice);
    }

    public static void award(ServerPlayer player, String name) {
        Wedding.award(player, name);
    }

    // ---- homes

    @Nullable
    public static GlobalPos hearth(ServerPlayer player) {
        return Bonds.of(player).hearth(player.getUUID());
    }

    /** The children and the others who live in the house of a player. */
    public static List<Soul> household(ServerPlayer player) {
        return Bonds.of(player).household(player.getUUID());
    }

    /** Whether this one can be asked out by that player now: at their old place, with nobody, or at the side or in the house of this very player. */
    public static boolean near(ServerPlayer player, Soul soul) {
        return soul.life == Soul.Life.SPOT || (soul.life == Soul.Life.BAND || soul.life == Soul.Life.HOME) && Band.commands(player, soul) && soul.down == 0 && soul.hurt == 0;
    }

    @Nullable
    static ServerLevel level(ServerPlayer player, @Nullable GlobalPos at) {
        return at == null ? null : player.level().getServer().getLevel(at.dimension());
    }
}
