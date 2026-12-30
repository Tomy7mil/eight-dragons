package dragonskills;

import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/** /senda points|xp &lt;players&gt; &lt;amount&gt;, /senda level &lt;players&gt; &lt;level&gt;, /senda unlock &lt;players&gt; &lt;skill, path or all&gt; [rank], /senda reset &lt;players&gt;. Operators only. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class SkillCommand {
    private SkillCommand() {
    }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> targets() {
        return Commands.argument("targets", EntityArgument.players());
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("senda").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .then(Commands.literal("points").then(targets().then(Commands.argument("amount", IntegerArgument.integer())
                        .executes(c -> change(c, d -> d.reward(IntegerArgument.getInteger(c, "amount")))))))
                .then(Commands.literal("xp").then(targets().then(Commands.argument("amount", IntegerArgument.integer(1))
                        .executes(c -> change(c, d -> d.gain(IntegerArgument.getInteger(c, "amount")))))))
                .then(Commands.literal("level").then(targets().then(Commands.argument("level", IntegerArgument.integer(0))
                        .executes(c -> change(c, d -> d.at(IntegerArgument.getInteger(c, "level")))))))
                .then(Commands.literal("reset").then(targets().executes(c -> change(c, d -> SkillData.EMPTY))))
                .then(Commands.literal("unlock").then(targets().then(Commands.argument("skill", StringArgument.word())
                        .suggests(SuggestionProviders.serverOnly((_, _, builder) -> SuggestionContext.suggest(Stream.concat(Stream.concat(Stream.of("all"), Branch.existing().stream().map(Branch::id)),
                                Skill.ALL.stream().map(s -> s.id)), builder)))
                        .executes(c -> unlock(c, Integer.MAX_VALUE))
                        .then(Commands.argument("rank", IntegerArgument.integer(0, 6)).executes(c -> unlock(c, IntegerArgument.getInteger(c, "rank"))))))));
    }

    /** Free of charge: the points it takes are given too. */
    private static int unlock(CommandContext<CommandSourceStack> context, int rank) throws CommandSyntaxException {
        String name = StringArgument.getString(context, "skill");
        List<Skill> skills = Skill.ALL.stream().filter(s -> name.equals("all") || name.equals(s.branch.id()) || name.equals(s.id)).toList();
        if (skills.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("commands." + DragonSkills.ID + ".unknown", name));
            return 0;
        }
        return change(context, d -> {
            int before = d.points();
            for (Skill skill : skills) d = d.with(skill, rank);
            return d.reward(before - d.points());
        });
    }

    private static int change(CommandContext<CommandSourceStack> context, UnaryOperator<SkillData> change) throws CommandSyntaxException {
        var players = EntityArgument.getPlayers(context, "targets");
        for (ServerPlayer player : players) {
            Progress.set(player, change.apply(Progress.data(player)));
            SkillData data = Progress.data(player);
            context.getSource().sendSuccess(() -> Component.translatable("commands." + DragonSkills.ID + ".done", player.getDisplayName(), data.level(), data.points(), data.spent()), true);
        }
        return players.size();
    }
}
