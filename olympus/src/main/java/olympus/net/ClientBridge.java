package olympus.net;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import olympus.client.ClientEffects;

/** Client side of the payloads. Only runs on clients, so the client classes are never loaded by a dedicated server. */
final class ClientBridge {
    private ClientBridge() {
    }

    static void effect(Payloads.Effect payload, IPayloadContext context) {
        ClientEffects.onEffect(payload);
    }
}
