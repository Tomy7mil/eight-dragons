package dragondeep.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dragondeep.DragonDeep;
import dragondeep.mob.Hondura;
import dragondeep.noise.Noise;
import dragondeep.portal.Frame;
import dragondeep.portal.Gates;
import dragondeep.portal.Waking;
import dragondeep.world.EchoPiece;
import dragondeep.world.Place;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /eco, for whoever runs the world: go there and back, wake a door without a heart, put a place where one stands, call or calm Hondura, and look at how loud one is. */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class DeepCommand {
    private DeepCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var root = Commands.literal("eco").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(Commands.literal("ir").executes(DeepCommand::go))
                .then(Commands.literal("puerta").executes(DeepCommand::open))
                .then(Commands.literal("ruido").executes(c -> say(c, "command.dragon_deep.noise", Math.round(Noise.of(c.getSource().getPlayerOrException())), Math.round(Noise.carries(c.getSource().getPlayerOrException())))))
                .then(Commands.literal("figura").executes(c -> dragondeep.noise.Figures.stand(c.getSource().getLevel(), c.getSource().getPlayerOrException(), 40) != null ? 1 : 0))
                .then(Commands.literal("hondura").executes(DeepCommand::wake));
        // the moves of those who live there, to look at them: the nearest one that knows it does it
        var show = Commands.literal("gesto");
        java.util.stream.Stream.of("listener", "chorister", "still_one", "bone_gnawer", "bell_golem", "crystal_urchin", "hondura").flatMap(n -> olympus.rig.Rig.get(DragonDeep.ID + ":" + n).names.stream()).distinct().forEach(move -> show.then(Commands.literal(move).executes(c -> show(c.getSource(), move))));
        root.then(show);
        // the scenes of the dark, at once
        var fright = Commands.literal("susto");
        for (dragondeep.noise.Dread.Scene scene : dragondeep.noise.Dread.Scene.values()) fright.then(Commands.literal(scene.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> {
            ServerPlayer player = c.getSource().getPlayerOrException();
            return dragondeep.noise.Dread.show(player.level(), player, java.util.List.of(player), scene, 1) ? 1 : fail(c, "command.dragon_deep.nothing");
        }));
        root.then(fright);
        var build = Commands.literal("lugar");
        for (Place place : Place.values()) build.then(Commands.literal(place.getSerializedName()).executes(c -> {
            ServerPlayer player = c.getSource().getPlayerOrException();
            EchoPiece.build(player.level(), place, player.blockPosition().offset(0, 0, -place.radius() - 6));
            return say(c, "command.dragon_deep.place", place.getSerializedName());
        }));
        event.getDispatcher().register(root.then(build));
    }

    private static int say(CommandContext<CommandSourceStack> c, String key, Object... with) {
        c.getSource().sendSuccess(() -> Component.translatable(key, with), false);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> c, String key) {
        c.getSource().sendFailure(Component.translatable(key));
        return 0;
    }

    /** To the closest open door, on either side; the first time the arrival is built. */
    private static int go(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        ServerLevel level = player.level();
        Gates gates = Gates.of(level.getServer());
        boolean below = DragonDeep.here(level);
        Gates.Gate gate = gates.all().stream().filter(g -> g.open() && (below ? g.below != null : g.world.equals(level.dimension().identifier().toString()))).min(java.util.Comparator.comparingDouble(g -> (below ? g.below : g.above).middle().distSqr(player.blockPosition()))).orElse(null);
        if (gate == null) return fail(c, "command.dragon_deep.none");
        dragondeep.portal.Crossing.send(player, gate);
        return say(c, "command.dragon_deep.gone");
    }

    private static int open(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        Frame frame = player.pick(24, 1, false) instanceof BlockHitResult hit ? Frame.around(player.level(), hit.getBlockPos()) : null;
        if (frame == null || frame.blocked(player.level()) != null || Waking.busy(player.level(), frame)) return fail(c, "message.dragon_deep.portal.no_frame");
        Waking.begin(player.level(), frame, player);
        return say(c, "command.dragon_deep.waking");
    }

    private static int wake(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        var all = player.level().getEntitiesOfClass(Hondura.class, player.getBoundingBox().inflate(64));
        if (all.isEmpty()) return fail(c, "command.dragon_deep.none");
        all.forEach(Hondura::awaken);
        return say(c, "command.dragon_deep.waking");
    }

    private static int show(CommandSourceStack source, String move) {
        var at = source.getPosition();
        return source.getLevel().getEntitiesOfClass(olympus.rig.RigMob.class, new net.minecraft.world.phys.AABB(at, at).inflate(40), m -> m.rig.has(move)).stream().min(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(at))).map(m -> {
            m.play(move);
            return 1;
        }).orElse(0);
    }
}
