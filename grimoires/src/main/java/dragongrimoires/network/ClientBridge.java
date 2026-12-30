package dragongrimoires.network;

import dragongrimoires.client.ClientMagic;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client side of the payloads. Only runs on clients, so the client classes are never loaded by a dedicated server. */
final class ClientBridge {
    private ClientBridge() {
    }

    static void select(Payloads.Select payload, IPayloadContext context) {
        ClientMagic.selected = payload.spell();
    }

    static void mana(Payloads.Mana payload, IPayloadContext context) {
        ClientMagic.setMana(payload.mana(), payload.max());
    }

    static void cooldown(Payloads.Cooldown payload, IPayloadContext context) {
        ClientMagic.setCooldown(payload.spell(), payload.ticks());
    }

    static void casting(Payloads.Casting payload, IPayloadContext context) {
        ClientMagic.onCasting(payload.entity(), payload.spell(), payload.time(), payload.phase());
    }

    static void effect(Payloads.Effect payload, IPayloadContext context) {
        ClientMagic.onEffect(payload);
    }
}
