package dragonaether;

import dragonaether.portal.SnowFrame;
import dragonheroes.Chronicle;
import dragonheroes.Gestas;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import olympus.Tasks;

/** What players find out about the Aether, and what they are told when they come for the first time. */
public final class Learnt {
    private Learnt() {
    }

    /** One of the deeds that are written in the pages of the mod. */
    public static void deed(ServerPlayer player, String name) {
        var advancement = player.level().getServer().getAdvancements().get(DragonAether.id(name));
        if (advancement != null) player.getAdvancements().award(advancement, "done");
    }

    /** A door is open in front of them. */
    public static void lit(ServerPlayer player) {
        Chronicle.learn(player, "aether.door");
        Gestas.did(player, "aether_door", 1);
    }

    /** They have come through. */
    public static void arrive(ServerPlayer player, SnowFrame frame) {
        Traveller.home(player, frame.middle());
        Chronicle.learn(player, "aether.door");
        Chronicle.learn(player, "aether");
        deed(player, "root");
        title(player, Component.translatable("dimension.dragon_aether.aether").withColor(0xCFE4FF), Component.translatable("message.dragon_aether.arrive"));
        if (!Traveller.mark(player, "arrived")) return;
        // one thing after the other, when the title has gone
        say(player, 90, "sea");
        say(player, 190, "silver");
        say(player, 290, "home");
    }

    private static void say(ServerPlayer player, int ticks, String key) {
        Tasks.later(player.level(), ticks, () -> {
            if (player.isAlive() && !player.hasDisconnected()) player.sendSystemMessage(Component.translatable("message.dragon_aether.first." + key).withStyle(ChatFormatting.AQUA));
        });
    }

    public static void title(ServerPlayer player, Component title, Component under) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(12, 60, 20));
        player.connection.send(new ClientboundSetSubtitleTextPacket(under));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    /** A cowling gave them something for their silver. */
    public static void barter(ServerPlayer player) {
        Chronicle.learn(player, "aether.cowling");
        Gestas.did(player, "aether_barter", 1);
        deed(player, "barter");
    }
}
