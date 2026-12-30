package dragonrealms.date;

import dragonrealms.bond.Bonds;
import dragonrealms.bond.Dear;
import dragonrealms.bond.Soul;
import dragonrealms.bond.Tie;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Trait;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** What people who are in love do without being asked: a note under the door, a present, an evening that they have thought of; and what they feel when they hear of others. */
public final class Whims {
    private static final Map<UUID, Integer> GREETED = new HashMap<>();

    private Whims() {
    }

    static void clear() {
        GREETED.clear();
    }

    static void seen(ServerPlayer player, long soul) {
        Dear.mark(Dear.bind(player, soul), "met", Dear.day(player));
    }

    /** Once in every day, in the morning or when the player comes back into the game. */
    public static void day(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        int day = Dear.day(player);
        Random dice = new Random(player.getUUID().getLeastSignificantBits() * 31 ^ day * 0x9E3779B97F4A7C15L);
        List<Map.Entry<Long, Tie>> all = new ArrayList<>(bonds.ties(player.getUUID()).entrySet());
        java.util.Collections.shuffle(all, dice);
        boolean wrote = false;
        for (Map.Entry<Long, Tie> e : all) {
            Tie tie = e.getValue();
            Soul soul = bonds.soul(e.getKey());
            if (soul == null || soul.life == Soul.Life.DEAD || !soul.grown() || soul.birth != null) continue;
            if (tie.couple()) {
                // their round days
                int left = Story.left(tie, day);
                if (day > tie.since && left == 0) Dear.tell(player, Story.text(tie.married() ? "feast.married" : "feast.courting", soul.title(), day - tie.since));
                else if (left == 1 && day > tie.since) Dear.tell(player, Story.text("feast.soon", soul.title()));
                else if (day - tie.since > Story.YEAR && left == Story.YEAR - 1 && !Dear.lately(tie, "feast", day, 2) && !Dear.lately(tie, "kept", day, 2) && !Dear.lately(tie, "flower", day, 2)) {
                    tie.love = Math.max(20, tie.love - 4);
                    Dear.tell(player, Story.text("feast.gone", soul.title()));
                }
            }
            boolean dear = Dear.dreams(player, soul);
            if (wrote || !dear || tie.quarrel > day || day - tie.letter < 2) continue;
            if (soul.life != Soul.Life.SPOT || soul.spot == null || soul.realm == null) {
                // in the same house: something for the road
                if (tie.married() && soul.life == Soul.Life.HOME && dice.nextInt(4) == 0) {
                    tie.letter = day;
                    present(player, soul, dice, "present.home");
                    wrote = true;
                }
                continue;
            }
            boolean near = soul.spot.dimension().equals(player.level().dimension()) && soul.spot.pos().closerToCenterThan(player.position(), 1600);
            int bold = soul.traits().contains(Trait.BRAVE) || soul.traits().contains(Trait.CHEERFUL) ? 2 : soul.traits().contains(Trait.SHY) ? 4 : 3;
            if (near && dice.nextInt(bold + 1) == 0 && Dates.of(player.level()).plan(player) == null && !Dear.lately(tie, "supper", day, 2)) {
                tie.letter = day;
                bonds.setDirty();
                wrote = true;
                write(player, soul, tie);
            } else if (tie.couple() && dice.nextInt(5) == 0) {
                tie.letter = day;
                present(player, soul, dice, "present");
                wrote = true;
            }
        }
        bonds.setDirty();
    }

    private static void present(ServerPlayer player, Soul soul, Random dice, String key) {
        ItemStack gift = Dear.present(soul, dice);
        if (gift.getCount() > 4) gift.setCount(4);
        Component what = gift.getHoverName();
        Folks.give(player, gift);
        Dear.tell(player, Component.translatable("date.dragon_realms." + key + "." + dice.nextInt(2), soul.title(), what));
        dragonheroes.Chimes.tell(player, dragonheroes.Chimes.LETTER);
    }

    /** "Tonight, when the sun goes down...": a letter, and an answer that goes back with who has brought it. */
    private static void write(ServerPlayer player, Soul soul, Tie tie) {
        int hour = Folks.hour(player.level());
        boolean tomorrow = hour > 9000;
        Component when = Story.text(tomorrow ? "letter.tomorrow" : "letter.tonight");
        Component page = Component.empty().append(Component.translatable("bond.dragon_realms.letter.dear", Story.call(player, soul))).append("\n\n").append(Component.translatable("date.dragon_realms.letter." + Story.mood(soul), when, soul.realm.name())).append("\n\n").append(Component.translatable("bond.dragon_realms.letter.sign", soul.shortName()));
        Dear.letter(player, soul, page);
        Dear.ask(player, "supper", Story.text("letter.ask", soul.title(), when, soul.realm.name()), (p, yes) -> {
            if (Dates.of(p.level()).plan(p) != null) return;
            if (!yes) {
                Dear.tell(p, Story.text("letter.no", soul.title()));
                return;
            }
            boolean love = Dear.dreams(p, soul);
            // the table is found when the player is there: the town knows its taverns only while it is awake
            Dates.of(p.level()).add(new Plan(p.getUUID(), soul.id, "tavern", soul.realm.name(), GlobalPos.of(soul.spot.dimension(), soul.spot.pos()), Plan.today(p.level()) + (tomorrow ? 1 : 0), Invites.HOUR, love, false, true, "set"));
            Dear.tell(p, Story.text("letter.yes", soul.title()));
        });
    }

    /** The player has gone out with somebody, or given them flowers: those who thought that they were the only one hear of it. */
    public static void talked(ServerPlayer player, long with) {
        int day = Dear.day(player);
        for (Soul s : Dear.others(player, with)) {
            Tie tie = Dear.bind(player, s.id);
            if (player.getRandom().nextInt(s.traits().contains(Trait.SUSPICIOUS) ? 2 : 3) > 0) continue;
            Dear.mark(tie, "heard", day);
        }
    }

    // ---- when the player comes back

    /** Whoever has missed somebody runs up to them. @return whether this one does that now */
    public static boolean greets(ServerPlayer player, Citizen who) {
        Tie tie = Dear.tie(player, who.soul());
        int day = Dear.day(player);
        return tie.couple() && tie.quarrel <= day && day - tie.seen >= 1 && !Dear.lately(tie, "met", day, 1) && Dates.in(player) == null && GREETED.getOrDefault(player.getUUID(), -1) != day;
    }

    public static void greet(ServerPlayer player, Citizen who) {
        GREETED.put(player.getUUID(), Dear.day(player));
        Moment.after(player, Bonds.of(player).meet(who), who, Moment.Kind.GREET, null);
    }
}
