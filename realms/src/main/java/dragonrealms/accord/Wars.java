package dragonrealms.accord;

import dragonheroes.Chimes;
import dragonrealms.accord.Fortunes.Fortune;
import dragonrealms.accord.Fortunes.Journey;
import dragonrealms.crime.Law;
import dragonrealms.people.Tidings;
import dragonrealms.realm.Realm;
import dragonrealms.roam.Purpose;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Wars between places: rare and short. Bands meet before the gate, nothing is ever destroyed and nobody loses their home; and then there is a truce with its terms. */
public final class Wars {
    /** How a war ends. */
    enum Terms {TRIBUTE, PRISONERS, MARKET, WEDDING}

    /** won so many times more than the other one, it is over */
    static final int ENOUGH = 3;
    private static final int QUIET = 24;

    private Wars() {
    }

    /** Whether these two could begin one now. */
    static boolean ripe(Fortunes all, Accords accords, Fortune a, Fortune b, int day) {
        if (!AccordConfig.WARS.get() || a.realm.kind().rank() < 0 || b.realm.kind().rank() < 0) return false;
        if (accords.state(a.realm, b.realm) == Accords.State.TRUCE || day - accords.peace(a.realm, b.realm) < QUIET) return false;
        List<Realm> places = all.places().stream().map(f -> f.realm).toList();
        int wars = 0;
        for (int i = 0; i < places.size(); i++) for (int j = i + 1; j < places.size(); j++) if (accords.war(places.get(i), places.get(j)) != null) wars++;
        return wars < (places.size() > 14 ? 2 : 1) && accords.enemy(a.realm, places) == null && accords.enemy(b.realm, places) == null;
    }

    /** @param why what has been the last straw */
    static void begin(ServerLevel level, Fortune a, Fortune b, Reason why, int day) {
        Accords accords = Accords.of(level);
        accords.begin(a.realm, b.realm, day, 4 + level.getRandom().nextInt(3));
        // the first band sets out tomorrow
        Heralds.news(level, Tidings.Sort.WAR, a.realm, b.realm, "", null);
        Heralds.tell(level, Heralds.text("war.begins", Heralds.name(a.realm), Heralds.name(b.realm), why.text("")), Accords.State.WAR.color, null, a.realm, b.realm);
        Heralds.far(level, Heralds.text("war.begins", Heralds.name(a.realm), Heralds.name(b.realm), why.text("")), a.realm, b.realm);
        horn(level, a.realm, b.realm);
        a.richer(-3);
        b.richer(-3);
    }

    static void horn(ServerLevel level, Realm... where) {
        for (ServerPlayer player : level.players()) for (Realm realm : where) if (Heralds.in(player, realm)) level.playSound(null, player, SoundEvents.RAID_HORN.value(), SoundSource.NEUTRAL, 1, 0.9F);
    }

    /** One more day of it. */
    static void day(ServerLevel level, Fortunes all, Fortune a, Fortune b, int day) {
        Accords accords = Accords.of(level);
        Accords.War war = accords.war(a.realm, b.realm);
        if (war == null) return;
        boolean first = Accords.first(a.realm, b.realm);
        int score = first ? war.score : -war.score;
        if (day >= war.until || Math.abs(score) >= ENOUGH) {
            boolean won = score != 0 ? score > 0 : a.strength() >= b.strength();
            peace(level, won ? a : b, won ? b : a, Math.abs(score) >= 2 ? Terms.TRIBUTE : natural(level, a, b) ? Terms.WEDDING : level.getRandom().nextBoolean() ? Terms.PRISONERS : Terms.MARKET, null);
            return;
        }
        a.richer(-1);
        b.richer(-1);
        if (all.journeys.stream().anyMatch(j -> j.purpose == Purpose.WAR && (j.from.equals(a.realm.centre()) || j.from.equals(b.realm.centre())))) return;
        // the stronger one attacks more often
        boolean mine = level.getRandom().nextInt(a.strength() + b.strength()) < a.strength();
        Fortune by = mine ? a : b, on = mine ? b : a;
        int many = Math.clamp(3 + by.realm.kind().rank() + (by.wealth() > 60 ? 1 : 0), 3, 7);
        Courts.send(level, by, on, Purpose.WAR, many, "");
        Heralds.tell(level, Heralds.text("war.sets_out", Heralds.name(on.realm)), Accords.State.RIVAL.color, null, by.realm);
        Heralds.tell(level, Heralds.text("war.comes", Heralds.name(by.realm)), Accords.State.WAR.color, Chimes.WHISTLE, on.realm);
    }

    private static boolean natural(ServerLevel level, Fortune a, Fortune b) {
        return a.realm.race() == b.realm.race() && !a.realm.faith().hates(b.realm.faith()) && level.getRandom().nextBoolean();
    }

    /** A band has got there. Where a player sees it they fight before the gate; elsewhere it is worked out. */
    static void arrived(ServerLevel level, Fortune by, Fortune on, int left) {
        if (Accords.of(level).war(by.realm, on.realm) == null) return;       // peace has been faster
        if (Skirmishes.near(level, on.realm) && Skirmishes.begin(level, by.realm, on.realm, null, left)) return;
        float chance = 0.45F + (by.strength() - on.strength()) / 200F + (left - 4) * 0.03F;
        fought(level, by.realm, on.realm, level.getRandom().nextFloat() < Math.clamp(chance, 0.15F, 0.75F));
    }

