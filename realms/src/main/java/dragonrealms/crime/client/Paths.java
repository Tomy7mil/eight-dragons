package dragonrealms.crime.client;

import dragonrealms.DragonRealms;
import net.minecraft.network.chat.Component;

/** The light and the arrow that lead somewhere, for other parts. */
public final class Paths {
    private Paths() {
    }

    public static void lead(double x, double y, double z, Component name) {
        Wayfinder.to(x, y, z, name, DragonRealms.id("textures/block/way/icon/gate.png"));
    }

    /** To somewhere in another world too: between ours and the Nether the way is worked out. */
    public static void lead(String world, double x, double y, double z, Component name, net.minecraft.resources.Identifier icon) {
        Wayfinder.to(world, x, y, z, name, icon);
    }

    public static boolean leads(double x, double z) {
        return Wayfinder.leads(x, z);
    }
}
