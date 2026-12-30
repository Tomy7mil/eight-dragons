package dragondeep;

import dragondeep.block.ShellBlock;
import dragondeep.portal.Gates;
import dragonheroes.Chronicle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Prediction;
import olympus.Tasks;

/** What players find out about the Echo, and what they are told when they come for the first time. */
public final class Learnt {
    private Learnt() {
    }

    /** One of the deeds that are written in the pages of the mod. */
    public static void deed(ServerPlayer player, String name) {
        var advancement = player.level().getServer().getAdvancements().get(DragonDeep.id(name));
        if (advancement != null) player.getAdvancements().award(advancement, "done");
    }

    /** A door stands open in front of them. */
    public static void open(ServerPlayer player) {
        Chronicle.learn(player, "echo.door");
        dragonheroes.Gestas.did(player, "echo_door", 1);
    }

    /** They have come through. */
    public static void arrive(ServerPlayer player, Gates.Gate gate) {
        Visitor.home(player, gate.below.at(gate.below.width() / 2, 1));
        Chronicle.learn(player, "echo.door");
        Chronicle.learn(player, "echo");
        Chronicle.learn(player, "echo.dark");
        deed(player, "root");
        title(player, Component.translatable("dimension.dragon_deep.echo").withColor(0x7FE8E0), Component.translatable("message.dragon_deep.arrive"));
        boolean blind = !dragondeep.noise.Glimmer.provided(player);
        // whoever knew the Echo before it was dark is told as well
        if (Visitor.mark(player, "dark")) say(player, 40, blind ? "dark.none" : "dark");
        else if (blind) Tasks.later(player.level(), 60, () -> {
            if (player.isAlive() && !player.hasDisconnected()) player.sendOverlayMessage(Component.translatable("message.dragon_deep.first.dark.again").withStyle(ChatFormatting.GOLD));
        });
        if (Visitor.mark(player, "arrived")) {
            player.getInventory().placeItemBackInInventory(new ItemStack(Content.RETURN_CHIME.get()), Prediction.SERVER_ONLY);
            // one thing after the other, when the title has gone
            say(player, 170, "rule");
            say(player, 290, "umbral");
            say(player, 390, "chime");
        }
    }

    private static void say(ServerPlayer player, int ticks, String key) {
        Tasks.later(player.level(), ticks, () -> {
            if (player.isAlive() && !player.hasDisconnected()) player.sendSystemMessage(Component.translatable("message.dragon_deep.first." + key).withStyle(ChatFormatting.DARK_AQUA));
        });
    }

    public static void title(ServerPlayer player, Component title, Component under) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(12, 60, 20));
        player.connection.send(new ClientboundSetSubtitleTextPacket(under));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    /** What she kept has been listened to, to the end. */
    public static void kept(ServerPlayer player) {
        Chronicle.learn(player, "echo.kept");
        dragonheroes.Gestas.did(player, "echo_voice", 1);
    }

    /** They hold an ear to a shell. */
    public static void listen(ServerPlayer player, int voice) {
        player.sendSystemMessage(Component.translatable("shell.dragon_deep." + voice).withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC));
        if (!Visitor.heard(player, voice) || voice == 0) return;
        Chronicle.learn(player, "echo.shells");
        dragonheroes.Gestas.did(player, "echo_shell", 1);
        long n = Visitor.of(player).voices().stream().filter(v -> v > 0).count();
        player.sendOverlayMessage(Component.translatable("message.dragon_deep.shells", n, ShellBlock.VOICES));
        if (n >= ShellBlock.VOICES) deed(player, "voices");
        dragonheroes.Dealings.teach(player, "story", 10);
    }
}
