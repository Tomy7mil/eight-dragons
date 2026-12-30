package dragonrelics.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** What tooltips ask the client. */
public final class ClientAccess {
    private ClientAccess() {
    }

    @Nullable
    public static Player player() {
        return Minecraft.getInstance().player;
    }

    public static Component useKey() {
        return ClientRelics.USE.getTranslatedKeyMessage();
    }
}
