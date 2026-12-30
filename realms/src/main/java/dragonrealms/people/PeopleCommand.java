package dragonrealms.people;

import net.minecraft.commands.arguments.IntegerArgument;
import dragonheroes.Race;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /reino people &lt;job&gt; [race] makes somebody; /reino people parade &lt;how many&gt; puts many in rows, only to look at them. */
@EventBusSubscriber(modid = DragonRealms.ID)
final class PeopleCommand {
    private PeopleCommand() {
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        var people = Commands.literal("people");
        for (Job job : Job.values()) {
            var one = Commands.literal(job.id()).executes(c -> make(c.getSource(), job, Race.HUMAN, Faith.OLD));
            for (Race race : Race.values()) {
                var of = Commands.literal(race.id()).executes(c -> make(c.getSource(), job, race, Faith.OLD));
                for (Faith faith : Faith.values()) of.then(Commands.literal(faith.id()).executes(c -> make(c.getSource(), job, race, faith)));
                one.then(of);
            }
            people.then(one);
        }
        people.then(Commands.literal("parade").then(Commands.argument("how_many", IntegerArgument.integer(1, 400)).executes(c -> parade(c.getSource(), IntegerArgument.getInteger(c, "how_many")))));
        event.getDispatcher().register(Commands.literal("reino").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(people).then(mind()));
    }

