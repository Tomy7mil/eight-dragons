package dragonrealms.bond;

import dragonheroes.Hero;
import dragonheroes.Traits;
import dragonrealms.faith.Devotion;
import dragonrealms.people.Age;
import dragonrealms.people.Citizen;
import dragonrealms.people.Deed;
import dragonrealms.people.Minds;
import dragonrealms.people.Trait;
import dragonrealms.realm.Job;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Who would go with a player, and what is still missing for it. Friends come without fuss: nobody has to be begged. */
public final class Willing {
    private Willing() {
    }

    /** How much somebody has to like this player to leave everything: less if they are brave or curious, or have been helped as nobody else did. */
    static int need(ServerPlayer player, Citizen who) {
        if (Minds.since(player, who, Deed.DREAM) >= 0) return 5;
        int need = 27;
        if (Minds.is(who, Trait.BRAVE)) need -= 6;
        if (Minds.is(who, Trait.CURIOUS)) need -= 4;
        if (Minds.is(who, Trait.CHEERFUL)) need -= 2;
        if (Minds.is(who, Trait.SHY)) need += 6;
        if (Minds.is(who, Trait.LAZY)) need += 5;
        if (Minds.is(who, Trait.SUSPICIOUS)) need += 4;
        if (Minds.spouse(who) != 0) need += 4;
        if (Hero.of(player).born() && Traits.race(player) == who.race()) need -= 3;
        Devotion d = Devotion.of(player);
        if (d.faith() != null && who.faith().hates(d.faith())) need += 8;
        if (Minds.since(player, who, Deed.SAVED) >= 0) need -= 12;
        return Math.max(8, need);
    }

    /** Whether this one ever goes with anybody. */
    static boolean free(Citizen who) {
        return !who.bonded() && who.guise().age() == Age.ADULT && who.job() != Job.LORD && !who.outlaw() && !who.isCaptive() && (who.role().isEmpty() || who.role().equals("rover"));
    }

    /** Would come now, for nothing. */
    public static boolean comes(ServerPlayer player, Citizen who) {
        return free(who) && Minds.liking(player, who) >= need(player, who);
    }

    public static boolean room(ServerPlayer player) {
        return Band.room(player);
    }

    /** They come along at once. */
    public static boolean join(ServerPlayer player, Citizen who) {
        return free(who) && Band.join(player, who, 0, 0, false);
    }

    /** "They would come with you if..." in one clear line. */
    static Component lacks(ServerPlayer player, Citizen who) {
        int like = Minds.liking(player, who), need = need(player, who);
        String why = who.job() == Job.LORD ? "lord" : like < -10 ? "grudge" : need - like > 16 ? "far" : "near";
        return Words.text("willing." + why, Math.max(1, need - like));
    }

    /** How far that is, for under the line: 14 of 26. */
    static Component share(ServerPlayer player, Citizen who) {
        return Words.text("willing.share", Math.max(0, Minds.liking(player, who)), need(player, who));
    }
}
