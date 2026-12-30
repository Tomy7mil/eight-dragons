package dragonrealms.people;

import dragonrealms.realm.SpotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What friends, companions and families (package bond) need from in here. */
public final class Folks {
    private Folks() {
    }

    /** The spot that somebody belongs to, or null. */
    @Nullable
    public static BlockPos spot(Citizen who) {
        return who instanceof dragonrealms.bond.Companion c && c.bond() != null && c.bond().spot != null ? c.bond().spot.pos() : who.spot;
    }

    /** where they sleep */
    public static BlockPos bed(Citizen who) {
        return who.home;
    }

    /** No player looks this way, or none could see it. */
    public static boolean unseen(ServerLevel level, Vec3 at) {
        return Routine.unseen(level, at);
    }

    /** Room for a body on something solid. */
    public static boolean stands(ServerLevel level, BlockPos at) {
        return level.isLoaded(at) && Room.stands(level, at);
    }

    /** 0 to 23999: the hour of the clock of this world */
    public static int hour(ServerLevel level) {
        return Routine.hour(level);
    }

    /** The body of somebody at home in a place, if it is there now. */
    @Nullable
    public static Citizen body(ServerLevel level, dragonrealms.realm.Realm realm, BlockPos spot, long soul) {
        Citizen body = Town.of(level, realm).at(spot);
        return body == null || body.soul() != soul ? null : body;
    }

    /** Where there is something to eat and to drink, the closest first. */
    public static java.util.List<BlockPos> taverns(ServerLevel level, dragonrealms.realm.Realm realm, Vec3 from) {
        return Town.of(level, realm).spots(j -> j == dragonrealms.realm.Job.COOK, from);
    }

    /** Doors open before them and shut behind. */
    public static void doors(ServerLevel level, Citizen who) {
        who.routine.doors(level);
    }

    /** Leaves whatever it was, without a word. */
    public static void drop(Citizen who) {
        if (who.visitor != null) Talk.shut(who);
        who.call = null;
        who.routine.leave();
    }

    /** The one that shares the house with them, if there is one and it is there now. */
    @Nullable
    public static Citizen mate(ServerLevel level, Citizen who) {
        long id = Minds.spouse(who);
        if (id == 0 || who.town == null) return null;
        for (Citizen c : who.town.people()) if (c.soul() == id && c.isAlive() && !busy(c) && c.drive == null && c.visitor == null) return c;
        return null;
    }

    /** Somebody who comes back from somewhere takes up their old life right where they stand. @return false if their home is too far away for that */
    public static boolean back(ServerLevel level, dragonrealms.bond.Soul soul, Vec3 at, float yaw) {
        return Settling.back(level, soul, at, yaw);
    }

    /** Somebody who is only there for a while, such as a child at a table: nobody keeps them, and whoever makes them takes them away. */
    @Nullable
    public static Citizen extra(ServerLevel level, Guise guise, Vec3 at, float yaw) {
        Citizen c = People.CITIZEN.get().create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (c == null) return null;
        c.snapTo(at.x, at.y, at.z, yaw, 0);
        c.become(guise);
        c.setPermanentlyInvulnerable(true);
        return level.addFreshEntity(c) ? c : null;
    }

    /** What is thought of them is written down for them too. */
    public static void tell(ServerPlayer player, Citizen who, String what) {
        Minds.tell(player, who, what);
    }

    public static boolean told(ServerPlayer player, Citizen who, String what) {
        return Minds.told(player, who, what);
    }

    /** Who lived there will not come back: somebody else moves in after some days. */
    public static void buried(ServerLevel level, BlockPos spot) {
        Lives lives = Lives.of(level);
        lives.at(spot).died = Math.max(1, level.getGameTime());
        lives.setDirty();
        if (level.isLoaded(spot) && level.getBlockEntity(spot) instanceof SpotBlockEntity entity) {
            entity.person = null;
            entity.emptySince = level.getGameTime();
            entity.setChanged();
        }
    }

    /** Somebody without a spot, who stays there. */
    public static Citizen put(ServerLevel level, Guise guise, Vec3 at, float yaw) {
        return PeopleCommand.put(level, guise, at, yaw);
    }

    /** Is afraid, fights, sleeps or lies stunned. */
    public static boolean busy(Citizen who) {
        return who.fear.on() || who.fight.on() || !who.awake();
    }

    // ---- practice

    /** Goes for the other one with a wooden weapon: see {@link dragonrealms.saga.Bouts}. */
    public static void spar(Citizen who, net.minecraft.world.entity.LivingEntity other, int ticks) {
        who.fight.spar(other, ticks);
    }

    /** Puts the arms down. */
    public static void calm(Citizen who) {
        who.fight.stop();
    }

