package dragongrimoires.spell;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.ModContent;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandPermissionLevels;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** /grimoires cast &lt;spell&gt; [level] [runes] casts any spell without grimoire, mana or cooldown; /grimoires mana fills the bar. Operators only. */
@EventBusSubscriber(modid = DragonGrimoires.ID)
public final class MagicCommand {
    private MagicCommand() {
    }

    private static int cast(CommandContext<CommandSourceStack> context, Inscription spell) throws CommandSyntaxException {
        return CastManager.force(context.getSource().getPlayerOrException(), spell) ? 1 : 0;
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var cast = Commands.literal("cast");
        for (String id : Spells.ids())
            cast.then(Commands.literal(id).executes(c -> cast(c, Inscription.plain(id))).then(Commands.argument("level", IntegerArgument.integer(1, Inscription.MAX_LEVEL))
                    .executes(c -> cast(c, new Inscription(id, IntegerArgument.getInteger(c, "level"), List.of())))
                    .then(Commands.argument("runes", StringArgument.greedyString())
                            .executes(c -> cast(c, new Inscription(id, IntegerArgument.getInteger(c, "level"), Arrays.stream(StringArgument.getString(c, "runes").toUpperCase(Locale.ROOT).split(" ")).map(Rune::valueOf).toList()))))));
        event.getDispatcher().register(Commands.literal("grimoires").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(cast)
                .then(Commands.literal("mana").executes(c -> {
                    var player = c.getSource().getPlayerOrException();
                    player.setData(ModContent.MANA, (float) player.getAttributeValue(ModContent.MAX_MANA));
                    return 1;
                })));
    }
}
