package dragonrealms.bond;

import dragonheroes.Chimes;
import dragonheroes.Content;
import dragonheroes.Hero;
import dragonheroes.Stat;
import dragonrealms.DragonRealms;
import dragonrealms.friends.Asks;
import dragonrealms.friends.Friends;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.people.Guise;
import dragonrealms.people.Minds;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;

/**
 * Players who are a family: sworn brothers and sisters, or partners after a small wedding. Both have said yes, and each can leave whenever they like without losing anything. What it is worth:
 * a home for all of them, a name and a crest, one heart more when they are close, no questions before a present or a bandage, and children who know both as their parents.
 */
public final class Kinship {
    /** the signs of a crest, and their colours */
    public static final String[] SIGNS = {"✦", "❖", "☀", "☾", "⚔", "♜", "♞", "⚓", "☘", "❀", "✿", "❄", "⚡", "♛", "✶", "⚒"};
    public static final int[] COLORS = {0xE8C878, 0xE06050, 0x6AA8E8, 0x7AC86A, 0xB088E0, 0xF0F0F0, 0xE8904A, 0x5AC8C0};
    public static final int NAME = 24;
    private static final int NEAR = 24;
    private static final AttributeModifier HEART = new AttributeModifier(DragonRealms.id("family_near"), 2, AttributeModifier.Operation.ADD_VALUE);

    private Kinship() {
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("friend.dragon_realms." + key, with);
    }

    public static boolean family(ServerPlayer one, ServerPlayer two) {
        return Bonds.of(one).family(one.getUUID(), two.getUUID());
    }

    /** What that one is to the player: partner, sibling, kin or nothing. */
    static String relation(Bonds bonds, UUID player, UUID other) {
        return other.equals(bonds.partner(player)) ? "partner" : bonds.siblings(player, other) ? "sibling" : bonds.kin(player, other) ? "kin" : "";
    }

    /** Who they are, in one line. */
    public static Component under(ServerPlayer player, ServerPlayer other) {
        Hero hero = Hero.of(other);
        Bonds bonds = Bonds.of(player);
        String relation = relation(bonds, player.getUUID(), other.getUUID());
        MutableComponent line = Component.empty();
        if (hero.born()) line.append(hero.look().race().title()).append(" · ").append(text("level", Stat.level(hero)));
        if (!relation.isEmpty()) line.append(hero.born() ? " · " : "").append(text("relation." + relation));
        Bonds.Crest crest = bonds.crest(other.getUUID());
        if (!crest.house().isEmpty()) line.append(" · ").append(sign(crest)).append(" " + crest.house());
        return line;
    }

    static MutableComponent sign(Bonds.Crest crest) {
        return Component.literal(SIGNS[Math.floorMod(crest.sign(), SIGNS.length)]).withColor(COLORS[Math.floorMod(crest.color(), COLORS.length)]);
    }

    // ---- becoming one

    /** Why somebody cannot take a player as their partner, said about oneself; or null. A person of a town has the older right. */
    @Nullable
    private static Component bound(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        UUID me = player.getUUID();
        if (bonds.partner(me) instanceof UUID other) return text("kin.partner.has", bonds.crest(other).called());
        for (var e : bonds.ties(me).entrySet()) if (e.getValue().couple() && bonds.soul(e.getKey()) instanceof Soul s && s.life != Soul.Life.DEAD) return text("kin.partner.npc", s.title());
        return null;
    }

    /** What stands between two who would like to be partners, or null. */
    @Nullable
    static Component bar(ServerPlayer player, ServerPlayer other) {
        Bonds bonds = Bonds.of(player);
        if (bonds.siblings(player.getUUID(), other.getUUID()) || bonds.kin(player.getUUID(), other.getUUID())) return text("kin.partner.family");
        Component mine = bound(player);
        if (mine != null) return mine;
        if (bound(other) != null) return text("kin.partner.other", other.getDisplayName());
        UUID a = bonds.promised(player.getUUID()), b = bonds.promised(other.getUUID());
        return a != null && !a.equals(other.getUUID()) ? text("kin.partner.has", bonds.crest(a).called()) : b != null && !b.equals(player.getUUID()) ? text("kin.partner.other", other.getDisplayName()) : null;
    }

