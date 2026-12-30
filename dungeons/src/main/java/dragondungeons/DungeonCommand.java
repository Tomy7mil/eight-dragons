package dragondungeons;

import com.mojang.brigadier.context.CommandContext;
import dragondungeons.seal.SealBlockEntity;
import dragondungeons.seal.Seals;
import dragondungeons.world.Dungeon;
import dragondungeons.world.DungeonPiece;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.commands.CommandPermissionLevels;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.function.Consumer;

/** For operators: build a dungeon around oneself, win the floor where one stands, sleep it again, or set the rank of the whole dungeon. */
@EventBusSubscriber(modid = DragonDungeons.ID)
public final class DungeonCommand {
    private DungeonCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var build = Commands.literal("build");
        for (Dungeon d : Dungeon.values()) build.then(Commands.literal(d.getSerializedName()).executes(c -> {
            DungeonPiece.build(c.getSource().getLevel(), d, BlockPos.containing(c.getSource().getPosition()).below());
            c.getSource().sendSuccess(() -> Component.translatable("message.dragon_dungeons.built", Component.translatable("structure.dragon_dungeons." + d.getSerializedName())), true);
            return 1;
        }));
        event.getDispatcher().register(Commands.literal("mazmorra").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(build)
                .then(Commands.literal("luna").then(Commands.literal("si").executes(c -> dragondungeons.wild.RedMoon.command(c.getSource().getServer().overworld(), true))).then(Commands.literal("no").executes(c -> dragondungeons.wild.RedMoon.command(c.getSource().getServer().overworld(), false))))
                .then(Commands.literal("win").executes(c -> here(c, s -> s.win(c.getSource().getLevel()))))
                .then(Commands.literal("reset").executes(c -> here(c, s -> s.again(s.rank()))))
                .then(Commands.literal("goto").then(Commands.argument("floor", IntegerArgument.integer(0, 20)).executes(DungeonCommand::go)))
                .then(Commands.literal("rank").then(Commands.argument("rank", IntegerArgument.integer(1, 10)).executes(c -> here(c, s -> {
                    for (int i = 0; i < s.dungeon().floors; i++) if (s.sibling(i) instanceof SealBlockEntity seal) seal.again(IntegerArgument.getInteger(c, "rank") - 1);
                })))));
    }

    /** to the way in of a floor of the closest dungeon, or before its front door with 0 */
    private static int go(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        SealBlockEntity seal = Seals.closest(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()));
        int floor = IntegerArgument.getInteger(c, "floor");
        SealBlockEntity to = seal == null ? null : seal.sibling(Math.max(0, floor - 1));
        if (to == null) {
            c.getSource().sendFailure(Component.translatable("message.dragon_dungeons.no_dungeon"));
            return 0;
        }
        var at = floor == 0 ? to.outside() : to.door(false);
        dragondungeons.block.WaystoneBlock.place(c.getSource().getPlayerOrException(), at, net.minecraft.world.phys.Vec3.atCenterOf(to.getBlockPos()));
        c.getSource().sendSuccess(() -> to.title().append(" " + to.getBlockPos().toShortString() + " · " + to.state()), false);
        return 1;
    }

    private static int here(CommandContext<CommandSourceStack> c, Consumer<SealBlockEntity> action) {
        SealBlockEntity seal = Seals.at(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()));
        if (seal == null) {
            c.getSource().sendFailure(Component.translatable("message.dragon_dungeons.no_dungeon"));
            return 0;
        }
        action.accept(seal);
        c.getSource().sendSuccess(() -> seal.title().append(" · " + seal.state()), true);
        return 1;
    }
}