    /** /reino mind: what the closest one has in the head, and ways to make things happen that would take days. */
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> mind() {
        var mind = Commands.literal("mind").executes(c -> with(c.getSource(), (level, town, player) -> {
            Citizen who = close(town, player, _ -> true);
            if (who == null) return "nobody";
            StringBuilder s = new StringBuilder(who.guise().name() + " " + who.job().id() + " " + who.mind.traits() + " mood " + who.mind.mood() + " liking " + Minds.liking(player, who) + (Thieves.is(who) ? " THIEF" : ""));
            for (Mind.Need need : Mind.Need.values()) s.append(' ').append(need.name().toLowerCase()).append('=').append(Math.round(who.mind.need(need)));
            return s + " | " + who.routine.story();
        }));
        mind.then(Commands.literal("tries").executes(c -> with(c.getSource(), (_, _, _) -> "creative counts: " + (Town.TRIES = !Town.TRIES))));
        mind.then(Commands.literal("thieves").executes(c -> with(c.getSource(), (_, town, _) -> town.people().size() + " people, thieves: " + town.people().stream().filter(Thieves::is).map(w -> w.guise().name() + " " + w.job().id() + " " + w.blockPosition().toShortString()).toList())));
        mind.then(Commands.literal("steal").executes(c -> with(c.getSource(), (level, town, player) -> {
            Citizen who = close(town, player, w -> Thieves.is(w) && w.awake());
            if (who == null) return "no thief awake";
            who.heist = Heist.plan(level, who);
            who.routine.leave();
            return who.guise().name() + " " + who.blockPosition().toShortString() + (who.heist == null ? " finds nothing" : " goes for it");
        })));
        var hush = Commands.literal("hush");
        for (String what : new String[]{"money", "loot", "thing", "share", "info", "service", "leave", "join", "quiet", "guard", "bluff", "due", "cheat", "flee", "trap", "denounce"}) hush.then(Commands.literal(what).executes(c -> with(c.getSource(), (_, town, player) -> {
            Citizen who = close(town, player, Thieves::is);
            return who == null ? "no thief" : Thieves.trial(player, who, what);
        })));
        mind.then(hush);
        mind.then(Commands.literal("bout").executes(c -> with(c.getSource(), (_, town, player) -> Tourney.trial(player, town))));
        mind.then(Commands.literal("acts").executes(c -> with(c.getSource(), (_, town, _) -> {
            var acts = new java.util.TreeMap<String, Integer>();
            for (Citizen w : town.people()) acts.merge(w.isSleeping() ? "asleep" : w.routine.what(), 1, Integer::sum);
            return acts.toString();
        })));
        var event = Commands.literal("event");
        for (Happenings.Sort sort : Happenings.Sort.values()) event.then(Commands.literal(sort.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> {
            boolean done = Happenings.begin(c.getSource().getLevel(), c.getSource().getPlayerOrException(), sort);
            c.getSource().sendSuccess(() -> Component.literal(sort + (done ? " begins" : " does not fit here")), false);
            return done ? 1 : 0;
        }));
        mind.then(event);
        for (String day : new String[]{"feast", "market", "tourney"}) mind.then(Commands.literal(day).executes(c -> with(c.getSource(), (_, town, _) -> {
            town.forced = town.forced.equals(day) ? "" : day;
            return "today: " + town.forced;
        })));
        mind.then(Commands.literal("guests").executes(c -> {
            var player = c.getSource().getPlayerOrException();
            String all = c.getSource().getLevel().getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(120), w -> w.guest || w.outlaw()).stream().map(w -> (w.outlaw() ? "BANDIT" : w.role()) + " " + w.job().id() + " " + w.act() + " " + w.blockPosition().toShortString() + " far " + Math.round(w.distanceTo(player)) + (w.fight.on() ? " fights" : "") + (w.fear.on() ? " fears" : "") + (w.routine.follows() ? " follows" : "")).toList().toString();
            c.getSource().sendSuccess(() -> Component.literal(all), false);
            return 1;
        }));
        mind.then(Commands.literal("ways").executes(c -> with(c.getSource(), (_, town, _) -> {
            var r = town.realm;
            StringBuilder s = new StringBuilder();
            var all = new java.util.LinkedHashMap<String, net.minecraft.core.BlockPos>();
            all.put("den", dragonrealms.build.Districts.den(r));
            all.put("ivy", dragonrealms.build.Districts.ivy(r));
            all.put("sewer", dragonrealms.build.Districts.sewer(r));
            all.put("tunnel", dragonrealms.build.Districts.tunnel(r));
            all.put("vault", dragonrealms.build.Districts.vault(r));
            all.put("arena", dragonrealms.build.Districts.arena(r));
            all.put("cell", dragonrealms.build.Districts.cell(r));
            all.forEach((k, v) -> s.append(k).append(' ').append(v == null ? "-" : v.toShortString()).append("; "));
            return s.toString();
        })));
        var call = Commands.literal("call");
        for (Callers.Why why : Callers.Why.values()) call.then(Commands.literal(why.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> with(c.getSource(), (level, town, player) -> why + (Callers.call(level, player, town, why) ? " comes" : ": nobody has that to say"))));
        mind.then(call);
        // speaks with the closest one, or with the closest one of a trade, wherever they stand
        var talk = Commands.literal("talk").executes(c -> with(c.getSource(), (level, town, player) -> speak(level, player, w -> w.call != null) ? "called" : speak(level, player, _ -> true) ? "ok" : "nobody"));
        for (Job job : Job.values()) talk.then(Commands.literal(job.id()).executes(c -> with(c.getSource(), (level, town, player) -> speak(level, player, w -> w.job() == job && !w.guest) ? "ok" : "nobody")));
        talk.then(Commands.literal("guest").executes(c -> with(c.getSource(), (level, town, player) -> speak(level, player, w -> w.guest && !w.role().equals("guard")) ? "ok" : "nobody")));
        mind.then(talk);
        var dream = Commands.literal("dream").executes(c -> with(c.getSource(), (level, town, player) -> {
            Citizen who = close(town, player, Citizen::fair);
            return who == null ? "nobody" : who.guise().name() + " " + Dreams.of(level, who) + " " + Dreams.progress(level, who);
        }));
        for (Dream d : Dream.values()) dream.then(Commands.literal(d.id()).executes(c -> with(c.getSource(), (level, town, player) -> {
            Citizen who = close(town, player, Citizen::fair);
            if (who == null) return "nobody";
            Dreams.begin(level, who, d);
            return who.guise().name() + " dreams of " + d;
        })));
        dream.then(Commands.literal("true").executes(c -> with(c.getSource(), (level, town, player) -> {
            Citizen who = close(town, player, Citizen::fair);
            if (who != null) Dreams.fulfil(level, who, player);
            return "done";
        })));
        mind.then(dream);
        mind.then(Commands.literal("friends").executes(c -> with(c.getSource(), (_, town, player) -> {
            for (Citizen w : town.people()) if (w.distanceToSqr(player) < 400) Minds.like(player, w.soul(), 40, "command");
            return "they like you";
        })));
        for (String what : new String[]{"story", "quarrel", "help", "pair", "plan", "give", "bring", "dinner", "seek", "rest"}) mind.then(Commands.literal(what).executes(c -> with(c.getSource(), (level, town, player) -> {
            if (what.equals("plan")) {
                Citizen a = close(town, player, w -> w.fair() && !w.job().fights && w.awake()), b = a == null ? null : close(town, player, w -> w != a && w.fair() && !w.job().fights && w.awake());
                if (b == null) return "nobody";
                var purpose = town.plans.set(level, a, b);
                town.plans.go(level);
                return a.guise().name() + " " + purpose;
            }
            Pastimes idea = Pastimes.valueOf(what.toUpperCase(java.util.Locale.ROOT));
            for (Citizen w : town.people().stream().filter(Pastimes::free).sorted(java.util.Comparator.comparingDouble(w -> w.distanceToSqr(player))).toList()) if (w.routine.begin(level, idea.idea)) return w.guise().name() + " " + w.blockPosition().toShortString();
            return "nobody can";
        })));
        mind.then(Commands.literal("cost").executes(c -> with(c.getSource(), (level, town, _) -> Town.cost(level) + ", " + town.people().size() + " people")));
        mind.then(Commands.literal("news").executes(c -> with(c.getSource(), (_, town, player) -> town.news().stream().map(n -> n.sort() + ":" + n.line(player.getRandom()).getString()).toList().toString())));
        return mind;
    }

    private static boolean speak(ServerLevel level, net.minecraft.server.level.ServerPlayer player, java.util.function.Predicate<Citizen> fits) {
        Citizen who = level.getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(90), w -> w.awake() && fits.test(w)).stream().min(java.util.Comparator.comparingDouble(w -> w.distanceToSqr(player))).orElse(null);
        if (who == null) return false;
        Vec3 at = who.position().add(Vec3.directionFromRotation(0, who.yBodyRot).scale(2));
        if (who.distanceToSqr(player) > 9) player.teleportTo(level, at.x, who.getY(), at.z, java.util.Set.of(), who.yBodyRot + 180, 5, false);
        Talk.open(player, who);
        return true;
    }

    private interface Look {
        String see(ServerLevel level, Town town, net.minecraft.server.level.ServerPlayer player);
    }

    private static int with(CommandSourceStack source, Look look) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player = source.getPlayerOrException();
        var realm = dragonrealms.realm.Realms.of(source.getLevel()).at(source.getPosition());
        if (realm == null) return 0;
        String text = look.see(source.getLevel(), Town.of(source.getLevel(), realm), player);
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    @org.jspecify.annotations.Nullable
    static Citizen close(Town town, net.minecraft.server.level.ServerPlayer player, java.util.function.Predicate<Citizen> fits) {
        return town.people().stream().filter(fits).min(java.util.Comparator.comparingDouble(w -> w.distanceToSqr(player))).orElse(null);
    }

    static Citizen put(ServerLevel level, Guise guise, Vec3 at, float yaw) {
        Citizen citizen = People.CITIZEN.get().create(level, EntitySpawnReason.COMMAND);
        citizen.snapTo(at.x, at.y, at.z, yaw, 0);
        citizen.setYBodyRot(yaw);
        citizen.setYHeadRot(yaw);
        citizen.become(guise);
        citizen.home = citizen.blockPosition();
        citizen.setOnGround(true);
        level.addFreshEntity(citizen);
        return citizen;
    }

    private static int make(CommandSourceStack source, Job job, Race race, Faith faith) {
        ServerLevel level = source.getLevel();
        Vec3 at = source.getPosition().add(Vec3.directionFromRotation(0, source.getRotation().y).scale(2.5));
        Citizen citizen = put(level, Guise.born(job, race, faith, Kind.TOWN, level.getRandom().nextLong(), level.getRandom().nextLong() | 1), at, source.getRotation().y + 180);
        source.sendSuccess(() -> Component.translatable("commands.dragon_realms.people", citizen.getDisplayName(), job.title(), race.title()), true);
        return 1;
    }

    private static int parade(CommandSourceStack source, int many) {
        ServerLevel level = source.getLevel();
        int wide = many > 60 ? 20 : 10;
        for (int i = 0; i < many; i++) {
            Race race = i / wide % 3 == 2 ? Race.values()[i % Race.values().length] : Race.HUMAN;
            Faith faith = Faith.values()[i % 3];
            put(level, Guise.born(Job.values()[(i * 5 + i / 13) % Job.values().length], race, faith, i % 2 == 0 ? Kind.CITY : Kind.TOWN, i, i * 7919L + 13 | 1), source.getPosition().add((i % wide - wide / 2.0) * 1.3, 0, 3 + i / wide * 2), 180).setNoAi(true);
        }
        return many;
    }
}
