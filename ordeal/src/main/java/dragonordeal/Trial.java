package dragonordeal;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/** Somebody dies: who and how, a few seconds to see it, and then the world is over. The program that has started the server puts it aside and begins another one. */
@EventBusSubscriber(modid = Ordeal.ID)
public final class Trial {
    /** what the keeper of the door and the one who starts the server look at */
    private static final Path FLAG = Path.of("reto", "reiniciar"), STATE = Path.of("estado.txt");
    private static final int RED = 0xE04038, GOLD = 0xE8C878, GREY = 0xA8A49A;
    private static Book book = new Book();
    /** as it was before the last death, in case it is forgiven */
    private static @Nullable Book before;
    private static @Nullable ServerPlayer dying;
    private static @Nullable Component how;
    private static int left = -1, closing = -1;

    private Trial() {
    }

    // ---- a world begins

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        if (!event.getServer().isDedicatedServer()) return;
        book = Book.open();
        book.save();
        before = null;
        dying = null;
        left = closing = -1;
        // nobody goes on as their own child: the world ends with them
        dragonrealms.bond.BondConfig.HEIRS.set(false);
        dragonvoid.Config.DEADLY.set(Ordeal.VOID.get());
        show(event.getServer());
        state("ABIERTO");
        LogUtils.getLogger().info("Reto: intento {}", book.intento);
    }

    @SubscribeEvent
    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.level().getServer().isDedicatedServer()) return;
        player.connection.send(tab(player.level().getServer()));
        MutableComponent line = Component.literal("Intento " + book.intento).withColor(GOLD);
        if (book.mejorIntento > 0) line.append(Component.literal(" · Récord: " + Book.time(book.mejorSegundos) + " (intento " + book.mejorIntento + ")").withColor(GREY));
        player.sendSystemMessage(line);
        player.sendSystemMessage(Component.literal(book.ganado ? "Este mundo ya está ganado: no se borra." : "Una sola vida para todos: si muere uno, el mundo se borra.").withColor(GREY));
    }

    private static long seconds(MinecraftServer server) {
        return server.overworld().getGameTime() / 20;
    }

    private static String now(MinecraftServer server) {
        return "Intento " + book.intento + " · " + Book.time(seconds(server));
    }

    private static Packet<?> tab(MinecraftServer server) {
        MutableComponent foot = Component.literal("\n" + now(server)).withColor(GOLD);
        if (book.mejorIntento > 0) foot.append(Component.literal("\nRécord: " + Book.time(book.mejorSegundos) + " (intento " + book.mejorIntento + ")").withColor(GREY));
        return new ClientboundTabListPacket(Component.literal("Eight Dragons · Extremo\n").withColor(RED), foot);
    }

    /** In the list of players and in the list of servers, where it is not in the way. */
    private static void show(MinecraftServer server) {
        server.getPlayerList().broadcastAll(tab(server));
        server.setMotd("§cEight Dragons · Extremo\n§6" + now(server) + (book.ganado ? " · ¡Ganado!" : book.mejorIntento > 0 ? " §7· Récord " + Book.time(book.mejorSegundos) : ""));
        server.invalidateStatus();
    }

    // ---- somebody dies

    /** The last of all: whoever has something that saves them has been saved by now. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.level().getServer().isDedicatedServer() || dying != null) return;
        dying = player;
        how = player.getCombatTracker().getDeathMessage();
    }

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (left >= 0 && event.getEntity() instanceof ServerPlayer) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!server.isDedicatedServer()) return;
        if (closing >= 0) {
            if (closing-- == 0) server.halt(false);
            return;
        }
        if (server.getTickCount() % 600 == 0) show(server);
        if (left < 0) {
            ServerPlayer player = dying;
            Component message = how;
            dying = null;
            // also who has left the game in that very moment
            if (player != null && (player.isDeadOrDying() || player.hasDisconnected()) && !book.ganado) begin(server, player.getScoreboardName(), message == null ? Component.literal(player.getScoreboardName()) : message);
            return;
        }
        dying = null;
        left--;
        if (left % 20 == 0 && left > 0) {
            int s = left / 20;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.sendOverlayMessage(Component.literal("El mundo se borra en " + s).withColor(s <= 5 ? RED : GREY));
                if (s <= 5) sound(p, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1, 0.6F);
            }
        }
        if (left <= 0) finish(server);
    }

    private static void begin(MinecraftServer server, String who, Component message) {
        long lasted = seconds(server);
        before = book.copy();
        int attempt = book.intento;
        boolean best = book.close(lasted, who, message.getString(), ComponentSerialization.CODEC.encodeStart(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), message).result().orElse(null));
        book.save();
        try {
            Files.createDirectories(FLAG.getParent());
            Files.writeString(FLAG, "intento-" + String.format("%03d", attempt) + "_" + Book.time(lasted).replace(" ", ""));
        } catch (IOException e) {
            LogUtils.getLogger().error("No se puede pedir un mundo nuevo", e);
        }
        left = Ordeal.SECONDS.get() * 20;
        String first = book.historia.size() > 1 && best ? "Nuevo récord: " : "";
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            // whoever has died sees it on a screen of their own
            if (!p.isDeadOrDying()) {
                p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 90, 20));
                p.connection.send(new ClientboundSetSubtitleTextPacket(message.copy().withColor(GREY)));
                p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Se acabó").withColor(RED)));
            }
            sound(p, SoundEvents.WITHER_DEATH, 0.7F, 0.7F);
            p.sendSystemMessage(Component.literal("Intento " + attempt + ": " + first + Book.time(lasted) + ". ").withColor(GOLD).append(Component.literal("El mundo nuevo empieza solo. No hace falta salir.").withColor(GREY)));
        }
    }

    private static void finish(MinecraftServer server) {
        left = -1;
        state("REINICIANDO");
        Component why = Component.literal("El mundo nuevo se está creando.\nVuelve a entrar en un minuto.");
        for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) Doors.again(p, why);
        closing = 40;
    }

    private static void sound(ServerPlayer p, SoundEvent what, float volume, float pitch) {
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(what), SoundSource.MASTER, p.getX(), p.getY(), p.getZ(), volume, pitch, p.getRandom().nextLong()));
    }

    private static void state(String what) {
        try {
            Files.writeString(STATE, what);
        } catch (IOException e) {
            LogUtils.getLogger().error("estado.txt no se puede escribir", e);
        }
    }

    // ---- the end of the story

    @SubscribeEvent
    public static void onDeed(AdvancementEvent.AdvancementEarnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.level().getServer().isDedicatedServer() || book.ganado || left >= 0 || !event.getAdvancement().id().equals(dragonvoid.DragonVoid.id("end"))) return;
        MinecraftServer server = player.level().getServer();
        book.ganado = true;
        book.save();
        server.getPlayerList().broadcastSystemMessage(Component.literal("¡LO HABÉIS CONSEGUIDO! " + now(server) + ". Este mundo ya no se borra. Para empezar otro: /reto nuevo").withColor(GOLD), false);
        show(server);
    }

    // ---- commands

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("reto").executes(c -> tell(c.getSource()))
                .then(Commands.literal("perdonar").requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(c -> forgive(c.getSource())))
                .then(Commands.literal("nuevo").requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(c -> {
                    if (left >= 0 || closing >= 0) return 0;
                    begin(c.getSource().getServer(), "-", Component.literal("Se ha pedido un mundo nuevo"));
                    return 1;
                })));
    }

    private static int tell(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        source.sendSuccess(() -> Component.literal(now(server)).withColor(GOLD), false);
        if (book.mejorIntento > 0) source.sendSuccess(() -> Component.literal("Récord: " + Book.time(book.mejorSegundos) + " (intento " + book.mejorIntento + ")"), false);
        int n = book.historia.size();
        for (Book.Page page : book.historia.subList(Math.max(0, n - 5), n)) {
            Component text = page.texto == null ? null : ComponentSerialization.CODEC.parse(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), page.texto).result().orElse(null);
            source.sendSuccess(() -> Component.literal("  " + page.intento + ". " + Book.time(page.segundos) + " · ").append(text == null ? Component.literal(page.como) : text).withStyle(ChatFormatting.GRAY), false);
        }
        return 1;
    }

    /** A death that was not fair, by a fault of the game: as long as the seconds run. */
    private static int forgive(CommandSourceStack source) {
        if (left < 0 || before == null) {
            source.sendFailure(Component.literal("No hay ninguna cuenta atrás que parar."));
            return 0;
        }
        MinecraftServer server = source.getServer();
        left = -1;
        book = before;
        before = null;
        book.save();
        try {
            Files.deleteIfExists(FLAG);
        } catch (IOException e) {
            LogUtils.getLogger().error("No se puede quitar el aviso de mundo nuevo", e);
        }
        for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
            if (!p.isDeadOrDying()) continue;
            GlobalPos where = p.getLastDeathLocation().orElse(null);
            var connection = p.connection;
            connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
            ServerPlayer again = connection.player;
            again.setGameMode(GameType.SURVIVAL);
            ServerLevel level = where == null ? null : server.getLevel(where.dimension());
            if (level != null && where.pos().getY() > level.getMinY()) again.teleportTo(level, where.pos().getX() + 0.5, where.pos().getY(), where.pos().getZ() + 0.5, Set.of(), again.getYRot(), 0, true);
        }
        server.getPlayerList().broadcastSystemMessage(Component.literal("Muerte perdonada. El mundo sigue.").withColor(GOLD), false);
        show(server);
        return 1;
    }
}
