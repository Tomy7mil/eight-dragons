package dragonrelics.network;

import dragonrelics.client.Fx;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Only runs on clients, so the client classes are never loaded by a dedicated server. */
final class ClientBridge {
    private ClientBridge() {
    }

    static void effect(Payloads.Effect payload, IPayloadContext context) {
        Fx.start(payload);
    }
}
