package dragonrealms.bond;

import dragonheroes.Chimes;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Said;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Two who love each other and would like to be one more: what is still missing is said, and the other one lends a hand. Then an evening that ends when the candle goes out,
 * some days of waiting with their whims, and the day on which one had better be at home.
 */
final class Family {
    /** how much love it takes for those who have not promised each other anything yet */
    static final int LOVE = 50;
    /** in {@link Tie#past}: evenings without news, hands that were lent, whims that were answered */
    private static final String TRIES = "hoped:", HELPED = "cradled", SPOILT = "spoilt:", CRAVED = "craved", NIGHT = "night:", DUE = "due:";
    private static final Item[] WHIMS = {Items.PUMPKIN_PIE, Items.SWEET_BERRIES, Items.HONEY_BOTTLE, Items.COOKIE, Items.MELON_SLICE, Items.COOKED_COD, Items.GOLDEN_CARROT, Items.CAKE, Items.APPLE, Items.BAKED_POTATO};
    private static final int NEAR = 18;

    private Family() {
    }

    // ---- what is missing

    private static boolean close(Tie tie) {
        return tie.married() || tie.stage == Tie.Stage.ENGAGED || tie.couple() && tie.love >= LOVE;
    }

    static boolean home(ServerPlayer player, double range) {
        GlobalPos home = Bonds.of(player).hearth(player.getUUID());
        return home != null && home.dimension().equals(player.level().dimension()) && home.pos().closerToCenterThan(player.position(), range);
    }

    private static boolean dark(ServerPlayer player) {
        // the clock of the world, also for those who live where it never gets dark
        int hour = (int) Math.floorMod(clock(player), 24000L);
        return hour >= 11500 && hour < 23400;
    }

    private static long clock(ServerPlayer player) {
        return player.level().getServer().overworld().getDefaultClockTime();
    }

    /** One number for each night, from noon to noon: whoever sleeps has a new one before a day of play is over. */
    private static String tonight(ServerPlayer player) {
        return NIGHT + Math.floorDiv(clock(player) - 6000, 24000L);
    }

    private static MutableComponent text(String key, Object... with) {
        return Words.text("baby." + key, with);
    }

    /** On the page of the heart. */
    static List<Choice> options(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Tie tie = bonds.tie(player.getUUID(), who.soul());
        if (!tie.couple() || !BondConfig.CHILDREN.get() || who.guise().age() != dragonrealms.people.Age.ADULT) return List.of();
        if (Nursery.expecting(tie) >= 0) return List.of(Words.choice("baby", text("ours"), left(player, who.soul(), tie) == 0 ? text("ours.ready") : text("ours.hint", left(player, who.soul(), tie)), true, () -> ours(player, who)));
        Component missing = !close(tie) ? text("love", tie.love * 100 / LOVE) : Nursery.missing(player, true);
        Component hint = missing != null ? missing : !home(player, NEAR) || !dark(player) ? text("tonight") : null;
        return List.of(Words.choice("baby", text("ask"), hint, tie.quarrel <= Friendship.day(player), () -> ask(player, who)));
    }

    private static Answer ask(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Tie tie = bonds.tie(player.getUUID(), who.soul());
        if (!close(tie)) return Answer.say(Words.pick(who, "baby.early"));
        Component missing = Nursery.missing(player, true);
        if (missing != null) {
            // somebody who wants it too does not only say what is missing
            boolean cradle = bonds.hearth(player.getUUID()) != null, many = missing.equals(text("many"));
            if (many) return Answer.say(Words.pick(who, "baby.full"));
            Component line = Component.empty().append(Words.pick(who, "baby.sure")).append("\n").append(text(cradle ? "need.cradle" : "need.home").withColor(0xFFE08A));
            if (tie.past.contains(HELPED)) return Answer.say(line);
            return Answer.ask(line, List.of(Words.choice("baby/help", text("help"), text("help.hint"), true, () -> {
                bonds.bind(player.getUUID(), who.soul()).past.add(HELPED);
                bonds.setDirty();
                if (!cradle && player.getInventory().countItem(BondContent.HEARTH_ITEM.get()) == 0) Folks.give(player, new ItemStack(BondContent.HEARTH_ITEM.get()));
                if (player.getInventory().countItem(BondContent.CRADLE_ITEM.get()) == 0) Folks.give(player, new ItemStack(BondContent.CRADLE_ITEM.get()));
                return Answer.say(Words.pick(who, "baby.helped"));
            }), Words.choice("baby/no", text("no"), null, true, () -> Answer.say(Words.pick(who, "baby.fine")))));
        }
        if (!home(player, NEAR)) return Answer.say(Words.pick(who, "baby.athome"));
        if (!dark(player)) return Answer.say(Words.pick(who, "baby.later"));
        if (tie.past.contains(tonight(player))) return Answer.say(Words.pick(who, "baby.tomorrow"));
        return Answer.ask(Words.pick(who, "baby.sure"), List.of(Words.choice("baby/yes", text("yes"), null, true, () -> night(player, who)), Words.choice("baby/no", text("no"), null, true, () -> Answer.say(Words.pick(who, "baby.fine")))));
    }

    // ---- the evening

    private static int count(Tie tie, String what) {
        for (String s : tie.past) if (s.startsWith(what)) return Integer.parseInt(s.substring(what.length()));
        return 0;
    }

    private static void count(Tie tie, String what, int n) {
        tie.past.removeIf(s -> s.startsWith(what));
        if (n > 0) tie.past.add(what + n);
    }

