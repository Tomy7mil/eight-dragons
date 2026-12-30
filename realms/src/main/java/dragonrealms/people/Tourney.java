package dragonrealms.people;

import dragonheroes.Chimes;
import dragonheroes.Growth;
import dragonheroes.Hero;
import dragonheroes.Race;
import dragonheroes.Stat;
import dragonrealms.DragonRealms;
import dragonrealms.build.Districts;
import dragonrealms.crime.Law;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Every nine days the towns, the cities and the capitals hold a tournament: three rounds, each against somebody better, in the arena or in the square.
 * Nobody dies in it: whoever is beaten yields, and the last blow is never given to a player either.
 */
public final class Tourney {
    private static final int ROUNDS = 3, FEE = 5, RING = 26;
    /** part of the health with which somebody yields */
    private static final float YIELDS = 0.25F;

    /** A player who has put their name down. */
    private static final class Bout {
        final Town town;
        final Vec3 ring;
        final int day;
        int round;
        @Nullable
        Citizen rival;
        long next;
        boolean begun;

        Bout(Town town, Vec3 ring, int day) {
            this.town = town;
            this.ring = ring;
            this.day = day;
        }
    }

    private static final Map<UUID, Bout> BOUTS = new HashMap<>();
    /** on which day each player took part last */
    private static final Map<UUID, Integer> DONE = new HashMap<>();

    private Tourney() {
    }

    static void clear() {
        BOUTS.clear();
        DONE.clear();
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("tourney." + DragonRealms.ID + "." + key, with);
    }

    /** Whether it is today and at this hour. */
    static boolean on(ServerLevel level, Realm realm) {
        if (realm.kind().small()) return false;
        long day = Math.floorDiv(level.getDefaultClockTime(), 24000L);
        int hour = Routine.hour(level);
        return Town.of(level, realm).forced.equals("tourney") || Math.floorMod(day + (realm.seed() >> 16), 9L) == 2 && hour > 800 && hour < 11400;
    }

    static void register() {
        Talk.options(Topic.LEARN, 0, (player, who) -> {
            if (who.town() == null || who.role().equals("champion") || who.job() != Job.GUARD && who.job() != Job.LORD || !on(player.level(), who.town().realm)) return List.of();
            Integer last = DONE.get(player.getUUID());
            if (BOUTS.containsKey(player.getUUID()) || last != null && last == Minds.day(player.level())) return List.of();
            return List.of(new Choice(DragonRealms.id("tourney"), text("enter"), Component.translatable("talk." + DragonRealms.ID + ".emeralds", FEE), Law.affords(player, FEE), () -> enter(player, who)).now(75));
        });
    }

    private static Answer enter(ServerPlayer player, Citizen who) {
        ServerLevel level = player.level();
        Realm realm = who.town().realm;
        BlockPos arena = Districts.arena(realm), square = Pastimes.open(level, who);
        BlockPos at = arena != null ? arena : square;
        if (at == null || !Wares.pay(player, FEE)) return Answer.nothing();
        BOUTS.put(player.getUUID(), new Bout(who.town(), Vec3.atBottomCenterOf(at), Minds.day(level)));
        Chimes.tell(player, Chimes.PAGE);
        return Answer.bye(text(arena != null ? "said.arena" : "said.square", Hints.steps(player.position(), at)));
    }

    /** Straight into the ring, only for /reino mind bout. */
    static String trial(ServerPlayer player, Town town) {
        BlockPos arena = Districts.arena(town.realm);
        if (arena == null) return "no arena";
        DONE.remove(player.getUUID());
        BOUTS.put(player.getUUID(), new Bout(town, Vec3.atBottomCenterOf(arena), Minds.day(player.level())));
        player.teleportTo(arena.getX() + 0.5, arena.getY(), arena.getZ() + 0.5);
        return "to the ring";
    }

    // ---- the bouts

    static void tick(ServerLevel level) {
        if (BOUTS.isEmpty()) return;
        for (UUID id : List.copyOf(BOUTS.keySet())) {
            Bout b = BOUTS.get(id);
            if (b.town.level != level) continue;
            if (!(level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) || !player.isAlive() || player.level() != level || b.begun && player.distanceToSqr(b.ring) > RING * RING) {
                over(level, id, b, "gone");
                continue;
            }
            if (!b.begun) {
                if (player.distanceToSqr(b.ring) < 9 * 9) {
                    b.begun = true;
                    b.next = level.getGameTime() + 60;
                    b.town.show(b.ring);
                    tell(player, "begin", 1);
                } else if (Minds.day(level) > b.day + 1) BOUTS.remove(id);
                continue;
            }
            if (b.rival == null && level.getGameTime() >= b.next) {
                b.rival = champion(level, b, player);
                if (b.rival == null) {
                    over(level, id, b, "gone");
                    continue;
                }
                tell(player, "round", b.round + 1, b.rival.getDisplayName());
                Chimes.tell(player, Chimes.WHISTLE);
            }
            if (b.rival != null && b.rival.isRemoved()) b.rival = null;
        }
    }