    /** The page of the family in the window between two players. @param sure asks something back first */
    public static List<Choice> options(ServerPlayer player, ServerPlayer other) {
        Bonds bonds = Bonds.of(player);
        UUID me = player.getUUID(), you = other.getUUID();
        List<Choice> all = new ArrayList<>();
        if (bonds.family(me, you)) {
            boolean shut = bonds.crest(me).shut();
            all.add(Friends.choice("home", text(shut ? "kin.home.open" : "kin.home.shut"), text(shut ? "kin.home.is.shut" : "kin.home.is.open"), true, true, () -> {
                share(player, shut);
                return text(shut ? "kin.home.opened" : "kin.home.closed");
            }));
            return all;
        }
        all.add(Friends.ask(player, other, "sibling", text("kin.sibling"), null, Kinship::swear));
        if (you.equals(bonds.promised(me))) {
            all.add(Friends.choice("promised", text("kin.promised"), text("kin.promised.hint"), false, true, () -> null));
            return all;
        }
        Component bar = bar(player, other);
        if (bar == null && !player.isCreative() && player.getInventory().countItem(BondContent.PROMISE.get()) == 0) bar = text("kin.partner.ring");
        all.add(Friends.ask(player, other, "partner", text("kin.partner"), bar, Kinship::promise));
        return all;
    }

    /** What ends something between two players. */
    public static List<Choice> ends(ServerPlayer player, ServerPlayer other) {
        Bonds bonds = Bonds.of(player);
        UUID me = player.getUUID(), you = other.getUUID();
        if (bonds.family(me, you)) return List.of(new Choice(dragonrealms.DragonRealms.id("friend/leave"), text("kin.leave"), null, true, () -> Answer.ask(text("kin.leave.sure", other.getDisplayName()), List.of(Friends.choice("leave/yes", text("kin.leave.yes"), null, true, false, () -> {
            leave(player, you);
            return null;
        }).unkind(), Friends.choice("leave/no", text("kin.leave.no"), null, true, true, () -> null)))).unkind());
        if (!you.equals(bonds.promised(me))) return List.of();
        return List.of(Friends.choice("unpromise", text("kin.unpromise"), null, true, true, () -> {
            bonds.unpromise(me);
            other.sendOverlayMessage(text("kin.unpromised", player.getDisplayName()).withColor(0xE9D8B0));
            return text("kin.unpromise.done");
        }).unkind());
    }

    private static void swear(ServerPlayer one, ServerPlayer two) {
        Bonds bonds = Bonds.of(one);
        if (bonds.family(one.getUUID(), two.getUUID())) return;
        bonds.swear(one.getUUID(), two.getUUID(), Friendship.day(one));
        joined(one, two);
        for (ServerPlayer p : new ServerPlayer[]{one, two}) BondNet.scene(p, "kin", text("scene.sibling"), List.of(text("scene.sibling.0", (p == one ? two : one).getDisplayName()), text("scene.sibling.1")), -1);
    }

    /** With the ring in the hand, or out of the window. @return what the one who asks is told */
    static Component propose(ServerPlayer player, ServerPlayer other) {
        Component bar = bar(player, other);
        return bar != null ? bar : other.getUUID().equals(Bonds.of(player).promised(player.getUUID())) ? text("kin.promised.hint") : Asks.ask(player, other, "partner", false, Kinship::promise);
    }

    private static void promise(ServerPlayer one, ServerPlayer two) {
        if (bar(one, two) != null) return;
        if (!one.isCreative() && one.getInventory().clearOrCountMatchingItems(s -> s.is(BondContent.PROMISE.get()), false, 1, one.inventoryMenu.getCraftSlots()) == 0) return;
        Bonds.of(one).unpromise(one.getUUID());
        Bonds.of(one).unpromise(two.getUUID());
        Bonds.of(one).promise(one.getUUID(), two.getUUID(), Friendship.day(one));
        for (ServerPlayer p : new ServerPlayer[]{one, two}) {
            BondNet.scene(p, "kin", text("scene.promise"), List.of(text("scene.promise.0", (p == one ? two : one).getDisplayName()), text("scene.promise.1")), -1);
            Chimes.tell(p, Chimes.BOND);
        }
    }

    /** What is so from the first moment on, for both and for those who live with them. */
    static void joined(ServerPlayer one, ServerPlayer two) {
        Bonds bonds = Bonds.of(one);
        name(one);
        name(two);
        Bonds.Crest a = bonds.crest(one.getUUID()), b = bonds.crest(two.getUUID());
        // the name of the one that has one is for both
        if (a.house().isEmpty() != b.house().isEmpty()) {
            Bonds.Crest from = a.house().isEmpty() ? b : a, to = from == a ? b : a;
            bonds.crest(new Bonds.Crest(to.player(), to.called(), from.house(), from.sign(), from.color(), to.shut(), to.fallen()));
        }
        for (ServerPlayer p : new ServerPlayer[]{one, two}) {
            Chimes.tell(p, Chimes.BOND);
            dragonheroes.Chronicle.learn(p, "friends");
            ServerPlayer other = p == one ? two : one;
            for (List<Soul> those : List.of(bonds.band(p.getUUID()), bonds.household(p.getUUID()))) for (Soul s : those) if (!s.forced && Minds.own(other, s.id) < 40) Minds.like(other, s.id, 30, "family");
        }
    }

