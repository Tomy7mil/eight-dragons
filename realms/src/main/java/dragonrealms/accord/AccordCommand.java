package dragonrealms.accord;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dragonrealms.DragonRealms;
import dragonrealms.accord.Fortunes.Fortune;
import dragonrealms.people.Fray;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import dragonrealms.roam.Purpose;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.commands.CommandPermissionLevels;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;
import java.util.Locale;

/** /reino accord: how the places around stand with each other, and ways to make happen what would take days. */
@EventBusSubscriber(modid = DragonRealms.ID)
final class AccordCommand {
    private AccordCommand() {
    }

    private interface Look {
        String see(ServerLevel level, Fortunes all, Fortune here, Fortune other);
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        var accord = Commands.literal("accord").executes(c -> with(c.getSource(), (level, all, _, _) -> story(level, all)));
        accord.then(Commands.literal("days").then(Commands.argument("how_many", IntegerArgument.integer(1, 60)).executes(c -> with(c.getSource(), (level, all, _, _) -> {
            for (int i = 0; i < IntegerArgument.getInteger(c, "how_many"); i++) {
                Courts.day(level, all, ++all.day);
                for (Fortunes.Journey j : List.copyOf(all.journeys)) if (j.party < 0) Courts.arrive(level, all, j, level.getRandom().nextInt(9) > 0, j.many);
            }
            return story(level, all);
        }))));
        for (Reason why : Reason.values()) accord.then(Commands.literal("happen").then(Commands.literal(why.name().toLowerCase(Locale.ROOT)).executes(c -> with(c.getSource(), (level, all, here, other) -> {
            Courts.happened(level, all, here, other, why, "", Heralds.day(level));
            return line(level, here, other);
        }))));
        accord.then(Commands.literal("war").executes(c -> with(c.getSource(), (level, _, here, other) -> {
            Wars.begin(level, here, other, Reason.BORDER, Heralds.day(level));
            return line(level, here, other);
        })));
        accord.then(Commands.literal("peace").executes(c -> with(c.getSource(), (level, _, here, other) -> {
            Wars.peace(level, here, other, Wars.Terms.TRIBUTE, null);
            return line(level, here, other);
        })));
        accord.then(Commands.literal("fray").executes(c -> with(c.getSource(), (level, _, here, other) -> {
            if (Accords.of(level).war(here.realm, other.realm) == null) Wars.begin(level, here, other, Reason.BORDER, Heralds.day(level));
            return "fray: " + Fray.begin(level, other.realm, here.realm, null, 5);
        })));
        for (String what : new String[]{"trade", "envoy", "aid", "refugees", "lost"}) accord.then(Commands.literal(what).executes(c -> with(c.getSource(), (level, all, here, other) -> {
            if (what.equals("refugees")) dragonrealms.people.Arrivals.refugees(level, other.realm, here.realm);
            else {
                var j = new Fortunes.Journey(-1, other.realm.centre(), here.realm.centre(), what.equals("trade") || what.equals("lost") ? Purpose.TRADE : Purpose.ENVOY, 3, 0, what.equals("aid") ? "aid" : "");
                all.journeys.add(j);
                Courts.arrive(level, all, j, !what.equals("lost"), 3);
            }
            return line(level, here, other);
        })));
        accord.then(Commands.literal("peers").executes(c -> with(c.getSource(), (level, _, here, other) -> line(level, here, other))));
        accord.then(Commands.literal("coming").executes(c -> with(c.getSource(), (level, all, here, other) -> {
            if (Accords.of(level).war(here.realm, other.realm) == null) Wars.begin(level, here, other, Reason.BORDER, Heralds.day(level));
            all.journeys.add(new Fortunes.Journey(-1, other.realm.centre(), here.realm.centre(), Purpose.WAR, 5, level.getGameTime() + 6000, ""));
            return other.realm.name() + " is coming";
        })));
        for (int wealth : new int[]{15, 50, 90}) accord.then(Commands.literal("wealth" + wealth).executes(c -> with(c.getSource(), (level, _, here, _) -> {
            here.wealth = wealth;
            here.stock[0] = here.stock[1] = wealth;
            dragonrealms.people.Town.of(level, here.realm).dress();
            return here.realm.name() + " " + wealth;
        })));
        accord.then(Commands.literal("fight").executes(c -> with(c.getSource(), (_, _, here, _) -> Fray.at(here.realm) instanceof Fray f ? f.story() : "nobody fights here")));
        event.getDispatcher().register(Commands.literal("reino").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(accord));
    }

    private static int with(CommandSourceStack source, Look look) throws CommandSyntaxException {
        ServerLevel level = source.getLevel();
        Fortunes all = Fortunes.of(level);
        Realm realm = Realms.of(level).at(source.getPosition());
        Fortune here = realm == null ? all.places().stream().findFirst().orElse(null) : all.meet(realm, true);
        if (here == null) return 0;
        Fortune other = all.close(here).stream().findFirst().orElse(null);
        if (other == null) {      // somebody to try things out with
            Realm tale = new Realm(dragonrealms.realm.Kind.TOWN, dragonheroes.Race.ORC, dragonrealms.realm.Faith.OLD, here.realm.centre().offset(700, 0, 300), 77);
            other = all.meet(tale, false);
        }
        String text = look.see(level, all, here, other);
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static String line(ServerLevel level, Fortune a, Fortune b) {
        Accords accords = Accords.of(level);
        return a.realm.name() + " - " + b.realm.name() + ": " + accords.state(a.realm, b.realm) + " " + accords.between(a.realm, b.realm) + " " + accords.causes(a.realm, b.realm).stream().map(c -> c.reason() + "@" + c.day()).toList();
    }

    private static String story(ServerLevel level, Fortunes all) {
        StringBuilder s = new StringBuilder("day " + all.day + ", " + all.places().size() + " places, " + all.journeys.size() + " journeys");
        for (Fortune f : all.places()) s.append("\n").append(f.realm.name()).append(f.met ? "" : "?").append(' ').append(f.realm.kind().id()).append(' ').append(f.realm.race().id()).append(' ').append(f.realm.centre().getX()).append(' ').append(f.realm.centre().getZ()).append(" makes ").append(f.makes.id()).append(" wealth ").append(f.wealth).append(" stock ").append(f.stock[0]).append('/').append(f.stock[1]);
        for (Fortune f : all.places()) for (Fortune n : all.close(f)) if (Accords.first(f.realm, n.realm)) {
            var state = Accords.of(level).state(f.realm, n.realm);
            if (state != Accords.State.NEUTRAL) s.append("\n").append(line(level, f, n));
        }
        return s.toString();
    }
}
