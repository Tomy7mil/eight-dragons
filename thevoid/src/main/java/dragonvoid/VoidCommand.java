package dragonvoid;

import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** /vacio: for trying it out. */
@EventBusSubscriber(modid = DragonVoid.ID)
public final class VoidCommand {
    private VoidCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("vacio").requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(Commands.literal("ir").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            if (DragonVoid.here(p.level())) Passage.back(p, false);
            else Passage.take(p);
            return 1;
        })).then(Commands.literal("presagio").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            Fate.set(p, Fate.of(p).opened(p.level().getServer().overworld().getGameTime() + Omens.LONG));
            return 1;
        })).then(Commands.literal("palabras").then(Commands.argument("cuales", StringArgument.word()).executes(c -> {
            PacketDistributor.sendToPlayer(c.getSource().getPlayerOrException(), Net.Words.of(100, new String[]{StringArgument.getString(c, "cuales")}));
            return 1;
        }))).then(Commands.literal("ataque").then(Commands.argument("nombre", StringArgument.word()).suggests(SuggestionProviders.serverOnly((server, _, list) -> SuggestionContext.suggest(Hall.attacks(server.getLevel(DragonVoid.VOID)).stream(), list))).executes(c -> Hall.force(c.getSource().getLevel(), StringArgument.getString(c, "nombre")) ? 1 : 0)))
                .then(Commands.literal("final").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            PacketDistributor.sendToPlayer(p, Hall.tale(p, java.util.List.of(p.getDisplayName())));
            return 1;
        })));
    }
}