    // ---- leaving

    /** Whoever wants to go goes: the other one is told, both keep the house and the children. */
    static void leave(ServerPlayer player, UUID other) {
        Bonds bonds = Bonds.of(player);
        UUID me = player.getUUID();
        if (!bonds.family(me, other)) return;
        GlobalPos mine = bonds.hearth(me), theirs = bonds.hearth(other);
        if (other.equals(bonds.partner(me))) bonds.part(me);
        bonds.forswear(me, other);
        bonds.wishes.remove(me);
        bonds.wishes.remove(other);
        if (mine != null && bonds.hearth(me) == null) bonds.settle(me, mine);
        if (theirs != null && bonds.hearth(other) == null) bonds.settle(other, theirs);
        player.sendOverlayMessage(text("kin.left.you", bonds.crest(other).called()).withColor(0xE9D8B0));
        if (player.level().getServer().getPlayerList().getPlayer(other) instanceof ServerPlayer p) Band.tell(p, text("kin.left", player.getDisplayName()));
    }

    static void share(ServerPlayer player, boolean open) {
        Bonds.Crest c = Bonds.of(player).crest(player.getUUID());
        Bonds.of(player).crest(new Bonds.Crest(c.player(), c.called(), c.house(), c.sign(), c.color(), !open, c.fallen()));
    }

    /** One name and one crest for all of the family. */
    static void house(ServerPlayer player, String name, int sign, int color) {
        Bonds bonds = Bonds.of(player);
        String house = name.replaceAll("[^\\p{L}\\p{M}\\p{N} '\\-]", "").strip();
        if (house.length() > NAME) house = house.substring(0, NAME).strip();
        if (bonds.family(player.getUUID()).isEmpty() && bonds.household(player.getUUID()).isEmpty()) return;
        for (UUID one : bonds.clan(player.getUUID())) {
            Bonds.Crest c = bonds.crest(one);
            bonds.crest(new Bonds.Crest(one, c.called(), house, Math.floorMod(sign, SIGNS.length), Math.floorMod(color, COLORS.length), c.shut(), c.fallen()));
        }
    }

    // ---- days and dangers

    /** For when they are away. */
    static void name(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        Bonds.Crest c = bonds.crest(player.getUUID());
        String now = player.getGameProfile().name();
        // back among the living, as an heir or by other means
        boolean back = c.fallen() && player.isAlive() && !player.isSpectator();
        if (!c.called().equals(now) || back) bonds.crest(new Bonds.Crest(c.player(), now, c.house(), c.sign(), c.color(), c.shut(), c.fallen() && !back));
    }

    /** Dead for good in a hardcore world: they remain of the family, and the children live with the other one. */
    static void fell(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        UUID me = player.getUUID();
        name(player);
        Bonds.Crest c = bonds.crest(me);
        bonds.crest(new Bonds.Crest(me, c.called(), c.house(), c.sign(), c.color(), c.shut(), true));
        for (Soul soul : List.copyOf(bonds.souls())) {
            if (soul.birth == null || soul.life == Soul.Life.DEAD || !me.equals(soul.owner)) continue;
            for (UUID other : soul.birth.parents) if (!other.equals(me) && !bonds.crest(other).fallen()) {
                soul.owner = other;
                // whoever was on the road with the one who is gone goes home
                if (soul.life == Soul.Life.BAND) {
                    soul.life = Soul.Life.HOME;
                    soul.order = Soul.Order.FOLLOW;
                    soul.post = null;
                    if (soul.body != null) soul.body.entity().discard();
                }
                break;
            }
        }
        // the house does not stand empty because of it
        GlobalPos home = bonds.hearth(me);
        if (home != null) for (UUID other : bonds.family(me)) if (bonds.hearth(other) == null) bonds.settle(other, home);
        bonds.wishes.remove(me);
        bonds.sort();
    }