    /** An embrace, the candle, and the door is closed. In the morning one knows, or not yet: the third time it is certain. */
    private static Answer night(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Soul soul = bonds.meet(who);
        Tie tie = bonds.bind(player.getUUID(), soul.id);
        int tries = count(tie, TRIES);
        boolean news = tries >= 2 || player.getRandom().nextFloat() < 0.6F;
        tie.past.removeIf(s -> s.startsWith(NIGHT));
        tie.past.add(tonight(player));
        return dragonrealms.date.Moment.night(player, who, news, () -> {
            Tie now = bonds.bind(player.getUUID(), soul.id);
            Dear.warm(player, soul, 6, Dear.Way.TIME);
            if (news) begin(player, now, soul);
            else count(now, TRIES, tries + 1);
            bonds.setDirty();
        });
    }

    static void begin(ServerPlayer player, Tie tie, Soul soul) {
        count(tie, TRIES, 0);
        count(tie, SPOILT, 0);
        tie.past.add(Nursery.WISH + Friendship.day(player));
        soul.remember("baby");
        Chimes.tell(player, Chimes.BOND);
        dragonheroes.Chronicle.learn(player, "children");
        Band.tell(player, text("news", soul.title(), left(player, Friendship.day(player))));
    }

    // ---- the wait

    /** Minutes of play until the day. */
    private static int left(ServerPlayer player, int since) {
        long ticks = (since + Nursery.waits()) * 24000L - player.level().getServer().overworld().getGameTime();
        return (int) Math.max(1, Math.ceilDiv(ticks, 1200L));
    }

    private static Item whim(Tie tie, long soul, int day) {
        return WHIMS[Math.floorMod((int) (soul * 31 + day * 7L), WHIMS.length)];
    }

    /** Whether somebody carries a child: they do not fight, and nobody is after them. */
    static boolean expects(@Nullable Soul soul, net.minecraft.server.MinecraftServer server) {
        return soul != null && soul.owner != null && soul.guise.woman() && Nursery.expecting(Bonds.of(server).tie(soul.owner, soul.id)) >= 0;
    }

    private static Answer ours(ServerPlayer player, Citizen who) {
        Bonds bonds = Bonds.of(player);
        Tie tie = bonds.tie(player.getUUID(), who.soul());
        int day = Friendship.day(player);
        boolean she = who.woman(), craved = Courtship.today(tie, CRAVED, day, 1);
        Item whim = whim(tie, who.soul(), day);
        List<Choice> all = new ArrayList<>();
        all.add(Words.choice("baby/how", text("how"), null, true, () -> Answer.say(Words.pick(who, she ? "baby.how.she" : "baby.how.he"))));
        boolean has = player.getInventory().countItem(whim) > 0;
        if (!craved) all.add(Words.choice("baby/whim", text("whim", new ItemStack(whim).getHoverName()), has ? null : text("whim.need"), has, () -> {
            player.getInventory().clearOrCountMatchingItems(s -> s.is(whim), false, 1, player.inventoryMenu.getCraftSlots());
            Tie now = bonds.bind(player.getUUID(), who.soul());
            Courtship.mark(now, CRAVED, day);
            count(now, SPOILT, count(now, SPOILT) + 1);
            Dear.warm(player, bonds.meet(who), 6, Dear.Way.GIFTS);
            return Answer.say(Words.pick(who, "baby.whim.thanks"));
        }));
        all.add(Words.choice("baby/kick", text(she ? "kick" : "crib"), null, true, () -> {
            Dear.warm(player, bonds.meet(who), 1, Dear.Way.TOUCH);
            return Answer.say(Words.pick(who, she ? "baby.kick.she" : "baby.kick.he"));
        }));
        return Answer.ask(craved ? Words.pick(who, "baby.soon") : Component.empty().append(Words.pick(who, "baby.craves")).append("\n").append(text("craves.what", new ItemStack(whim).getHoverName()).withColor(0xFFE08A)), all);
    }

    /** How glad a child comes into the world: the better one has looked after its parent. */
    static int joy(Tie tie) {
        return Math.min(95, 60 + 12 * count(tie, SPOILT));
    }

    static void born(Tie tie) {
        tie.past.removeIf(s -> s.startsWith(Nursery.WISH) || s.startsWith(SPOILT) || s.startsWith(DUE) || s.startsWith(TRIES));
    }

    /** A new day of waiting: a word from the other one, and one when it is over. Nothing happens by itself then, see {@link Nest}. */
    static void day(ServerPlayer player, long id, Tie tie, Soul soul) {
        int day = Friendship.day(player);
        if (left(player, id, tie) > 0) {
            Band.tell(player, text("day." + Math.floorMod(day, 3), soul.title(), new ItemStack(whim(tie, soul.id, day)).getHoverName()));
            return;
        }
        if (count(tie, DUE) > 0) return;
        count(tie, DUE, day + 1);
        Bonds.of(player).setDirty();
        Band.tell(player, text("ready", soul.title()));
        Chimes.tell(player, Chimes.BOND);
    }

    /** Minutes until it may be born, or 0. */
    static int left(ServerPlayer player, long id, Tie tie) {
        return Math.max(0, (int) Math.ceilDiv((Nursery.expecting(tie) + Nursery.waits()) * 24000L - player.level().getServer().overworld().getGameTime(), 1200L));
    }

    /** After some days together the other one says it aloud, once, so that nobody has to guess that it can be. */
    static void hint(ServerPlayer player, Tie tie, Soul soul, int day) {
        if (!BondConfig.CHILDREN.get() || !close(tie) || tie.past.contains("babyhint") || Nursery.expecting(tie) >= 0 || !(soul.body instanceof Companion body) || body.level() != player.level() || body.distanceToSqr(player) > 40 * 40 || day - tie.since < 1) return;
        tie.past.add("babyhint");
        Said.tell(body, Said.pick("bond.dragon_realms.baby.hint", body.getRandom()));
        Band.tell(player, text("hint.how", soul.title()));
    }
}
