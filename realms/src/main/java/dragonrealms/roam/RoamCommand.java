package dragonrealms.roam;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dragonrealms.DragonRealms;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** /reino roam ...: to look at those who are out in the world, and to make things happen that would take days. */
@EventBusSubscriber(modid = DragonRealms.ID)
final class RoamCommand {
    private RoamCommand() {
    }

    private interface Deed {
        String of(ServerLevel level, ServerPlayer player, Parties all);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> say(String name, Deed deed) {
        return Commands.literal(name).executes(c -> run(c.getSource(), deed));
    }

    private static int run(CommandSourceStack source, Deed deed) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        String text = deed.of(source.getLevel(), player, Parties.of(source.getLevel()));
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static Party closest(ServerPlayer player, Parties all) {
        return all.all().stream().filter(p -> p.stage != Party.Stage.REST).min(Comparator.comparingDouble(p -> p.flat(player.position()))).orElse(null);
    }

    private static String line(ServerPlayer player, Party p) {
        return "#" + p.id + (p.outlaw ? " OUTLAWS" : p.home == null ? " rovers" : " of " + p.home.name()) + " " + p.purpose.name().toLowerCase(Locale.ROOT) + "/" + p.stage.name().toLowerCase(Locale.ROOT) + " " + p.folk.size() + "/" + p.set + " far " + Math.round(p.flat(player.position())) + " at " + Math.round(p.at.x) + " " + Math.round(p.at.y) + " " + Math.round(p.at.z) + " to " + Math.round(p.flat(p.site)) + " got " + p.tally(Party.Tally.GOT) + "/" + p.need + (p.guide != null ? " BODIES " + p.guide.folk.stream().map(w -> w.bond().shortName() + ":" + (w.isSleeping() ? "asleep" : w.battle.on() ? "fights" : w.down() ? "DOWN" : w.chores.busy() ? "works" : w.doing() == null ? "idle" : w.doing().getClass().getSimpleName())).toList() : "") + (p.fellows.isEmpty() ? "" : " with " + p.fellows.size() + " players");
    }

