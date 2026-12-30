package dragonrealms.date;

import dragonrealms.DragonRealms;
import dragonrealms.bond.Bonds;
import dragonrealms.bond.Dear;
import dragonrealms.bond.Soul;
import dragonrealms.bond.Tie;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Minds;
import dragonrealms.people.Talk;
import net.minecraft.commands.Commands;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Comparator;
import java.util.function.BiConsumer;

/** /reino cita ...: to try evenings out with whoever stands closest. */
@EventBusSubscriber(modid = DragonRealms.ID)
final class DateCommand {
    private DateCommand() {
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        var all = Commands.literal("cita");
        for (String place : new String[]{"tavern", "home", "theirs", "wild", "sky"}) for (boolean love : new boolean[]{true, false}) all.then(Commands.literal(place + (love ? "" : "_friend")).executes(c -> near(c.getSource().getPlayerOrException(), place.equals("theirs") || !love, (p, who) -> begin(p, who, place, love))));
        for (Moment.Kind kind : Moment.Kind.values()) all.then(Commands.literal(kind.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> near(c.getSource().getPlayerOrException(), (p, who) -> Moment.begin(p, who, kind))));
        all.then(Commands.literal("dance").executes(c -> near(c.getSource().getPlayerOrException(), Dance::ask)));
        all.then(Commands.literal("asks").executes(c -> near(c.getSource().getPlayerOrException(), (p, who) -> {
            String wish = Invites.wishes(p, who);
            p.sendSystemMessage(Component.literal("wish " + wish));
            if (wish != null) Talk.address(p, who, Invites.asks(p, who, wish));
        })));
        all.then(Commands.literal("day").executes(c -> {
            Whims.day(c.getSource().getPlayerOrException());
            return 1;
        }));
        all.then(Commands.literal("heard").executes(c -> near(c.getSource().getPlayerOrException(), (p, who) -> Dear.mark(Dear.bind(p, Bonds.of(p).meet(who).id), "heard", Dear.day(p)))));
        all.then(Commands.literal("room").executes(c -> near(c.getSource().getPlayerOrException(), true, (p, who) -> {
            for (int n = 5; n >= 2; n--) {
                Venue v = Venue.table(p.level(), Folks.bed(who), 9, n);
                p.sendSystemMessage(Component.literal(who.getName().getString() + " bed " + Folks.bed(who).toShortString() + " for " + n + ": " + (v == null ? "-" : v.sort + " " + v.pos().toShortString() + " seats " + v.seats.size())));
            }
        })));
        all.then(Commands.literal("family").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            for (Citizen who : p.level().getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(60), who -> Folks.mate(p.level(), who) != null)) {
                p.sendSystemMessage(Component.literal(who.getName().getString() + " and " + Folks.mate(p.level(), who).getName().getString()));
                begin(p, who, "theirs", false);
                return 1;
            }
            return 0;
        }));
        all.then(Commands.literal("wedding").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            var ahead = p.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, p.getYRot()).scale(3));
            Citizen priest = Folks.put(p.level(), dragonrealms.people.Guise.born(dragonrealms.realm.Job.PRIEST, dragonheroes.Race.HUMAN, dragonrealms.realm.Faith.CATHOLIC, dragonrealms.realm.Kind.TOWN, 5, p.getRandom().nextLong() | 1), ahead, p.getYRot() + 180);
            Talk.address(p, priest, Talk.Answer.say(Component.literal("...")));
            return 1;
        }));
        all.then(Commands.literal("off").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (Dates.in(p) instanceof Scene s) s.broken(null);
            if (Dates.of(p.level()).plan(p) instanceof Plan plan) Dates.of(p.level()).drop(plan);
            return 1;
        }));
        all.then(Commands.literal("tell").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Plan plan = Dates.of(p.level()).plan(p);
            Scene scene = Dates.in(p);
            p.sendSystemMessage(Component.literal("plan " + (plan == null ? "-" : plan.place + " " + plan.state + " day " + plan.day + " hour " + plan.hour + " at " + plan.at.pos().toShortString() + " love " + plan.love) + " scene " + (scene == null ? "-" : scene.getClass().getSimpleName() + " t" + scene.t + " props " + scene.props.count()) + " clock " + Plan.clock(p.level()) + " hour " + Folks.hour(p.level())));
            for (var e : Bonds.of(p).ties(p.getUUID()).entrySet()) {
                Soul s = Bonds.of(p).soul(e.getKey());
                Tie t = e.getValue();
                if (s != null) p.sendSystemMessage(Component.literal(s.name() + " " + s.life + " " + s.outing + " " + t.stage + " love " + t.love + " like " + Minds.own(p, s.id) + " quarrel " + t.quarrel + " " + t.past + " " + s.memories));
            }
            return 1;
        }));
        event.getDispatcher().register(Commands.literal("reino").requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(all));
    }

    private static void begin(ServerPlayer p, Citizen who, String place, boolean love) {
        switch (place) {
            case "wild", "sky" -> {
                Venue view = Venue.view(p.level(), p.blockPosition(), place.equals("sky"), Folks.hour(p.level()));
                p.sendSystemMessage(Component.literal("view " + (view == null ? null : view.pos().toShortString())));
                if (view == null) return;
                Soul soul = Bonds.of(p).meet(who);
                Plan plan = new Plan(p.getUUID(), soul.id, place, "", GlobalPos.of(p.level().dimension(), view.pos()), Plan.today(p.level()), Folks.hour(p.level()), love, false, false, "set");
                Dates.of(p.level()).add(plan);
                Dates.start(p, plan, soul);
            }
            case "tavern" -> {
                var realm = dragonrealms.realm.Realms.of(p.level()).at(p.position());
                var all = realm == null ? java.util.List.<net.minecraft.core.BlockPos>of() : Folks.taverns(p.level(), realm, p.position());
                Invites.agree(p, who, place, GlobalPos.of(p.level().dimension(), all.isEmpty() ? p.blockPosition() : Venue.tavern(p.level(), all, 90)), love, false, false);
            }
            case "theirs" -> Invites.agree(p, who, place, GlobalPos.of(p.level().dimension(), Folks.bed(who)), love, !love, true);
            default -> Invites.agree(p, who, place, GlobalPos.of(p.level().dimension(), p.blockPosition()), love, false, false);
        }
    }

    private static int near(ServerPlayer p, BiConsumer<ServerPlayer, Citizen> what) {
        return near(p, false, what);
    }

    /** @param home rather somebody who lives there than one of those who go with the player */
    private static int near(ServerPlayer p, boolean home, BiConsumer<ServerPlayer, Citizen> what) {
        return p.level().getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(24), c -> c.guise().age() == dragonrealms.people.Age.ADULT && !c.outlaw()).stream().min(Comparator.comparingDouble(c -> c.distanceToSqr(p) + (home && c.bonded() ? 10000 : 0))).map(c -> {
            what.accept(p, c);
            return 1;
        }).orElse(0);
    }
}
