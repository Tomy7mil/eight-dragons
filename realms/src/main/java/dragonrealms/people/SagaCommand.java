package dragonrealms.people;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dragonheroes.Race;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.saga.Arm;
import dragonrealms.saga.Bouts;
import dragonrealms.saga.Craft;
import dragonrealms.saga.Feats;
import dragonrealms.saga.Knack;
import dragonrealms.saga.Saga;
import dragonrealms.saga.Sagas;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** /reino saga ...: to see in a moment what would take the people weeks. */
@EventBusSubscriber(modid = DragonRealms.ID)
final class SagaCommand {
    private SagaCommand() {
    }

    private interface Do {
        String on(ServerPlayer player, ServerLevel level, Citizen who);
    }

    @Nullable
    private static Citizen near(ServerPlayer player) {
        return player.level().getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(16), c -> c.isAlive()).stream().min(Comparator.comparingDouble(c -> {
            Vec3 way = c.getEyePosition().subtract(player.getEyePosition());
            return way.length() * (1.6 - way.normalize().dot(player.getLookAngle()));
        })).orElse(null);
    }

    private static int with(CommandSourceStack source, Do what) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Citizen who = near(player);
        String line = who == null ? "nobody here" : who.guise().name() + ": " + what.on(player, player.level(), who);
        source.sendSuccess(() -> Component.literal(line), false);
        return who == null ? 0 : 1;
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        var saga = Commands.literal("saga").executes(c -> with(c.getSource(), (_, _, who) -> tell(who)));
        saga.then(Commands.literal("level").then(Commands.argument("level", IntegerArgument.integer(1, Saga.MOST)).executes(c -> with(c.getSource(), (player, level, who) -> {
            int n = IntegerArgument.getInteger(c, "level");
            if (who.bond() != null) Sagas.of(level.getServer(), who.bond());
            Sagas.of(level.getServer()).set(who.soul(), who.guise(), n);
            who.strengthen();
            who.setHealth(who.getMaxHealth());
            return tell(who);
        }))));
        saga.then(Commands.literal("earn").then(Commands.argument("much", IntegerArgument.integer(1, 10000)).executes(c -> with(c.getSource(), (_, _, who) -> {
            Sagas.earn(who, who.saga().calling(), IntegerArgument.getInteger(c, "much"));
            return tell(who);
        }))));
        var feat = Commands.literal("feat");
        for (Knack k : Knack.FEATS) feat.then(Commands.literal(k.id()).executes(c -> with(c.getSource(), (player, level, who) -> {
            LivingEntity target = level.getEntitiesOfClass(LivingEntity.class, who.getBoundingBox().inflate(16), e -> e != who && e.isAlive() && !(e instanceof Citizen) && !(e instanceof ServerPlayer)).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(who))).orElse(player);
            shows.add(new Show(who, new Feats(who), target));
            shows.getLast().feats.show(level, k, target);
            return k.id() + " at " + target.getName().getString();
        })));
        saga.then(feat);
        var arm = Commands.literal("arm");
        for (Arm a : Arm.values()) arm.then(Commands.literal(a.key()).executes(c -> with(c.getSource(), (_, _, who) -> {
            who.wield(net.minecraft.world.entity.EquipmentSlot.MAINHAND, dragonrealms.saga.Outfit.common(a));
            return a.key();
        })));
        saga.then(arm);
        for (Yard.Sort sort : Yard.Sort.values()) saga.then(Commands.literal(sort.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> {
            ServerPlayer player = c.getSource().getPlayerOrException();
            var realm = dragonrealms.realm.Realms.of(player.level()).at(player.position());
            if (realm == null) return 0;
            Town town = Town.of(player.level(), realm);
            boolean done = town.yard.begin(player.level(), sort);
            c.getSource().sendSuccess(() -> Component.literal((done ? "begins: " : "nobody for it. ") + town.yard.story()), false);
            return done ? 1 : 0;
        }));
        saga.then(Commands.literal("scenes").executes(c -> {
            ServerPlayer player = c.getSource().getPlayerOrException();
            var realm = dragonrealms.realm.Realms.of(player.level()).at(player.position());
            if (realm != null) c.getSource().sendSuccess(() -> Component.literal(Town.of(player.level(), realm).yard.story()), false);
            return 1;
        }));
        saga.then(Commands.literal("watch").executes(c -> {
            ServerPlayer player = c.getSource().getPlayerOrException();
            var realm = dragonrealms.realm.Realms.of(player.level()).at(player.position());
            Vec3 at = realm == null ? null : Town.of(player.level(), realm).yard.where();
            if (at == null) return 0;
            for (int i = 0; i < 24; i++) {
                double turn = i * 0.7;
                net.minecraft.core.BlockPos p = net.minecraft.core.BlockPos.containing(at.x + Math.cos(turn) * (3.5 + i % 3), at.y + 0.5, at.z + Math.sin(turn) * (3.5 + i % 3));
                Vec3 eye = Vec3.atBottomCenterOf(p).add(0, 1.6, 0);
                if (!Room.free(player.level(), p) || !Room.free(player.level(), p.above()) || player.level().clip(new net.minecraft.world.level.ClipContext(eye, at.add(0, 1, 0), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
                player.teleportTo(player.level(), p.getX() + 0.5, p.getY(), p.getZ() + 0.5, java.util.Set.of(), (float) Math.toDegrees(Math.atan2(at.z - eye.z, at.x - eye.x)) - 90, 14, true);
                return 1;
            }
            return 0;
        }));
        saga.then(Commands.literal("arms").executes(c -> {
            // one of each, side by side
            ServerPlayer player = c.getSource().getPlayerOrException();
            int i = 0;
            for (Arm a : Arm.values()) {
                net.minecraft.world.item.ItemStack stack = dragonrealms.saga.Outfit.common(a);
                if (stack.isEmpty()) continue;
                Citizen one = PeopleCommand.put(player.level(), Guise.born(Job.HUNTER, Race.HUMAN, Faith.OLD, Kind.TOWN, 5, 7919L * i + 1), player.position().add((i % 8 - 3.5) * 1.7, 0, 4 + i / 8 * 2.4), 180);
                one.setNoAi(true);
                one.wield(net.minecraft.world.entity.EquipmentSlot.MAINHAND, stack);
                i++;
            }
            return i;
        }));
        saga.then(Commands.literal("bout").executes(c -> with(c.getSource(), (player, _, who) -> "bout " + Bouts.begin(who, player))));
        saga.then(Commands.literal("places").executes(c -> {
            ServerPlayer player = c.getSource().getPlayerOrException();
            var realm = dragonrealms.realm.Realms.of(player.level()).at(player.position());
            if (realm == null) return 0;
            var all = new java.util.TreeMap<Integer, Integer>();
            var arms = new java.util.TreeMap<String, Integer>();
            for (Citizen w : Town.of(player.level(), realm).people()) {
                all.merge(w.saga().level() / 5 * 5, 1, Integer::sum);
                arms.merge(w.saga().gear(4).isEmpty() ? w.job() + " " + w.saga().arms().id() : Arm.of(w.fights() ? w.getMainHandItem() : w.saga().gear(4)).key(), 1, Integer::sum);
            }
            c.getSource().sendSuccess(() -> Component.literal("levels " + all + " arms " + arms), false);
            return 1;
        }));
        saga.then(Commands.literal("duel").then(Commands.argument("pairs", IntegerArgument.integer(1, 60)).executes(c -> duel(c.getSource(), IntegerArgument.getInteger(c, "pairs")))));
        event.getDispatcher().register(Commands.literal("reino").requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(saga));
    }

    private static String tell(Citizen who) {
        Saga s = who.saga();
        StringBuilder all = new StringBuilder("level " + s.level() + " of " + s.ceiling() + " +" + Math.round(s.progress() * 100) + "% " + who.job().id() + " calling " + s.calling().id() + " arms " + s.arms().id() + " points " + s.points() + " hp " + Math.round(who.getHealth()) + "/" + Math.round(who.getMaxHealth())
                + " blow " + Math.round(who.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 10) / 10F + "/" + Math.round(Folks.blow(who) * 10) / 10F + " armor " + Math.round(who.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR)) + " |");
        for (Craft craft : Craft.values()) if (s.skill(craft) > 0) all.append(' ').append(craft.id()).append('=').append(s.skill(craft));
        all.append(" |");
        for (Knack k : Knack.values()) if (s.rank(k) > 0) all.append(' ').append(k.id()).append(s.rank(k));
        all.append(" |");
        for (int i = 0; i < Saga.GEAR; i++) if (!s.gear(i).isEmpty()) all.append(' ').append(dragonrealms.bond.Arms.path(s.gear(i))).append(s.gift(i) ? "(gift)" : s.owns(i) ? "(own)" : "");
        return all.toString();
    }

    // ---- feats without a fight

    private record Show(Citizen who, Feats feats, LivingEntity target) {
    }

    private static final List<Show> shows = new ArrayList<>();

    // ---- are the two churches equals?

    private record Pair(Citizen light, Citizen dark, long since) {
    }

    private static final List<Pair> pairs = new ArrayList<>();
    private static int light, dark, neither;

    /** So many guards of one church against as many of the other, two and two, on whatever ground there is. */
    private static int duel(CommandSourceStack source, int many) {
        ServerLevel level = source.getLevel();
        light = dark = neither = 0;
        for (int i = 0; i < many; i++) {
            Vec3 at = source.getPosition().add((i % 8 - 4) * 14, 0, 8 + i / 8 * 14);
            Citizen[] two = new Citizen[2];
            for (int k = 0; k < 2; k++) {
                Vec3 there = at.add(k * 5, 0, 0);
                there = new Vec3(there.x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, net.minecraft.core.BlockPos.containing(there)), there.z);
                two[k] = PeopleCommand.put(level, Guise.born(Job.GUARD, Race.HUMAN, k == 0 ? Faith.CATHOLIC : Faith.SATANIC, Kind.CITY, 5, level.getRandom().nextLong() | 1), there, 0);
                two[k].cause = "duel" + i + "." + k;
            }
            pairs.add(new Pair(two[0], two[1], level.getGameTime()));
            two[0].fight.defend(two[1], 6000);
            two[1].fight.defend(two[0], 6000);
        }
        return many;
    }

    @SubscribeEvent
    static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        shows.removeIf(s -> {
            if (!s.who.isAlive() || s.who.level() != level && !s.who.isRemoved()) return s.who.isRemoved() || !s.who.isAlive();
            s.feats.linger(level);
            if (!s.feats.busy()) return s.who.tickCount % 200 == 0;
            s.feats.tick(level, s.target, s.who.distanceTo(s.target), true);
            return false;
        });
        if (pairs.isEmpty()) return;
        int before = pairs.size();
        pairs.removeIf(p -> {
            if (p.light.level() != level) return false;
            boolean a = p.light.isAlive(), b = p.dark.isAlive();
            if (a && b && level.getGameTime() % 40 == 0) {
                if (p.light.fight.target() != p.dark) p.light.fight.defend(p.dark, 6000);
                if (p.dark.fight.target() != p.light) p.dark.fight.defend(p.light, 6000);
            }
            if (a && b && level.getGameTime() - p.since < 6000) return false;
            if (a && b) neither++;
            else if (a) light++;
            else dark++;
            p.light.discard();
            p.dark.discard();
            return true;
        });
        if (before != pairs.size() && pairs.isEmpty()) level.getServer().getPlayerList().broadcastSystemMessage(Component.literal("duels: light " + light + ", dark " + dark + ", neither " + neither), false);
    }

    @SubscribeEvent
    static void stop(ServerStoppedEvent event) {
        shows.clear();
        pairs.clear();
    }
}
