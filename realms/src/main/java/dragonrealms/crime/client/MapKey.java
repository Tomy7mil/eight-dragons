package dragonrealms.crime.client;

import dragonrealms.crime.Payloads;
import net.minecraft.client.input.KeyEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** The key of the maps and the plan of the place, for the other maps. */
public final class MapKey {
    private MapKey() {
    }

    /** Whether one is in a place that has a plan. */
    public static boolean somewhere() {
        return !LawHud.place().isEmpty();
    }

    /** Asks for the plan; it opens when it comes. */
    public static void plan() {
        ClientPacketDistributor.sendToServer(new Payloads.Read(0));
    }

    public static boolean is(KeyEvent event) {
        return LawHud.MAP.matches(event);
    }
}