    /** They have got something else to fight with. */
    public static void arm(Citizen who) {
        if (!who.fight.on()) who.fight.arm();
    }

    /** What a blow of this one is worth with the weapon that they would take. */
    public static double blow(Citizen who) {
        return who.fight.blow();
    }

    /** Stays where they are for a moment, doing just that, unless something else comes up. */
    public static void poses(Citizen who, Act act, int ticks) {
        who.routine.still(act, ticks);
    }

    public static void murmur(Citizen who) {
        Voices.murmur(who);
    }

    public static void shout(Citizen who) {
        Voices.shout(who);
    }

    public static void give(ServerPlayer player, ItemStack stack) {
        Wares.give(player, stack);
    }

    public static Component rumour(ServerPlayer player, Citizen who) {
        return Lines.rumour(player, who);
    }

    public static void talk(ServerPlayer player, Citizen who) {
        Talk.open(player, who);
    }

    /** Who is speaking with this one through the window, or null; and nobody any more if they have gone away. */
    @Nullable
    public static ServerPlayer visitor(Citizen who) {
        ServerPlayer v = who.visitor;
        if (v != null && (!v.isAlive() || v.hasDisconnected() || v.level() != who.level() || v.distanceToSqr(who) > 64)) who.visitor = v = null;
        return v;
    }

    /** The window closes. */
    public static void shut(Citizen who) {
        Talk.shut(who);
    }

    /** Something worth the walk that this one has heard of, or null. */
    @Nullable
    public static Component hint(ServerPlayer player, Citizen who) {
        return Hints.any(player, who);
    }

    /** Goes on speaking on another page of the window. */
    public static void turn(Citizen who, String page) {
        who.parley.turn(page);
    }

    /** Whether who lives at a spot could leave it now: alive, not behind bars, with nothing on hand, and not before the eyes of a player. */
    public static boolean free(ServerLevel level, dragonrealms.realm.Realm realm, BlockPos spot, long soul) {
        if (Lives.of(level).at(spot).died != 0 || Thieves.away(level, soul) || Fates.away(level, soul) || Thieves.tied(level, soul) || dragonrealms.crime.Quests.sought(level, soul)) return false;
        Citizen body = Town.of(level, realm).at(spot);
        return body == null || !busy(body) && body.visitor == null && body.errandTo == null && body.heist == null && !body.routine.follows() && Routine.near(level, body) > 26 && Routine.unseen(level, body.position());
    }

    /** The body of who lives at a spot, if it is there, awake and has nothing on hand. */
    @Nullable
    public static Citizen ready(ServerLevel level, dragonrealms.realm.Realm realm, BlockPos spot, long soul) {
        Citizen body = Town.of(level, realm).at(spot);
        return body == null || body.soul() != soul || Fates.away(level, soul) || Thieves.tied(level, soul) || dragonrealms.crime.Quests.sought(level, soul) || busy(body) || body.visitor != null || body.errandTo != null || body.heist != null || body.isCaptive() || body.routine.follows() ? null : body;
    }

    /** Whoever is new in the world, and could not stand up to a band yet: two days of the game, or six while they are still weak. */
    public static boolean green(ServerPlayer player) {
        int time = player.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAY_TIME));
        return time < 48000 || time < 144000 && dragonheroes.Stat.level(dragonheroes.Hero.of(player)) < 8;
    }

    /** Has killed something a moment ago, and it shows. */
    public static boolean bloody(ServerPlayer player) {
        return Town.fresh(player);
    }

    /** Opens the shop of somebody in the window. @return whether they have one */
    public static boolean shop(ServerPlayer player, Citizen who) {
        if (!Wares.trades(player, who)) return false;
        Wares.show(player, who);
        return true;
    }

    public static boolean trades(ServerPlayer player, Citizen who) {
        return Wares.trades(player, who);
    }

    /** Has done something lately that is told everywhere. */
    public static boolean feat(ServerPlayer player) {
        return Tidings.of(player.level()).feat(player.level(), player.getUUID()) != null;
    }

    /** "To the north, some 80 paces away" */
    public static Component steps(Vec3 from, BlockPos to) {
        return Hints.steps(from, to);
    }

    /** Something worth the walk that somebody has seen who comes a long way: a place, a dungeon, a lair. */
    @Nullable
    public static Component around(ServerPlayer player, Citizen who) {
        return Hints.around(player, who);
    }

    /** As if the player had chosen a line of the window. */
    public static void choose(ServerPlayer player, Citizen who, net.minecraft.resources.Identifier id) {
        Talk.choose(player, who, id);
    }

    /** @return whether there were so many runes */
    public static boolean payRunes(ServerPlayer player, int runes) {
        return Wares.payRunes(player, runes);
    }
}