    /** Somebody new, thirty steps ahead. */
    private static String here(ServerLevel level, ServerPlayer player, Parties all, Purpose purpose, boolean outlaw, boolean place, int far, int many) {
        Vec3 look = player.getLookAngle().horizontal().normalize();
        BlockPos at = Ways.ground(level, player.getX() + look.x * far, player.getZ() + look.z * far);
        if (at == null) return "no ground there";
        BlockPos site = purpose == Purpose.WANDER ? BlockPos.containing(player.position().subtract(look.scale(60))) : at;
        Party p;
        if (place) {
            Realm r = Realms.of(level).all().stream().min(Comparator.comparingDouble(x -> x.centre().distSqr(at))).orElse(null);
            if (r == null) return "no place known";
            int id = Parties.leave(level, r, purpose, all.names(r, many));
            p = all.all().stream().filter(x -> x.id == id).findFirst().orElse(null);
            if (p == null) return "nobody can leave " + r.name() + ", known there: " + all.known(r);
            p.at = Vec3.atBottomCenterOf(at);
            p.site = site;
        } else p = all.band(level, player, Vec3.atBottomCenterOf(at), site, outlaw, many);
        p.purpose = purpose;
        p.need = Work.need(purpose, p.folk.size());
        p.stage(purpose == Purpose.WANDER ? Party.Stage.GO : Party.Stage.WORK, level.getGameTime());
        p.guide = new Guide(level, p);
        if (!p.guide.embody(Ways.spread(level, at, p.folk.size()))) {
            p.guide = null;
            return "no room";
        }
        return line(player, p);
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        var roam = Commands.literal("roam");
        roam.then(say("list", (_, player, all) -> all.all().stream().map(p -> "\n" + line(player, p)).reduce("parties " + all.all().size(), String::concat)));
        roam.then(say("near", (_, player, all) -> {
            Party p = closest(player, all);
            return p == null ? "nobody" : line(player, p) + (p.guide == null ? "" : " | " + p.guide.meetings.state(player));
        }));
        roam.then(say("cost", (level, _, _) -> Parties.cost(level)));
        roam.then(say("land", (level, player, _) -> {
            long from = System.nanoTime();
            boolean free = Land.free(level, player.blockPosition().offset(0, 0, 0), it.unimi.dsi.fastutil.longs.LongSets.singleton(0));
            return "free " + free + " allowed " + Land.allowed(level) + String.format(Locale.ROOT, " %.3f ms", (System.nanoTime() - from) / 1.0E6);
        }));
        roam.then(say("tries", (_, _, _) -> "players in creative are met: " + (Meetings.tries = !Meetings.tries)));
        var make = Commands.literal("new");
        for (Purpose purpose : Purpose.values()) {
            if (purpose.ordinal() >= Purpose.TRADE.ordinal() && purpose != Purpose.WANDER) continue;
            make.then(say(purpose.name().toLowerCase(Locale.ROOT), (level, player, all) -> here(level, player, all, purpose, false, false, 26, 3)).then(say("place", (level, player, all) -> here(level, player, all, purpose, false, true, 26, 3))).then(say("one", (level, player, all) -> here(level, player, all, purpose, false, false, 26, 1))));
        }
        make.then(say("outlaws", (level, player, all) -> here(level, player, all, Purpose.WANDER, true, false, 30, 3)));
        roam.then(make);
        roam.then(say("sow", (level, player, all) -> {
            Party p = all.sow(level, player, null, null);
            return p == null ? "none" : line(player, p);
        }).then(say("place", (level, player, all) -> {
            Party p = all.sow(level, player, null, false);
            return p == null ? "none" : line(player, p);
        })));
        var stage = Commands.literal("stage");
        for (Party.Stage s : Party.Stage.values()) stage.then(say(s.name().toLowerCase(Locale.ROOT), (level, player, all) -> {
            Party p = closest(player, all);
            if (p == null) return "nobody";
            if (p.guide != null) p.guide.stop();
            p.then = p.stage;
            p.stage(s, level.getGameTime());
            return line(player, p);
        }));
        roam.then(stage);
        var meet = Commands.literal("meet");
        for (Meetings.Mood m : Meetings.Mood.values()) meet.then(say(m.name().toLowerCase(Locale.ROOT), (_, _, _) -> {
            Meetings.forced = m;
            return "from now on everybody: " + m;
        }));
        meet.then(say("any", (_, _, _) -> {
            Meetings.forced = null;
            return "as they like";
        }));
        roam.then(meet);
        var plea = Commands.literal("plea");
        for (Plea.Kind k : Plea.Kind.values()) plea.then(say(k.id(), (_, player, all) -> {
            Party p = closest(player, all);
            if (p == null || p.guide == null) return "nobody";
            p.guide.plea = Plea.begin(p.guide, k);
            return p.guide.plea == null ? "does not fit here" : k + " " + (p.guide.plea.whom != null ? p.guide.plea.whom.blockPosition().toShortString() : p.guide.plea.beast.blockPosition().toShortString());
        }));
        roam.then(plea);
        var send = Commands.literal("send");
        for (Purpose purpose : List.of(Purpose.TRADE, Purpose.ENVOY, Purpose.WAR)) send.then(say(purpose.name().toLowerCase(Locale.ROOT), (level, player, all) -> {
            List<Realm> near = Realms.of(level).all().stream().sorted(Comparator.comparingDouble(r -> r.centre().distSqr(player.blockPosition()))).toList();
            if (near.size() < 2) return "only " + near.size() + " places are known";
            int id = Parties.send(level, near.get(0), near.get(1), purpose, 4);
            return all.all().stream().filter(p -> p.id == id).map(p -> line(player, p)).findFirst().orElse("nobody can go");
        }));
        roam.then(send);
        // the closest one comes here, or a day goes by for all who have no body
        roam.then(say("join", (_, player, all) -> {
            Party p = closest(player, all);
            if (p == null || p.guide == null) return "nobody";
            Fellows.join(player, p.guide);
            return line(player, p);
        }));
        roam.then(say("recruit", (_, player, all) -> {
            Party p = closest(player, all);
            return p == null || p.guide == null || p.guide.folk.isEmpty() ? "nobody" : "comes along: " + Speech.recruit(player, p.guide.folk.getLast(), p.guide, 0);
        }));
        // to what one has been given to do, with the eyes on it
        roam.then(say("mine", (level, player, _) -> {
            Party p = Fellows.of(player);
            if (p == null || p.guide == null) return "goes with nobody";
            Outing.One one = p.guide.outing().one(player.getUUID());
            net.minecraft.world.entity.Entity prey = one.prey < 0 ? null : level.getEntity(one.prey);
            BlockPos at = prey != null ? prey.blockPosition() : !one.blocks.isEmpty() ? one.blocks.getFirst() : one.spot;
            String text = p.guide.outing().mine(player.getUUID()) + " of " + one.quota + ", blocks " + one.blocks.size() + " + " + one.top.size() + ", " + line(player, p);
            if (at == null) return "nothing to do now: " + text;
            Vec3 aim = prey != null ? prey.getEyePosition() : Vec3.atCenterOf(at);
            for (BlockPos stand : one.spot == at ? List.of(at) : dragonrealms.bond.Ground.around(level, at.above(0), 3, 60)) {
                Vec3 to = Vec3.atBottomCenterOf(stand), way = aim.subtract(to.add(0, 1.62, 0));
                if (one.spot != at && (way.horizontalDistance() < 1.2 || way.length() > 3.6)) continue;
                player.teleportTo(level, to.x, to.y, to.z, java.util.Set.of(), (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), false);
                return "there: " + text;
            }
            return "no room beside it " + at.toShortString() + ": " + text;
        }));
        // everybody around comes to where one stands, also across the water
        roam.then(say("swim", (level, player, _) -> {
            StringBuilder text = new StringBuilder();
            for (dragonrealms.people.Citizen w : level.getEntitiesOfClass(dragonrealms.people.Citizen.class, player.getBoundingBox().inflate(70))) {
                if (w instanceof Wanderer r) r.begin(new Ways.March(player.blockPosition(), Ways.EASY, 2));
                else w.getNavigation().moveTo(player, 1);
                text.append(w.guise().name()).append(' ').append(Math.round(w.distanceTo(player))).append(dragonrealms.people.Swim.deep(w) ? " swims" : w.isInWater() ? " wades" : " dry").append(" air ").append(w.getAirSupply()).append(w.getNavigation().getPath() == null ? " no way; " : " " + w.getNavigation().getPath().getNodeCount() + " steps; ");
            }
            return text.isEmpty() ? "nobody" : text.toString();
        }));
        // some steps away from the closest ones, with a clear view of them
        for (int far : new int[]{4, 7, 12, 22}) roam.then(Commands.literal("look").then(say(String.valueOf(far), (level, player, all) -> {
            Party p = closest(player, all);
            if (p == null || p.guide == null || p.guide.head == null) return "nobody";
            Wanderer w = p.guide.head;
            Vec3 best = null;
            for (int i = 0; i < 40; i++) {
                double turn = i * 0.63;
                BlockPos at = Ways.ground(level, w.getX() + Math.cos(turn) * (far + i / 10), w.getZ() + Math.sin(turn) * (far + i / 10));
                if (at == null || !level.getFluidState(at).isEmpty()) continue;
                Vec3 to = Vec3.atBottomCenterOf(at), eye = to.add(0, 1.62, 0);
                if (level.clip(new net.minecraft.world.level.ClipContext(eye, w.getEyePosition(), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
                best = to;
                break;
            }
            if (best == null) return "no view " + line(player, p);
            Vec3 way = w.getEyePosition().subtract(best.add(0, 1.62, 0));
            player.teleportTo(level, best.x, best.y, best.z, java.util.Set.of(), (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), false);
            return line(player, p);
        })));
        roam.then(say("come", (level, player, all) -> {
            Party p = closest(player, all);
            if (p == null) return "nobody";
            if (p.guide != null) return line(player, p);
            p.at = player.position().add(player.getLookAngle().horizontal().normalize().scale(-60));
            return line(player, p);
        }));
        roam.then(say("day", (level, player, all) -> {
            long now = level.getGameTime();
            for (Party p : List.copyOf(all.all())) if (p.guide == null) for (int i = 0; i < 120 && all.all().contains(p); i++) {
                p.last = now;
                Journey.advance(level, all, p, 200);
            }
            return all.all().stream().map(p -> "\n" + line(player, p)).reduce("a day later", String::concat);
        }));
        roam.then(say("clear", (level, _, all) -> {
            int n = all.all().size();
            for (Party p : List.copyOf(all.all())) all.over(level, p, false);
            return n + " gone";
        }));
        event.getDispatcher().register(Commands.literal("reino").requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(roam));
    }
}
