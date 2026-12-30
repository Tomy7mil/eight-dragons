package dragonaether.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dragonaether.DragonAether;
import dragonaether.portal.Doors;
import dragonaether.world.AetherPiece;
import dragonaether.world.RuinPiece;
import dragonaether.world.RuinStructure;
import dragonaether.world.draw.Places;
import dragonaether.world.draw.Ruins;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Locale;

/** /eter, for whoever runs the world: go there and back, and put a building where one stands. */
@EventBusSubscriber(modid = DragonAether.ID)
public final class AetherCommand {
    private AetherCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var build = Commands.literal("lugar");
        for (Ruins ruin : Ruins.values()) build.then(Commands.literal("ruina_" + ruin.name().toLowerCase(Locale.ROOT)).executes(c -> {
            ServerPlayer player = c.getSource().getPlayerOrException();
            boolean here = DragonAether.here(player.level());
            RuinPiece.build(player.level(), ruin, RuinStructure.Lie.STANDING, here ? RuinStructure.Dress.AETHER : RuinStructure.Dress.PLAIN, false, player.blockPosition().offset(0, 0, -ruin.radius - 4));
            return say(c, "command.dragon_aether.place", ruin.name().toLowerCase(Locale.ROOT));
        }));
        for (Places place : Places.values()) if (place != Places.RUINED_PORTAL) build.then(Commands.literal(place.id()).executes(c -> {
            ServerPlayer player = c.getSource().getPlayerOrException();
            AetherPiece.build(player.level(), place, player.blockPosition().offset(0, 0, -place.radius - 6));
            return say(c, "command.dragon_aether.place", place.id());
        }));
        event.getDispatcher().register(Commands.literal("eter").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(Commands.literal("ir").executes(AetherCommand::go)).then(build));
    }

    private static int say(CommandContext<CommandSourceStack> c, String key, Object... with) {
        c.getSource().sendSuccess(() -> Component.translatable(key, with), false);
        return 1;
    }

    /** To the other side: to the closest door there, or, if there is none, onto a floor below or above here. */
    private static int go(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        boolean up = DragonAether.here(player.level());
        ServerLevel to = player.level().getServer().getLevel(up ? Level.OVERWORLD : DragonAether.AETHER);
        if (to == null) return 0;
        double k = up ? 8 : 0.125;
        BlockPos at = BlockPos.containing(player.getX() * k, 64, player.getZ() * k);
        Doors.Door door = Doors.of(to.getServer()).closest(to, at, 1000);
        Vec3 there = door != null ? Vec3.atBottomCenterOf(door.frame().at(1, 0)) : floor(to, at);
        player.setPortalCooldown();
        player.teleport(new TeleportTransition(to, there, Vec3.ZERO, player.getYRot(), 0, TeleportTransition.DO_NOTHING));
        return say(c, "command.dragon_aether.gone");
    }

    private static Vec3 floor(ServerLevel level, BlockPos at) {
        if (!DragonAether.here(level)) return Vec3.atBottomCenterOf(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, at));
        for (int r = 0; r < 48; r += 3) for (int a = 0; a < 8; a++) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(at.getX() + (int) (Math.cos(a * 0.785) * r), 120, at.getZ() + (int) (Math.sin(a * 0.785) * r));
            for (; p.getY() > 34; p.move(0, -1, 0)) if (level.getBlockState(p).isSolidRender() && level.isEmptyBlock(p.above()) && level.isEmptyBlock(p.above(2)) && level.isEmptyBlock(p.above(3))) return Vec3.atBottomCenterOf(p.above());
        }
        return Vec3.atBottomCenterOf(at.atY(70));
    }
}
