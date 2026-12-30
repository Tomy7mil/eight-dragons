package dragonrealms.bond;

import dragonrealms.DragonRealms;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Guise;
import dragonrealms.people.Minds;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonheroes.Race;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Comparator;
import java.util.function.BiConsumer;

/** /reino band ...: to try friends and companions without years of friendship. */
@EventBusSubscriber(modid = DragonRealms.ID)
final class BondCommand {
    private static long last;

    private BondCommand() {
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        var band = Commands.literal("band");
        band.then(Commands.literal("join").executes(c -> near(c.getSource(), (p, who) -> Band.join(p, who, 0, 0, false))));
        band.then(Commands.literal("like").then(Commands.argument("points", IntegerArgument.integer(-100, 100)).executes(c -> near(c.getSource().getPlayerOrException(), true, (p, who) -> Minds.like(p, who.soul(), IntegerArgument.getInteger(c, "points"), "command" + p.tickCount)))));
        band.then(Commands.literal("pack").then(Commands.argument("which", IntegerArgument.integer(1)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            var those = Bonds.of(p).band(p.getUUID());
            int which = IntegerArgument.getInteger(c, "which") - 1;
            if (which < those.size() && those.get(which).body instanceof Companion mate) PackMenu.open(p, mate);
            return 1;
        })));
        band.then(Commands.literal("all").executes(c -> all(c.getSource(), (p, soul) -> tell(p, soul))));
        band.then(Commands.literal("leave").executes(c -> all(c.getSource(), (p, soul) -> Band.leave(p.level(), soul, "bye"))));
        band.then(Commands.literal("well").executes(c -> all(c.getSource(), (p, soul) -> {
            soul.hurt = soul.hurt > 0 ? 1 : 0;
            if (soul.body instanceof Companion body) {
                if (body.down()) body.help(p, 100);
                body.setHealth(body.getMaxHealth());
            }
        })));
        band.then(Commands.literal("fall").executes(c -> all(c.getSource(), (p, soul) -> {
            if (soul.body instanceof Companion body) body.die(p.damageSources().generic());
        })));
        band.then(Commands.literal("level").then(Commands.argument("level", IntegerArgument.integer(1, Soul.MOST_LEVEL)).executes(c -> all(c.getSource(), (p, soul) -> {
            dragonrealms.saga.Sagas.of(p.level().getServer(), soul);
            dragonrealms.saga.Sagas.of(p.level().getServer()).set(soul.id, soul.guise, IntegerArgument.getInteger(c, "level"));
            if (soul.body instanceof Companion body) {
                body.strengthen();
                body.setHealth(body.getMaxHealth());
            }
        }))));
        band.then(Commands.literal("wed").executes(c -> near(c.getSource().getPlayerOrException(), true, (p, who) -> {
            Bonds bonds = Bonds.of(p);
            Tie tie = bonds.bind(p.getUUID(), bonds.meet(who).id);
            tie.stage = Tie.Stage.MARRIED;
            tie.since = Friendship.day(p);
            tie.love = 90;
        })));
        band.then(Commands.literal("love").executes(c -> near(c.getSource().getPlayerOrException(), true, (p, who) -> {
            Tie tie = Bonds.of(p).bind(p.getUUID(), Bonds.of(p).meet(who).id);
            tie.love = Math.min(100, tie.love + 30);
            tie.since -= 3;
            p.sendSystemMessage(Component.literal(who.getName().getString() + " " + tie.stage + " love " + tie.love));
        })));
        band.then(Commands.literal("talk").executes(c -> near(c.getSource().getPlayerOrException(), true, Folks::talk)).then(Commands.argument("which", IntegerArgument.integer(0)).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            int i = 0;
            for (Soul soul : Bonds.of(p).souls()) if (soul.life != Soul.Life.SPOT && i++ == IntegerArgument.getInteger(c, "which") && soul.body != null) {
                if (soul.body instanceof Companion body) Folks.talk(p, body);
                else if (soul.body instanceof Child child) Nursery.open(p, child);
            }
            return i;
        })));
        // what they would come up with by themselves some day
        var tries = Commands.literal("try");
        tries.then(Commands.literal("race").executes(c -> mate(c.getSource(), (p, who) -> {
            var goal = Ideas.goal(p, who);
            if (goal != null) Ideas.race(p, who, goal);
        })));
        tries.then(Commands.literal("camp").executes(c -> mate(c.getSource(), (p, who) -> Ideas.camp(p, who))));
        tries.then(Commands.literal("idea").executes(c -> mate(c.getSource(), (p, who) -> Ideas.propose(p, who, p.level().getGameTime()))));
        tries.then(Commands.literal("talk").executes(c -> mate(c.getSource(), (p, who) -> Band.near(p, 20).stream().filter(o -> o != who).findFirst().ifPresent(o -> Scenes.play(p.level(), who, o, p)))));
        tries.then(Commands.literal("eyes").executes(c -> mate(c.getSource(), (p, who) -> Eyes.clear())));
        band.then(tries);
        band.then(Commands.literal("other").executes(c -> {
            last = 0;
            return near(c.getSource().getPlayerOrException(), false, Folks::talk);
        }));
        band.then(Commands.literal("house").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            var realm = dragonrealms.realm.Realms.of(p.level()).at(p.position());
            if (realm == null) return 0;
            var homes = dragonrealms.build.Homes.free(p.level(), realm);
            for (var h : homes) p.sendSystemMessage(Component.literal(h.index() + " " + h.size() + " " + h.price() + " door " + h.door().toShortString() + " inside " + h.inside().toShortString() + " beds " + h.beds().size()));
            if (!homes.isEmpty()) Deeds.offer(p, realm, homes.getFirst().index());
            return homes.size();
        }));
        band.then(Commands.literal("born").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (var e : java.util.List.copyOf(Bonds.of(p).ties(p.getUUID()).entrySet())) if (Nursery.expecting(e.getValue()) >= 0) {
                // the wait is over: the basket says so
                e.getValue().past.removeIf(s -> s.startsWith(Nursery.WISH));
                e.getValue().past.add(Nursery.WISH + Math.max(0, Friendship.day(p) - Nursery.waits()));
            }
            return 1;
        }));
        band.then(Commands.literal("grow").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (Soul soul : Bonds.of(p).souls()) if (soul.birth != null) soul.birth.day -= BondConfig.AGE.get();
            Nursery.grow(p.level().getServer());
            return 1;
        }));
        for (Job job : Job.values()) band.then(Commands.literal(job.id()).executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            var dice = p.getRandom();
            Citizen who = Folks.put(p.level(), Guise.born(job, Race.values()[dice.nextInt(Race.values().length)], Faith.OLD, Kind.TOWN, dice.nextLong(), dice.nextLong() | 1), p.position(), p.getYRot());
            return Band.join(p, who, 0, 0, false) ? 1 : 0;
        }));
        event.getDispatcher().register(Commands.literal("reino").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(band));
    }

    private static void tell(ServerPlayer p, Soul soul) {
        Companion body = soul.body instanceof Companion b ? b : null;
        p.sendSystemMessage(Component.literal(soul.name() + " " + soul.life + " " + soul.order + " " + soul.stance + " lv" + soul.level + " xp" + soul.xp + (body == null ? " no body, at " + soul.at : " at " + body.blockPosition().toShortString() + " hp " + Math.round(body.getHealth()) + "/" + Math.round(body.getMaxHealth()) + " "
                + body.battle.style() + " target=" + (body.battle.target() == null ? "-" : body.battle.target().getName().getString()) + " task=" + body.chores.task() + " far=" + Math.round(body.distanceTo(p)) + " stuck=" + body.stride.stuck()) + " likes=" + Minds.own(p, soul.id)));
    }

    private static int near(CommandSourceStack source, BiConsumer<ServerPlayer, Citizen> what) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return near(source.getPlayerOrException(), false, what);
    }

    private static int near(ServerPlayer p, boolean mates, BiConsumer<ServerPlayer, Citizen> what) {
        // the one from the last time, as long as they are around
        return p.level().getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(24), c -> mates || !c.bonded()).stream().min(Comparator.comparingDouble(c -> c.soul() == last ? -1 : c.distanceToSqr(p))).map(c -> {
            last = c.soul();
            what.accept(p, c);
            return 1;
        }).orElse(0);
    }

    private static int all(CommandSourceStack source, BiConsumer<ServerPlayer, Soul> what) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = source.getPlayerOrException();
        var band = Bonds.of(p).band(p.getUUID());
        band.forEach(soul -> what.accept(p, soul));
        return band.size();
    }

    private static int mate(net.minecraft.commands.CommandSourceStack source, java.util.function.BiConsumer<net.minecraft.server.level.ServerPlayer, Companion> what) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player = source.getPlayerOrException();
        var all = Band.near(player, 30);
        if (all.isEmpty()) return 0;
        Quips.clear();
        what.accept(player, all.getFirst());
        return 1;
    }
}