    private static void tell(ServerPlayer player, String key, Object... with) {
        player.sendOverlayMessage(text(key, with).withColor(0xFFE08A));
    }

    /** Somebody worth of the round: about as strong as the player in the second one. */
    @Nullable
    private static Citizen champion(ServerLevel level, Bout b, ServerPlayer player) {
        var dice = level.getRandom();
        int strength = Stat.level(Hero.of(player));
        Race race = dice.nextInt(3) == 0 ? Race.values()[dice.nextInt(Race.values().length)] : b.town.realm.race();
        Guise g = Guise.born(Job.GUARD, race, b.town.realm.faith(), Kind.CITY, dice.nextInt(16), dice.nextLong() | 1);
        Citizen one = Roads.guest(level, b.ring, "champion", g, 4, 8);
        if (one == null) return null;
        double much = 0.6 + b.round * 0.35;
        one.getAttribute(Attributes.MAX_HEALTH).setBaseValue((45 + Math.min(140, strength * 2.2)) * much);
        one.fight.fixed((3 + Math.min(9, strength * 0.12)) * much + 5);
        one.getAttribute(Attributes.ARMOR).setBaseValue(6 + 5 * b.round);
        one.setHealth(one.getMaxHealth());
        one.leaves = level.getGameTime() + 4000;
        one.fight.chase(player);
        return one;
    }

    @Nullable
    private static Bout of(Citizen champion) {
        for (Bout b : BOUTS.values()) if (b.rival == champion) return b;
        return null;
    }

    /** While a bout goes on a blow that goes astray hurts nobody who only looks. */
    static boolean astray(Citizen who, ServerPlayer by) {
        Bout b = BOUTS.get(by.getUUID());
        return b != null && b.begun && b.rival != who && !who.outlaw();
    }

    /** A champion only bleeds for the one they fight. @return what is left of the blow */
    static float struck(Citizen who, @Nullable LivingEntity by, float damage) {
        Bout b = of(who);
        if (b == null || !(by instanceof ServerPlayer player) || BOUTS.get(player.getUUID()) != b) return 0;
        if (who.getHealth() - damage > who.getMaxHealth() * YIELDS) return damage;
        // enough: the point has been made
        b.rival = null;
        b.round++;
        b.next = who.level().getGameTime() + 100;
        who.fight.calm();
        who.act(Act.BOW);
        who.role("traveller");
        who.leaves = who.level().getGameTime() + 160;
        Said.tell(who, Said.pick("tourney.dragon_realms.yield", who.getRandom()));
        if (b.round >= ROUNDS) win((ServerLevel) who.level(), player, b);
        else {
            player.heal(player.getMaxHealth() * 0.4F);
            tell(player, "next", b.round);
            Chimes.tell(player, Chimes.LEARN);
        }
        return 0;
    }

    /** What a champion may take from the player: never the last heart. @return whether the bout ends here */
    static float spares(Citizen champion, ServerPlayer player, float damage) {
        if (player.getHealth() + player.getAbsorptionAmount() - damage > 2) return damage;
        Bout b = of(champion);
        if (b != null) {
            over((ServerLevel) champion.level(), player.getUUID(), b, "lost");
            // on their feet, and out of danger
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 160, 2));
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 160, 3));
        }
        champion.fight.calm();
        champion.act(Act.BOW);
        return Math.max(0, player.getHealth() + player.getAbsorptionAmount() - 2);
    }

    private static void win(ServerLevel level, ServerPlayer player, Bout b) {
        over(level, player.getUUID(), b, "won");
        Law.regard(player, b.town.realm, 12, 100);
        ItemStack prize = Growth.thing("dragon_dungeons:epic_casket|dragon_heroes:golden_rune_3");
        if (!prize.isEmpty()) Wares.give(player, prize);
        Chimes.tell(player, Chimes.CONQUEST);
        b.town.tell(Tidings.tell(level, b.town.realm, Tidings.Sort.TOURNEY, 0, player.getGameProfile().name(), Component.empty(), player.getUUID()), b.ring);
        for (Citizen c : b.town.people()) if (c.distanceToSqr(b.ring) < 900 && c.awake()) {
            c.act(Act.CHEER);
            Minds.like(player, c, 5, "tourney");
        }
    }

    private static void over(ServerLevel level, UUID id, Bout b, String how) {
        BOUTS.remove(id);
        b.town.show(null);
        if (b.rival != null) {
            b.rival.fight.calm();
            b.rival.leaves = level.getGameTime() + 100;
        }
        if (!b.begun || !(level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player)) return;
        DONE.put(id, Minds.day(level));
        int pay = switch (b.round) {
            case 0 -> 0;
            case 1 -> 6;
            case 2 -> 14;
            default -> 32;
        };
        if (pay > 0) Wares.give(player, new ItemStack(Items.EMERALD, pay));
        player.sendSystemMessage(text("over." + how, b.round, pay).withColor(how.equals("won") ? 0xA8E8A0 : 0xC8D8E8));
        Skill.teach(player, "duel", 12 * (b.round + 1));
    }
}