    /** Every two seconds: whether somebody of the family is close by. */
    static void tick(ServerPlayer player) {
        if (player.tickCount < 40) return;
        name(player);
        tell(player);
        Bonds bonds = Bonds.of(player);
        boolean near = false;
        if (player.isAlive() && !player.isSpectator()) for (UUID other : bonds.family(player.getUUID())) if (player.level().getPlayerByUUID(other) instanceof ServerPlayer p && p.isAlive() && !p.isSpectator() && p.distanceToSqr(player) < NEAR * NEAR) near = true;
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        boolean had = health.hasModifier(HEART.id());
        if (near && !had) health.addTransientModifier(HEART);
        else if (!near && had) {
            health.removeModifier(HEART.id());
            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        }
    }

    /** by player: what their own game knows of the family, so that it is only told when something is different */
    private static final Map<UUID, Integer> TOLD = new HashMap<>();

    private static void tell(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        java.util.Set<UUID> clan = bonds.clan(player.getUUID());
        Bonds.Crest c = bonds.crest(player.getUUID());
        int now = java.util.Objects.hash(clan, bonds.family(player.getUUID()), c.house(), c.sign(), c.color(), c.shut());
        if (clan.size() == 1 && !TOLD.containsKey(player.getUUID()) || TOLD.getOrDefault(player.getUUID(), 0) == now) return;
        TOLD.put(player.getUUID(), now);
        FamilyNet.show(player);
    }

    static void gone(ServerPlayer player) {
        TOLD.remove(player.getUUID());
    }

    static boolean near(ServerPlayer player) {
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        return health != null && health.hasModifier(HEART.id());
    }

    private static final Map<UUID, Integer> WARM = new HashMap<>(), GLAD = new HashMap<>();

    static void clear() {
        WARM.clear();
        TOLD.clear();
        GLAD.clear();
    }

    /** Some time in good company, at a table or in the open: once a day one is rested afterwards. */
    public static void together(ServerPlayer player) {
        int day = Friendship.day(player);
        if (GLAD.getOrDefault(player.getUUID(), -1) == day) return;
        GLAD.put(player.getUUID(), day);
        MobEffectInstance now = player.getEffect(Content.RESTED);
        if (now == null || now.getAmplifier() == 0 && now.getDuration() < 12000) player.addEffect(new MobEffectInstance(Content.RESTED, 12000, 0, true, false, true));
    }

    /** An embrace, a dance: it does one good, now and then. */
    public static void together(ServerPlayer player, int much) {
        int now = player.level().getServer().getTickCount();
        if (now - WARM.getOrDefault(player.getUUID(), -10000) < 2400) return;
        WARM.put(player.getUUID(), now);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80 * much, 0, true, false, true));
    }

    // ---- wishes at a cradle

    /** those who have been told that it may be, until the next start */
    private static final Set<UUID> READY = new HashSet<>();

    /** Both have asked for it at a cradle: from the morning after on it may be, and the baskets of both say so. */
    static void morning(MinecraftServer server) {
        Bonds bonds = Bonds.of(server);
        for (Bonds.Wish one : List.copyOf(bonds.wishes.values())) if (bonds.partner(one.player()) == null) {
            bonds.wishes.remove(one.player());
            bonds.setDirty();
        } else if (server.getPlayerList().getPlayer(one.player()) instanceof ServerPlayer p && left(p) == 0 && READY.add(one.player())) {
            Band.tell(p, Words.text("baby.ready.us"));
            Chimes.tell(p, Chimes.BOND);
        }
    }

    /** Minutes until the child that two players have asked for may be there, or -1 if they have not both asked. */
    static int left(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        Bonds.Wish one = bonds.wishes.get(player.getUUID());
        UUID mate = one == null ? null : bonds.partner(player.getUUID());
        Bonds.Wish two = mate == null ? null : bonds.wishes.get(mate);
        return two == null ? -1 : (int) Math.max(0, Math.ceilDiv(dawn(Math.max(one.at(), two.at())) - player.level().getServer().overworld().getDefaultClockTime(), 1200L));
    }

    /** One of the two has opened the basket. */
    static void born(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        UUID mate = bonds.partner(player.getUUID());
        if (mate == null || left(player) != 0) return;
        Bonds.Wish one = bonds.wishes.remove(player.getUUID()), two = bonds.wishes.remove(mate);
        bonds.setDirty();
        READY.remove(player.getUUID());
        READY.remove(mate);
        Nursery.found(player, one, two);
    }

    /** The next sunrise. */
    static long dawn(long clock) {
        return (Math.floorDiv(clock, 24000L) + 1) * 24000L;
    }

    static Bonds.Wish wish(ServerPlayer player) {
        Guise g = Nursery.seen(player, player.getUUID().hashCode() % 2 == 0);
        return new Bonds.Wish(player.getUUID(), g.pack(), g.seed(), player.level().getServer().overworld().getDefaultClockTime());
    }

}
