package dragonrealms.date;

import dragonrealms.bond.Bonds;
import dragonrealms.bond.Dear;
import dragonrealms.bond.Soul;
import dragonrealms.bond.Tie;
import dragonrealms.people.Citizen;
import dragonrealms.people.Minds;
import dragonrealms.people.Trait;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** How far two have come with each other, what is still missing for the next step, and what this one in particular would like. */
public final class Story {
    private Story() {
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("date.dragon_realms." + key, with);
    }

    /** What is missing for the next step, in a few words. */
    public static Component next(ServerPlayer player, Soul soul) {
        Tie tie = Dear.tie(player, soul.id);
        int day = Dear.day(player);
        if (tie.quarrel > day) return text("next.angry");
        return switch (tie.stage) {
            case NONE, PARTED -> {
                int heart = Dear.heart(player, soul.id);
                yield heart >= Dear.CONFESS && Minds.own(player, soul.id) >= 30 ? text("next.confess") : text("next.woo", Math.min(99, heart * 100 / Dear.CONFESS));
            }
            case COURTING -> tie.love < Dear.PROPOSE ? text("next.court", Math.min(99, tie.love * 100 / Dear.PROPOSE)) : day - tie.since < Dear.WAIT ? text("next.wait") : text("next.ring");
            case ENGAGED -> text("next.wed");
            case MARRIED -> left(tie, day) == 0 ? text("next.today") : text("next.married", left(tie, day));
        };
    }

    /** Days until the next one that a couple keeps, 0 for today. */
    static int left(Tie tie, int day) {
        int gone = day - tie.since;
        return gone <= 0 ? YEAR : Math.floorMod(-gone, YEAR);
    }

    /** so many days of the game are a round number for two */
    static final int YEAR = 12;

    /** Something that this one would like, out of what has not been done lately. */
    public static Component idea(ServerPlayer player, Soul soul) {
        Tie tie = Dear.tie(player, soul.id);
        int day = Dear.day(player);
        List<Component> all = new ArrayList<>();
        for (Dear.Way way : Dear.ways(soul.guise)) all.add(text("way." + way.id()));
        for (String s : tie.known) if (s.startsWith("+")) all.add(text("idea.gift", name(s.substring(1))));
        if (!Dear.lately(tie, "supper", day, 4)) all.add(text("idea.supper"));
        if (!Dear.lately(tie, "sky", day, 4)) all.add(text("idea.sky"));
        return all.get(Math.floorMod(Long.hashCode(soul.id) + day * 7 + player.tickCount / 200, all.size()));
    }

    static Component name(String id) {
        return BuiltInRegistries.ITEM.get(Identifier.parse(id)).map(h -> (Component) new ItemStack(h.value()).getHoverName().copy().withColor(0xE8C878)).orElse(Component.literal(id));
    }

    /** "What about us?", in their own words: where they are, what wins their heart, and what is missing. */
    public static Component words(ServerPlayer player, Citizen who) {
        Soul soul = Bonds.of(player).meet(who);
        Tie tie = Dear.tie(player, soul.id);
        int heart = tie.couple() ? tie.love : Dear.heart(player, soul.id);
        String step = tie.stage == Tie.Stage.NONE || tie.stage == Tie.Stage.PARTED ? heart < 8 ? "cold" : heart < 20 ? "warm" : heart < Dear.CONFESS ? "near" : "ready" : tie.stage.name().toLowerCase(java.util.Locale.ROOT);
        return Component.empty().append(text("us." + step, call(player, soul))).append(" ").append(text("us.way." + Dear.ways(soul.guise).getFirst().id())).append("\n").append(text("us.next", next(player, soul)).withColor(0xF0A8B8));
    }

    /** Sent with every page of the window. */
    public static void show(ServerPlayer player, Citizen who) {
        if (who.guise().age() != dragonrealms.people.Age.ADULT || who.outlaw()) return;
        Tie tie = Dear.tie(player, who.soul());
        int friend = Math.max(0, Minds.own(player, who.soul()));
        Soul soul = Bonds.of(player).soul(who.soul()) instanceof Soul known ? known : new Soul(who.soul(), who.guise());
        boolean spoken = tie.couple() || Dear.free(player, who) && friend >= 12;
        DateNet.send(player, new DateNet.Hearts(who.getId(), friend, spoken ? tie.couple() ? tie.love : Dear.heart(player, soul.id) : -1, spoken ? Dear.stage(tie) : Component.empty(), spoken ? next(player, soul) : Component.empty()));
    }

    public static Component first(Soul soul) {
        return text("first.dance", soul.title());
    }

    // ---- what they call each other

    /** The name of the player, or the one that only this one uses. */
    static Component call(ServerPlayer player, Soul soul) {
        Tie tie = Dear.tie(player, soul.id);
        return tie.couple() && tie.love >= 45 ? text("nick." + nick(soul)) : Component.literal(player.getGameProfile().name());
    }

    private static int nick(Soul soul) {
        Set<Trait> t = soul.traits();
        int many = dragonrealms.people.Said.count("date.dragon_realms.nick");
        return t.contains(Trait.GRUMPY) ? 0 : t.contains(Trait.CHEERFUL) ? 1 : t.contains(Trait.BRAVE) ? 2 : t.contains(Trait.SHY) ? 3 : Math.floorMod(soul.guise.dice(410), Math.max(1, many));
    }

    /** Who says it when a player is asked out: one of these, with a hint of what they are like. */
    static String mood(Soul soul) {
        Set<Trait> t = soul.traits();
        return t.contains(Trait.SHY) ? "shy" : t.contains(Trait.GRUMPY) ? "grumpy" : t.contains(Trait.CHEERFUL) || t.contains(Trait.BRAVE) ? "bold" : "plain";
    }

    @Nullable
    static Soul soul(ServerPlayer player, long id) {
        return Bonds.of(player).soul(id);
    }
}
