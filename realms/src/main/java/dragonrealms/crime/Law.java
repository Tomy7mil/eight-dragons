package dragonrealms.crime;

import dragonheroes.Growth;
import dragonheroes.Hero;
import dragonrealms.DragonRealms;
import dragonrealms.build.Districts;
import dragonrealms.build.Gates;
import dragonrealms.faith.Devotion;
import dragonrealms.faith.Devotions;
import dragonrealms.faith.Knights;
import dragonrealms.faith.mob.Knight;
import dragonrealms.people.People;
import dragonrealms.people.Person;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who breaks the law of a place gets away with it unless somebody sees it. Those who do cry out and run for the guards:
 * until {@link #WINDOW} is over they can still be silenced. Then all the place knows, and the warriors come.
 */
public final class Law {
    /** ticks that a neighbour and a guard take to tell */
    public static final int WINDOW = 400, WINDOW_GUARD = 240;
    /** ticks without being seen until they give up looking */
    private static final int SEARCH = 900;
    /** ticks that a stranger at the gate has to turn round or ask for leave */
    private static final int PATIENCE = 200;
    /** who is loved that much may go wherever they like, and so may the high ranks of the faith of the place */
    private static final int TRUSTED = 80, TRUSTED_RANK = 4;
    private static final int LEAVE = 48000, TOLL = 3, RUNES_EACH = 25, ONCE = 20;
    /** what they think at worst of somebody who has paid; and how long who has outstayed their leave has to go, whatever the hour */
    private static final int PAID = -20, GRACE = 2400;

    /** What a player has going on with one place. Not saved: who leaves the game or stops the server gets away with what nobody had told yet. */
    static final class Case {
        final Realm realm;
        /** what somebody saw and has not told yet */
        final Map<Crime, Float> seen = new java.util.EnumMap<>(Crime.class);
        final Set<UUID> witnesses = new HashSet<>();
        long tells, given;
        /** the guards look for the player until then */
        long wanted;
        long warned, halted, asked;
        /** those that were called */
        final Set<UUID> after = new HashSet<>();

        Case(Realm realm) {
            this.realm = realm;
        }

        boolean open() {
            return !this.witnesses.isEmpty();
        }
    }

    /** Knights that came to an alarm: they do not live here. */
    static final String CALLED = "dragon_realms_called";
    private static final Map<UUID, Long> GOING = new HashMap<>();
    private static final Map<UUID, Case> CASES = new HashMap<>();
    private static final Map<UUID, Payloads.Status> SENT = new HashMap<>();

    private Law() {
    }

    static void clear() {
        GOING.clear();
        CASES.clear();
        SENT.clear();
        Boards.clear();
        Amends.clear();
        Quests.clear();
    }

    static void forget(Player player) {
        CASES.remove(player.getUUID());
        SENT.remove(player.getUUID());
    }

    static MutableComponent text(String key, Object... with) {
        return Component.translatable("law." + DragonRealms.ID + "." + key, with);
    }

    static void tell(ServerPlayer player, MutableComponent text, int color) {
        player.sendOverlayMessage(text.withColor(color));
    }

    public static boolean free(ServerPlayer player) {
        return player.isCreative() || player.isSpectator() || !player.isAlive();
    }

    private static Case at(ServerPlayer player, Realm realm) {
        Case now = CASES.get(player.getUUID());
        if (now == null || !now.realm.centre().equals(realm.centre())) CASES.put(player.getUUID(), now = new Case(realm));
        return now;
    }

    /** Whether they are after that player right now. */
    public static boolean wanted(ServerPlayer player) {
        Case now = CASES.get(player.getUUID());
        return now != null && now.wanted > player.level().getGameTime();
    }

    /** Whether some who saw that player may still be silenced. */
    public static boolean witnessed(ServerPlayer player) {
        Case now = CASES.get(player.getUUID());
        return now != null && now.open();
    }

    static List<LivingEntity> people(ServerLevel level, Vec3 around, double range, Realm realm) {
        return level.getEntitiesOfClass(LivingEntity.class, net.minecraft.world.phys.AABB.ofSize(around, range * 2, range, range * 2), e -> e instanceof Person p && e.isAlive() && belongs(p, realm));
    }

    static boolean belongs(Person person, Realm realm) {
        Realm theirs = person.realm();
        return theirs != null && theirs.centre().equals(realm.centre());
    }

    // ---- being seen

    /**
     * Something that is not allowed has been done. Whoever sees it now is a witness.
     *
     * @param worth  in emeralds, on top of the crime itself
     * @param victim knows it without looking, if still able to
     * @return whether somebody knows
     */
    public static boolean commit(ServerPlayer player, Realm realm, Crime crime, float worth, @Nullable Person victim) {
        if (free(player)) return false;
        Case now = at(player, realm);
        List<LivingEntity> seers = new ArrayList<>();
        for (LivingEntity e : people(player.level(), player.position(), 32, realm)) if (e == victim && ((Person) e).awake() || e != victim && ((Person) e).sees(player)) seers.add(e);
        if (now.wanted > player.level().getGameTime() && !seers.isEmpty()) {
            // they are after the player anyway
            charge(player, realm, crime, worth);
            return true;
        }
        if (seers.isEmpty()) return false;
        now.seen.merge(crime, worth, Float::sum);
        for (LivingEntity e : seers) witness(player, now, e);
        tell(player, text("seen", crime.title()), 0xFF8A70);
        return true;
    }

    /** Somebody has got in first and told the guards that this player asks for money. */
    public static void accused(ServerPlayer player, Realm realm, Component by) {
        Realms realms = Realms.of(player.level());
        Realms.Standing now = realms.standing(realm, player);
        realms.set(realm, player, now.withRegard(now.regard() - 8).withBounty(now.bounty() + 10).guilty(player.level().getGameTime()).withLeave(now.leave()));
        player.sendSystemMessage(text("accused", by, realm.name()).withColor(0xFF8A70));
        dragonheroes.Chimes.tell(player, dragonheroes.Chimes.TRUST_DOWN);
    }

    /** Somebody has been told to hand over the purse: they know very well who it was. */
    public static void threatened(ServerPlayer player, dragonrealms.people.Citizen who, int coins) {
        if (who.realm() != null) commit(player, who.realm(), Crime.PICKPOCKET, coins, who);
    }

    private static void witness(ServerPlayer player, Case now, LivingEntity who) {
        Person person = (Person) who;
        long time = player.level().getGameTime();
        int window = person.job().fights ? WINDOW_GUARD : WINDOW;
        if (!now.open()) {
            now.given = window;
            now.tells = time + window;
        } else if (time + window < now.tells) {
            now.given = window;
            now.tells = time + window;
        }
        if (now.witnesses.add(who.getUUID())) {
            person.alarm(player, window);
            person.say("law." + DragonRealms.ID + ".cry." + (person.job().fights ? "guard." : "") + who.getRandom().nextInt(3));
            player.level().playSound(null, who, SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1, person.job().fights ? 0.7F : 1.1F);
        }
    }

    /** Somebody of a place has died: the dead tell nothing. */
    static void died(LivingEntity who) {
        for (Map.Entry<UUID, Case> entry : CASES.entrySet()) {
            Case now = entry.getValue();
            now.after.remove(who.getUUID());
            if (!now.witnesses.remove(who.getUUID()) || now.open()) continue;
            now.seen.clear();
            if (who.level() instanceof ServerLevel level && level.getServer().getPlayerList().getPlayer(entry.getKey()) instanceof ServerPlayer player) {
                tell(player, text("silenced"), 0xA8E8C8);
                player.level().playSound(null, player, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1, 0.8F);
            }
        }
    }

    // ---- when it is known

    private static void charge(ServerPlayer player, Realm realm, Crime crime, float worth) {
        Realms realms = Realms.of(player.level());
        Realms.Standing now = realms.standing(realm, player);
        realms.set(realm, player, now.withRegard(now.regard() - dragonheroes.Dealings.shame(player, crime.shame)).withBounty(now.bounty() + dragonheroes.Dealings.fine(player, crime.bounty + Math.round(worth))).guilty(player.level().getGameTime()));
    }

    private static void report(ServerPlayer player, Case now) {
        now.seen.forEach((crime, worth) -> charge(player, now.realm, crime, worth));
        if (now.seen.containsKey(Crime.THEFT) || now.seen.containsKey(Crime.PICKPOCKET))
            dragonrealms.people.Tidings.tell(player.level(), now.realm, dragonrealms.people.Tidings.Sort.THEFT, 0, player.getGameProfile().name(), Component.empty(), player.getUUID());
        now.seen.clear();
        for (UUID id : now.witnesses) if (player.level().getEntity(id) instanceof Person p && !p.job().fights) p.calm();
        now.witnesses.clear();
        raise(player, now);
    }

    /** The alarm: whoever carries a weapon comes, and some more. */
    static void raise(ServerPlayer player, Case now) {
        ServerLevel level = player.level();
        boolean news = now.wanted <= level.getGameTime();
        // too late for talking: nobody shall be looking at a window while the swords come out
        now.asked = 0;
        if (news) net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new Payloads.Halt("", 0, 0, false));
        now.wanted = level.getGameTime() + SEARCH;
        int bounty = Realms.of(level).standing(now.realm, player).bounty(), most = Math.min(3 + bounty / 25, 8);
        for (LivingEntity e : people(level, player.position(), 64, now.realm)) if (((Person) e).job().fights && now.after.size() < most) call(player, now, e);
        if (!news) return;
        tell(player, text("wanted", bounty), 0xFF5040);
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 3, 0.9F);
        level.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 24, 1);
        for (int i = now.after.size(), n = 0; i < most && n < 4; i++, n++) {
            boolean knight = now.realm.faith() != Faith.OLD && bounty >= 60 && n == 0;
            LivingEntity one = People.reinforce(level, now.realm, Job.GUARD, player.position());
            if (one == null) continue;
            call(player, now, one);
            if (!knight) continue;
            // with one of the elite in front
            Knight elite = Knights.create(level, Knight.Order.of(now.realm.faith(), false), now.realm, now.realm.race());
            elite.snapTo(one.getX(), one.getY(), one.getZ(), one.getYRot(), 0);
            elite.addTag(CALLED);
            if (level.addFreshEntity(elite)) call(player, now, elite);
        }
    }

    private static void call(ServerPlayer player, Case now, LivingEntity who) {
        if (now.after.add(who.getUUID())) ((Person) who).chase(player);
    }

    /** What they have against that player here and now is over. */
    static void peace(ServerPlayer player) {
        Case mine = CASES.get(player.getUUID());
        if (mine != null) end(player, mine);
    }

    /** They stop, however it ended. */
    static void end(ServerPlayer player, Case now) {
        now.wanted = 0;
        for (UUID id : now.after) if (player.level().getEntity(id) instanceof Knight k && k.entityTags().contains(CALLED)) GOING.put(id, player.level().getGameTime() + 600);
        for (UUID id : now.after) if (player.level().getEntity(id) instanceof Person p) p.calm();
        for (UUID id : now.witnesses) if (player.level().getEntity(id) instanceof Person p) p.calm();
        now.after.clear();
        now.witnesses.clear();
        now.seen.clear();
    }

    // ---- from time to time

    /** A place would open its gate again as to anybody: by the days, by work, by money or by words. */
    public static void forgiven(ServerPlayer player, Realm realm) {
        if (player.connection == null) return;
        player.sendSystemMessage(text("errand.forgiven", realm.name()).withColor(0xA8E8A0));
        dragonheroes.Chimes.tell(player, dragonheroes.Chimes.TRUST_UP);
    }

    static void tick(ServerPlayer player) {
        ServerLevel level = player.level();
        long time = level.getGameTime();
        // the days go by for those who are far away too
        if ((time + player.getId()) % 200 == 0) for (Realm realm : Realms.of(level).all()) Realms.of(level).standing(realm, player);
        if ((time + player.getId()) % ONCE != 0) return;
        Realms realms = Realms.of(level);
        Realm here = realms.at(player.position());
        Case now = CASES.get(player.getUUID());
        if (now != null && (free(player) || here == null || !here.centre().equals(now.realm.centre()))) {
            // far away: what was seen gets known, but nobody runs after
            if (!player.isAlive()) {
                // the witnesses are still there and tell it all the same
                now.seen.forEach((crime, worth) -> charge(player, now.realm, crime, worth));
                end(player, now);
            }
            else if (!free(player) && now.open()) {
                now.seen.forEach((crime, worth) -> charge(player, now.realm, crime, worth));
                end(player, now);
                tell(player, text("known", now.realm.name()), 0xFF8A70);
            } else if (now.wanted > 0) {
                end(player, now);
                if (!free(player)) tell(player, text("away"), 0xC8D8E8);
            }
            CASES.remove(player.getUUID());
        }
        if (here == null) {
            send(player, Payloads.Status.NOWHERE);
            return;
        }
        Case mine = at(player, here);
        Realms.Standing standing = realms.standing(here, player);
        if (standing == Realms.Standing.STRANGER && !player.isSpectator()) realms.set(here, player, standing = Realms.Standing.STRANGER.withLeave(0));
        List<LivingEntity> near = people(level, player.position(), 40, here);
        boolean suffered = standing.pass() > time, outside = here.kind().walled() && !Districts.walled(here, player.position());
        boolean free = free(player), hated = !free && !suffered && Devotions.hunted(player, here.faith()), stranger = !free && stranger(level, here, player, standing);
        dragonrealms.build.Zone zone = Districts.zone(here, player.position());
        // a house that was for sale belongs to somebody now
        if (zone.building().equals("home") && dragonrealms.build.Homes.at(player.level(), player.blockPosition()) instanceof dragonrealms.build.Homes.Owned o) {
            boolean own = dragonrealms.bond.Bonds.of(player).shares(o.owner(), player.getUUID());
            zone = new dragonrealms.build.Zone(own ? dragonrealms.build.Access.PUBLIC : dragonrealms.build.Access.PRIVATE, own ? "home_own" : "home_sold");
        }
        boolean barred = !free && !stranger && zone.access() == dragonrealms.build.Access.FORBIDDEN && standing.regard() < TRUSTED && !(Devotion.of(player).in(here.faith()) && Devotion.of(player).rank() >= TRUSTED_RANK);
        // a pass is for the streets and the houses that are open to all
        barred |= !free && suffered && standing.leave() < time && zone.access() == dragonrealms.build.Access.PRIVATE;
        Errands.visited(player, here);
        // who has gone out again gets another warning the next time
        if (!stranger && !barred && time - mine.warned > PATIENCE) mine.warned = 0;
        dragonrealms.people.Body load = free || mine.wanted > 0 ? null : dragonrealms.people.Body.carried(player);
        int eyes = 0;
        LivingEntity guard = null;
        for (LivingEntity e : near) {
            if (!((Person) e).sees(player)) continue;
            eyes++;
            if (((Person) e).job().fights && (guard == null || e.distanceToSqr(player) < guard.distanceToSqr(player))) guard = e;
        }
        // nobody has an innocent reason to walk around with that on the shoulder
        if (load != null && eyes > 0 && commit(player, here, Crime.MURDER, 0, null)) load.disclose();
        if (mine.wanted > 0 && !free) {
            if (guard != null) {
                mine.wanted = time + SEARCH;
                if (mine.after.size() < 8) call(player, mine, guard);
            } else if (time >= mine.wanted) {
                end(player, mine);
                tell(player, text("lost"), 0xC8D8E8);
            }
        } else if (!free && mine.asked > 0 && time - mine.asked < ANSWER) {
            // somebody has a question before the eyes: nobody lays a hand on them until it is answered, whatever else comes to light meanwhile
        } else if (!free) {
            if (mine.open()) {
                gossip(player, mine, near);
                if (time >= mine.tells) report(player, mine);
            } else if (hated && guard != null) raise(player, mine);
            else if (guard != null && standing.bounty() > 0 && !suffered && !outside) halt(player, mine, guard, standing);
            else if (stranger && (guard != null || eyes > 0 && level.isDarkOutside())) intrude(player, mine, guard != null ? guard : near.stream().filter(e -> ((Person) e).sees(player)).findFirst().orElseThrow(), "stranger");
            else if (barred && guard != null) intrude(player, mine, guard, "barred");
        }
        int left = mine.open() ? (int) Math.max(0, mine.tells - time) : 0;
        send(player, new Payloads.Status(here.name(), here.kind().ordinal(), here.faith().ordinal(), here.race().ordinal(), free ? 0 : eyes, left, (int) mine.given, standing.bounty(), standing.regard(),
                (int) Math.max(0, mine.wanted - time), stranger || barred, standing.leave() > time ? (int) Math.min(Integer.MAX_VALUE, standing.leave() - time) / 1000 : 0,
                mine.witnesses.stream().map(level::getEntity).filter(java.util.Objects::nonNull).map(Entity::getId).sorted().toList(), zone.building(), zone.access().ordinal(),
                dragonrealms.realm.Pardon.days(standing, time), suffered && standing.leave() < time ? (int) (standing.pass() - time) / 1000 + 1 : 0));
    }

    private static void send(ServerPlayer player, Payloads.Status status) {
        if (status.equals(SENT.put(player.getUUID(), status))) return;
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, status);
    }

    /** A neighbour who gets to a guard tells at once. */
    private static void gossip(ServerPlayer player, Case now, List<LivingEntity> near) {
        List<LivingEntity> told = new ArrayList<>();
        for (LivingEntity a : near) if (now.witnesses.contains(a.getUUID()) && !((Person) a).job().fights)
            for (LivingEntity b : near) if (((Person) b).job().fights && ((Person) b).awake() && !now.witnesses.contains(b.getUUID()) && a.distanceToSqr(b) < 25 && a.hasLineOfSight(b)) told.add(b);
        for (LivingEntity b : told) witness(player, now, b);
    }

    // ---- the walls

    /** Whether that player should not be where they are. */
    public static boolean stranger(ServerLevel level, Realm realm, ServerPlayer player, Realms.Standing standing) {
        return realm.kind().walled() && standing.leave() < level.getGameTime() && standing.pass() < level.getGameTime() && !Devotion.of(player).in(realm.faith()) && Districts.walled(realm, player.position());
    }

    /** @param why "stranger" to the city, or "barred" from this part of it */
    private static void intrude(ServerPlayer player, Case now, LivingEntity who, String why) {
        long time = player.level().getGameTime();
        Realms.Standing standing = Realms.of(player.level()).standing(now.realm, player);
        if (why.equals("barred") || !player.level().isDarkOutside() || time - Math.max(standing.leave(), standing.pass()) < GRACE) {
            if (now.warned == 0 || time - now.warned > 2400) {
                now.warned = time;
                ((Person) who).say("law." + DragonRealms.ID + ".cry." + why);
                tell(player, text(why, PATIENCE / 20), 0xFFC860);
                player.level().playSound(null, who, SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1, 0.7F);
                return;
            }
            if (time - now.warned < PATIENCE) return;
        }
        commit(player, now.realm, Crime.TRESPASS, 0, null);
    }

    /** Asks for leave to come in. What the guard answers. */
    public static Component ask(ServerPlayer player, Realm realm) {
        ServerLevel level = player.level();
        Realms realms = Realms.of(level);
        Realms.Standing now = realms.standing(realm, player);
        Devotion devotion = Devotion.of(player);
        if (now.leave() > level.getGameTime() || devotion.in(realm.faith())) return text("ask.have");
        if (devotion.faith() != null && realm.faith().hates(devotion.faith())) return text("ask.faith");
        Realm enemy = dragonrealms.accord.Wars.against(player, realm);
        if (enemy != null) return text("ask.enemy", enemy.name());
        if (now.bounty() > 0) return text("ask.bounty", now.bounty(), days(player, now));
        if (now.regard() <= dragonrealms.realm.Pardon.HATED) return text("ask.hated", days(player, now));
        if (level.isDarkOutside() && now.regard() < 50) return text("ask.night");
        if (now.regard() < 20 && !pay(player, TOLL)) return text("ask.toll", TOLL, TOLL * RUNES_EACH);
        realms.set(realm, player, now.withLeave(level.getGameTime() + LEAVE));
        Case mine = CASES.get(player.getUUID());
        if (mine != null) end(player, mine);
        return text(now.regard() < 20 ? "ask.paid" : "ask.friend", realm.name());
    }

    /** "in 3 days" */
    static MutableComponent days(ServerPlayer player, Realms.Standing standing) {
        int days = dragonrealms.realm.Pardon.days(standing, player.level().getGameTime());
        return text(days == 1 ? "day" : "days", days);
    }

    /** Whether they suffer that player for a while, although there would be something to settle. */
    public static boolean passes(ServerPlayer player, Realm realm) {
        return Realms.of(player.level()).standing(realm, player).pass() > player.level().getGameTime();
    }

    /** In emeralds if there are enough, or else in runes. */
    static boolean pay(ServerPlayer player, int emeralds) {
        if (player.isCreative()) return true;
        if (player.getInventory().countItem(Items.EMERALD) >= emeralds) {
            player.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), false, emeralds, player.inventoryMenu.getCraftSlots());
            return true;
        }
        Hero hero = Hero.of(player);
        if (hero.runes() < emeralds * RUNES_EACH) return false;
        Growth.set(player, hero.withRunes(hero.runes() - emeralds * RUNES_EACH));
        return true;
    }

    public static boolean affords(Player player, int emeralds) {
        return player.isCreative() || player.getInventory().countItem(Items.EMERALD) >= emeralds || Hero.of(player).runes() >= emeralds * RUNES_EACH;
    }

    // ---- being caught

    /** how long a guard waits for an answer */
    private static final int ANSWER = 300;

    private static void halt(ServerPlayer player, Case now, LivingEntity guard, Realms.Standing standing) {
        long time = player.level().getGameTime();
        if (now.asked > 0) {
            // has the question before the eyes
            if (time - now.asked < ANSWER) return;
            // not from some other day
            boolean stale = time - now.asked > ANSWER * 2;
            now.asked = 0;
            if (!stale) {
                raise(player, now);
                return;
            }
        }
        if (guard.distanceToSqr(player) < 256) {
            now.asked = time;
            ((Person) guard).say("law." + DragonRealms.ID + ".cry.halt");
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new Payloads.Halt(now.realm.name(), standing.bounty(), standing.bounty() * RUNES_EACH, affords(player, standing.bounty())));
        } else if (now.halted == 0 || time - now.halted > 900) {
            now.halted = time;
            ((Person) guard).say("law." + DragonRealms.ID + ".cry.you");
            tell(player, text("known_face", standing.bounty()), 0xFFC860);
        } else if (time - now.halted > 300) raise(player, now);
    }

    /** What a player who was stopped does. */
    static void answer(ServerPlayer player, int choice) {
        Case now = CASES.get(player.getUUID());
        if (now == null || now.asked == 0) return;
        now.asked = 0;
        // another window came in between: asked once more
        if (choice == Payloads.Answer.AGAIN) return;
        if (choice == Payloads.Answer.PAY && settle(player, now.realm)) return;
        if (choice == Payloads.Answer.WORK) {
            Amends.work(player, now.realm);
            end(player, now);
        } else if (choice == Payloads.Answer.JAIL) jail(player, now);
        else raise(player, now);
    }

    /** Pays all that is asked for. */
    public static boolean settle(ServerPlayer player, Realm realm) {
        Realms realms = Realms.of(player.level());
        Realms.Standing now = realms.standing(realm, player);
        if (now.bounty() <= 0 || !pay(player, now.bounty())) return false;
        realms.set(realm, player, now.withRegard(Math.max(now.regard(), PAID)).withBounty(0));
        Case mine = CASES.get(player.getUUID());
        if (mine != null) end(player, mine);
        tell(player, text("settled"), 0xA8E8A0);
        player.level().playSound(null, player, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 0.6F);
        return true;
    }

    /** Some days in the shade: half of the runes and what was carried of emeralds goes, and the player wakes up out of the walls. */
    private static void jail(ServerPlayer player, Case now) {
        Realms realms = Realms.of(player.level());
        Realms.Standing standing = realms.standing(now.realm, player);
        end(player, now);
        Hero hero = Hero.of(player);
        Growth.set(player, hero.withRunes(hero.runes() - Math.min(hero.runes() / 2, standing.bounty() * RUNES_EACH)));
        player.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), false, standing.bounty(), player.inventoryMenu.getCraftSlots());
        realms.set(now.realm, player, standing.withRegard(Math.max(standing.regard(), PAID)).withBounty(0).withLeave(0).withPass(0));
        BlockPos out = now.realm.kind().walled() ? Gates.outside(now.realm) : now.realm.centre();
        BlockPos ground = player.level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, out);
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, 60, 0, true, false, false));
        player.teleportTo(player.level(), ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, Set.<Relative>of(), player.getYRot(), 0, true);
        player.getFoodData().setFoodLevel(Math.min(player.getFoodData().getFoodLevel(), 8));
        tell(player, text("jailed"), 0xC8D8E8);
    }

    // ---- being liked

    /** The places that a player has been to, the last ones first. */
    static void journal(ServerPlayer player) {
        Realms realms = Realms.of(player.level());
        List<Payloads.Note> all = new ArrayList<>();
        for (Realm realm : realms.all()) {
            Realms.Standing now = realms.standing(realm, player);
            if (now != Realms.Standing.STRANGER) all.add(new Payloads.Note(realm.name(), realm.kind().ordinal(), realm.faith().ordinal(), now.regard(), now.bounty(), dragonrealms.realm.Pardon.days(now, player.level().getGameTime()), realm.centre().getX(), realm.centre().getZ()));
        }
        all.sort(java.util.Comparator.<Payloads.Note>comparingInt(n -> -n.bounty()).thenComparingDouble(n -> player.position().distanceToSqr(n.x(), player.getY(), n.z())));
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new Payloads.Journal(all.size() > 64 ? all.subList(0, 64) : all));
    }

    /** Money and runes for something that was not on any board. */
    public static void pays(ServerPlayer player, int emeralds, int runes) {
        float wages = dragonheroes.Dealings.wages(player);
        dragonrealms.people.Folks.give(player, new net.minecraft.world.item.ItemStack(Items.EMERALD, Math.max(1, Math.round(emeralds * wages))));
        Hero hero = Hero.of(player);
        Growth.set(player, hero.withRunes(hero.runes() + Math.round(runes * wages)));
        tell(player, text("errand.paid", Math.max(1, Math.round(emeralds * wages)), Math.round(runes * wages)), 0xA8E8A0);
    }

    public static void regard(ServerPlayer player, Realm realm, int more, int most) {
        Realms realms = Realms.of(player.level());
        Realms.Standing now = realms.standing(realm, player);
        more = dragonheroes.Dealings.regard(player, more);
        if (more > 0 && now.regard() >= most) return;
        realms.set(realm, player, now.withRegard(Math.min(now.regard() + more, more > 0 ? most : 100)));
        dragonrealms.accord.Courts.echoes(player, realm, more);
    }

    /** Those who were called go home when all is over. */
    static void home(ServerLevel level) {
        if (GOING.isEmpty() || level.getGameTime() % 40 != 0) return;
        GOING.entrySet().removeIf(entry -> {
            if (entry.getValue() > level.getGameTime() || !(level.getEntity(entry.getKey()) instanceof Knight knight)) return false;
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, knight.getX(), knight.getY(0.5), knight.getZ(), 20, 0.4, 0.8, 0.4, 0.02);
            knight.discard();
            return true;
        });
    }

    /** The gates go down at night and up in the morning. */
    static void gates(ServerLevel level) {
        if (level.getGameTime() % 100 != 0 || level.players().isEmpty()) return;
        for (Realm realm : Realms.of(level).all()) if (realm.kind().walled()) Gates.set(level, realm, !level.isDarkOutside() || dragonrealms.people.Thieves.opens(level, realm));
    }

    static Component line(String key, ChatFormatting style) {
        return text(key).withStyle(style);
    }
}
