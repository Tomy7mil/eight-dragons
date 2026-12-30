package dragonheroes.client;

import dragonpacks.Packs;
import dragonpacks.network.Payloads;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Only loaded with Dragon Packs. */
final class PackLink {
    private PackLink() {
    }

    static boolean worn() {
        return !Packs.worn(Minecraft.getInstance().player).isEmpty();
    }

    /** The server opens it. */
    static void open() {
        if (worn()) ClientPacketDistributor.sendToServer(new Payloads.Open());
        else {
            Minecraft.getInstance().gui.setScreen(null);
            Minecraft.getInstance().player.sendOverlayMessage(Ui.text("no_pack"));
        }
    }

    static Options.Option buttons() {
        return Options.toggle(Ui.text("option.buttons"), Ui.text("option.buttons.tip"), dragonpacks.Config.CHEST_BUTTONS, dragonpacks.Config.SPEC::save);
    }

    static void tidy() {
        ClientPacketDistributor.sendToServer(new Payloads.TidyAll());
    }
}
