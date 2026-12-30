package dragonrealms.people;

import dragonheroes.Chimes;
import dragonheroes.Traits;
import dragonheroes.Vocation;
import dragonrealms.DragonRealms;
import dragonrealms.build.Districts;
import dragonrealms.crime.Errand;
import dragonrealms.crime.Errands;
import dragonrealms.crime.Law;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Those who live under the cities. In their hall, off the sewer, there is one who gives work, one who buys what nobody has seen, and some who are resting.
 * They come when a player does. One gets in with a trade for it, with a favour done to a thief, or with money; and from there one rises by stealing without being seen.
 */
public final class Guild {
    /** points needed for every rank after the first */
    private static final int[] NEEDS = {0, 40, 120, 280};
    static final int RANKS = NEEDS.length;
    private static final int ENTRY = 10, TRIBUTE = 8, EVERY = 3;

    /** by the centre of the place: who is in the hall now */
    private static final Map<BlockPos, List<Citizen>> HALLS = new HashMap<>();

    private Guild() {
    }

    static void clear() {
        HALLS.clear();
    }

    private static MutableComponent text(String key, Object... with) {
        return Component.translatable("guild." + DragonRealms.ID + "." + key, with);
    }

    private static Component any(Citizen who, String key, Object... with) {
        String k = "guild." + DragonRealms.ID + "." + key;
        int n = Said.count(k);
        return Component.translatable(n == 0 ? k : k + "." + who.getRandom().nextInt(n), with);
    }

    private static Identifier id(String path) {
        return DragonRealms.id("guild/" + path);
    }

    // ---- who is there

    /** Once in a while, for a place that is awake: the hall fills when somebody comes down, and empties again. */
    static void tick(ServerLevel level, Town town) {
        BlockPos centre = town.realm.centre(), den = Districts.den(town.realm);
        if (den == null) return;
        List<Citizen> here = HALLS.get(centre);
        boolean near = false;
        for (ServerPlayer player : level.players()) near |= !player.isSpectator() && den.distToCenterSqr(player.position()) < 40 * 40 && Math.abs(player.getY() - den.getY()) < 12;
        if (here != null) {
            here.removeIf(net.minecraft.world.entity.Entity::isRemoved);
            if (near) return;
            for (Citizen c : here) c.discard();
            HALLS.remove(centre);
            return;
        }
        if (!near) return;
        Room hall = Room.look(level, den, 15);
        if (hall.floor.size() < 40) return;
        List<Citizen> all = new ArrayList<>();
        // the counter is at the far end; the one who gives work sits by the fire
        BlockPos far = hall.floor.stream().max(java.util.Comparator.comparingDouble(p -> {
            int x = Math.abs(p.getX() - den.getX()), z = Math.abs(p.getZ() - den.getZ());
            return Math.max(x, z) - 2 * Math.min(x, z);
        })).orElse(den);
        put(level, town, all, "fence", 1, Vec3.atBottomCenterOf(far), Act.COUNT);
        BlockPos fire = hall.floor.stream().filter(p -> Math.min(Math.abs(p.getX() - den.getX()), Math.abs(p.getZ() - den.getZ())) == 2 && Math.max(Math.abs(p.getX() - den.getX()), Math.abs(p.getZ() - den.getZ())) == 2).findFirst().orElse(den);
        put(level, town, all, "master", 2, Vec3.atBottomCenterOf(fire), Act.LEAN);
        for (int i = 0; i < 3; i++) put(level, town, all, "rogue", 3 + i, Vec3.atBottomCenterOf(hall.floor.get(level.getRandom().nextInt(hall.floor.size()))), new Act[]{Act.LEAN, Act.CARVE, Act.IDLE}[i]);
        HALLS.put(centre, all);
    }

    private static void put(ServerLevel level, Town town, List<Citizen> all, String role, int number, Vec3 at, Act act) {
        long seed = town.realm.seed() * 131 + number * 7919L | 1;
        Guise g = Guise.born(dragonrealms.realm.Job.HUNTER, number % 2 == 0 ? town.realm.race() : dragonheroes.Race.HUMAN, dragonrealms.realm.Faith.OLD, dragonrealms.realm.Kind.TOWN, 5, seed);
        Citizen one = Roads.guest(level, at, role, g, 0, 1);
        if (one == null) return;
        one.leaves = Long.MAX_VALUE;
        one.routine.stands(act);
        all.add(one);
    }

    // ---- what one is to them

    public static int rank(ServerPlayer player) {
        int points = Thieves.points(player);
        if (points < 0) return 0;
        int rank = 1;
        while (rank < RANKS && points >= NEEDS[rank]) rank++;
        return rank;
    }

