package dragonpacks.network;

import dragonpacks.client.Sway;
import dragonpacks.client.TrashTab;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Only runs on clients, so the client classes are never loaded by a dedicated server. */
final class ClientBridge {
    private ClientBridge() {
    }

    static void bin(Payloads.Bin payload, IPayloadContext context) {
        TrashTab.bin(payload.stack());
    }

    static void bite(Payloads.Bite payload, IPayloadContext context) {
        Sway.bite(context.player().level().getEntity(payload.entity()));
    }
}