    /** They have met before a place. */
    public static void fought(ServerLevel level, Realm by, Realm on, boolean won) {
        Accords accords = Accords.of(level);
        Accords.War war = accords.war(by, on);
        if (war == null) return;
        Fortunes all = Fortunes.of(level);
        Fortune a = all.meet(by, false), b = all.meet(on, false);
        int step = (won ? 1 : -1) * (Accords.first(by, on) ? 1 : -1);
        war.score += step;
        war.fights++;
        accords.setDirty();
        if (b != null && b.loved && won) {
            // the place where a player lives is shaken, but it never falls
            int theirs = Accords.first(by, on) ? war.score : -war.score;
            if (theirs > 1) war.score -= step;
        }
        if (a != null) a.richer(won ? 1 : -3);
        if (b != null) {
            b.richer(won ? -4 : -1);
            if (won) b.raided = Heralds.day(level);
        }
        Heralds.tell(level, Heralds.text(won ? "war.lost_here" : "war.won_here", Heralds.name(by)), won ? 0xF08A70 : 0xA8E8A0, won ? Chimes.TRUST_DOWN : Chimes.CONQUEST, on);
        Heralds.tell(level, Heralds.text(won ? "war.won_there" : "war.lost_there", Heralds.name(on)), won ? 0xA8E8A0 : 0xF08A70, null, by);
        if (won) Courts.flee(level, on);
    }

    /** It is over. @param by the player who has brought it about, or null */
    static void peace(ServerLevel level, Fortune winner, Fortune loser, Terms terms, @Nullable ServerPlayer by) {
        Accords accords = Accords.of(level);
        int day = Heralds.day(level);
        accords.end(winner.realm, loser.realm, day, by != null ? 14 : 10);
        String who = by == null ? "" : by.getGameProfile().name();
        accords.happen(winner.realm, loser.realm, by != null ? Reason.TREATY : terms == Terms.WEDDING ? Reason.WEDDING : terms == Terms.PRISONERS ? Reason.PRISONERS : Reason.TRUCE, who, day);
        switch (terms) {
            case TRIBUTE -> {
                loser.richer(-6);
                winner.richer(5);
                Courts.send(level, loser, winner, Purpose.TRADE, 2, "tribute");
            }
            case MARKET -> {
                winner.add(loser.makes, 25);
                loser.add(winner.makes, 25);
            }
            case PRISONERS, WEDDING -> {
                winner.richer(2);
                loser.richer(2);
            }
        }
        Fortunes all = Fortunes.of(level);
        // whoever is still on the way turns back
        for (Journey j : List.copyOf(all.journeys)) if (j.purpose == Purpose.WAR && j.party < 0 && (j.from.equals(winner.realm.centre()) && j.to.equals(loser.realm.centre()) || j.from.equals(loser.realm.centre()) && j.to.equals(winner.realm.centre()))) all.journeys.remove(j);
        Heralds.news(level, Tidings.Sort.TRUCE, winner.realm, loser.realm, who, by == null ? null : by.getUUID());
        Heralds.tell(level, Heralds.text("war.over", Heralds.name(winner.realm), Heralds.name(loser.realm), Heralds.text("terms." + terms.name().toLowerCase(java.util.Locale.ROOT), Heralds.name(loser.realm), Heralds.name(winner.realm))), Accords.State.TRUCE.color, Chimes.CONQUEST, winner.realm, loser.realm);
        Heralds.far(level, Heralds.text("war.over", Heralds.name(winner.realm), Heralds.name(loser.realm), Heralds.text("terms." + terms.name().toLowerCase(java.util.Locale.ROOT), Heralds.name(loser.realm), Heralds.name(winner.realm))), winner.realm, loser.realm);
        Skirmishes.over(winner.realm, loser.realm);
    }

    // ---- players

    /** The place for which this player fights against that one, or null. */
    @Nullable
    public static Realm against(ServerPlayer player, Realm realm) {
        Accords accords = Accords.of(player.level());
        for (Fortune f : Fortunes.of(player.level()).places()) {
            Accords.War war = f.realm.centre().equals(realm.centre()) ? null : accords.war(f.realm, realm);
            Boolean side = war == null ? null : war.sides.get(player.getUUID());
            if (side != null && side == Accords.first(f.realm, realm)) return f.realm;
        }
        return null;
    }

    /** This player fights for the first one against the second one from now on. */
    public static void side(ServerPlayer player, Realm of, Realm against) {
        take(player, of, against);
    }

    static void take(ServerPlayer player, Realm side, Realm against) {
        Accords accords = Accords.of(player.level());
        Accords.War war = accords.war(side, against);
        if (war == null) return;
        Boolean before = war.sides.put(player.getUUID(), Accords.first(side, against));
        accords.setDirty();
        if (before != null && before == Accords.first(side, against)) return;
        Law.regard(player, side, 8, 100);
        Law.regard(player, against, -12, 100);
        player.sendSystemMessage(Heralds.text("side.taken", Heralds.name(side), Heralds.name(against)).withColor(0xFFE08A));
        Chimes.tell(player, Chimes.TRUST_UP);
    }

    /** A player has brought down one of those who fight for a place, against another one. */
    public static void felled(ServerPlayer player, Realm of, Realm against) {
        ServerLevel level = player.level();
        if (Accords.of(level).war(of, against) == null) return;
        Law.regard(player, against, 2, 100);
        Law.regard(player, of, -3, 100);
    }

}