    /** Something has changed hands and nobody has seen it. */
    public static void stole(ServerPlayer player, float worth) {
        int before = rank(player);
        if (before > 0) points(player, Math.max(1, Math.round(Math.min(20, worth))), before);
        Errands.stolen(player, Math.max(1, Math.round(worth)));
    }

    private static void points(ServerPlayer player, int more, int before) {
        Thieves.points(player, Thieves.points(player) + more);
        int now = rank(player);
        if (now <= before) return;
        player.sendSystemMessage(text("risen", text("rank." + now), text("rank." + now + ".perk")).withColor(0xA8E8C8));
        Chimes.tell(player, Chimes.TRUST_UP);
    }

    // ---- what they say

    static void register() {
        Talk.opener(2, (player, who) -> switch (who.role()) {
            case "master" -> master(player, who);
            case "fence" -> rank(player) > 0 ? Answer.say(any(who, "fence.hello")) : Answer.bye(any(who, "fence.no"));
            case "rogue" -> rank(player) > 0 ? Answer.say(any(who, "rogue.hello")) : Answer.bye(any(who, "rogue.no"));
            default -> null;
        });
        Talk.options(Topic.HELP, 7, (player, who) -> {
            if (!who.role().equals("master") || rank(player) == 0) return List.of();
            List<Choice> all = new ArrayList<>();
            int rank = rank(player);
            all.add(new Choice(id("rank"), text("ask.rank"), null, true, () -> Answer.say(rank >= RANKS ? text("top", text("rank." + rank)) : text("rank.said", text("rank." + rank), Thieves.points(player), NEEDS[rank], text("rank." + (rank + 1) + ".perk")))).now(50));
            Errand job = Errands.guild(player);
            if (job == null) all.add(new Choice(id("job"), text("ask.job"), null, true, () -> {
                Errand e = Errands.lift(player, who.getRandom(), rank);
                return Answer.say(e == null ? text("job.full") : text("job.said", e.need()));
            }).now(80));
            else if (job.over()) all.add(new Choice(id("paid"), text("ask.pay"), null, true, () -> {
                int pay = 6 + job.need() / 3 + 4 * rank;
                Errands.drop(player, job);
                Wares.give(player, new ItemStack(Items.EMERALD, pay));
                Chimes.tell(player, Chimes.COINS);
                points(player, 15 + 5 * rank, rank);
                Skill.teach(player, "steal", 25);
                return Answer.say(text("job.paid", pay));
            }).now(95));
            else all.add(new Choice(id("job"), text("ask.how"), null, true, () -> Answer.say(text("job.left", job.done(), job.need()))).now(80));
            if (rank >= RANKS && Thieves.tribute(player, EVERY)) all.add(new Choice(id("tribute"), text("ask.tribute"), Component.translatable("talk." + DragonRealms.ID + ".emeralds", TRIBUTE), true, () -> {
                Thieves.tributePaid(player);
                Wares.give(player, new ItemStack(Items.EMERALD, TRIBUTE));
                Chimes.tell(player, Chimes.COINS);
                return Answer.say(text("tribute.said"));
            }).now(93));
            return all;
        });
    }

    /** The door is shut to strangers, but there are three keys. */
    private static Answer master(ServerPlayer player, Citizen who) {
        if (rank(player) > 0) return Answer.say(any(who, "master.hello", text("rank." + rank(player))));
        boolean trade = Traits.vocation(player) == Vocation.ROGUE, favour = Thieves.favoured(player);
        List<Choice> all = new ArrayList<>();
        Runnable in = () -> {
            Thieves.points(player, 0);
            Chimes.tell(player, Chimes.TRUST_UP);
            player.sendSystemMessage(text("risen", text("rank.1"), text("rank.1.perk")).withColor(0xA8E8C8));
        };
        if (trade || favour) all.add(new Choice(id("join"), text(trade ? "join.trade" : "join.favour"), null, true, () -> {
            in.run();
            return Answer.say(any(who, "joined"));
        }));
        else all.add(new Choice(id("join"), text("join.pay"), Component.translatable("talk." + DragonRealms.ID + ".emeralds", ENTRY), Law.affords(player, ENTRY), () -> {
            if (!Wares.pay(player, ENTRY)) return Answer.nothing();
            in.run();
            return Answer.say(any(who, "joined"));
        }));
        all.add(new Choice(id("no"), text("join.no"), null, true, () -> Answer.bye(any(who, "seen"))));
        return Answer.ask(any(who, "master.ask"), all);
    }
}
