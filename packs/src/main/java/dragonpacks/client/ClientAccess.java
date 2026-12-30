package dragonpacks.client;

import dragonpacks.Packs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** What tooltips ask the client. */
public final class ClientAccess {
    private ClientAccess() {
    }

    public static Component openKey() {
        return PackKeys.OPEN.getTranslatedKeyMessage();
    }

    /** Whether it is the pack on the own back, and nobody can see it there. */
    public static boolean hidden(ItemStack pack) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && Packs.hidden(player) && ItemStack.matches(Packs.worn(player), pack);
    }
}
