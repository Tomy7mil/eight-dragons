package olympus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import olympus.boss.BossKind;
import org.jspecify.annotations.Nullable;

/** What the items ask for on the client, so that a dedicated server never loads its classes. */
public final class ClientAccess {
    private ClientAccess() {
    }

    @Nullable
    public static Player player() {
        return Minecraft.getInstance().player;
    }

    /** @param north whether it is the Edda, and not the Theogony */
    public static void openBook(@Nullable BossKind kind, boolean north) {
        Minecraft.getInstance().gui.setScreen(new TheogonyScreen(kind, north));
    }
}
