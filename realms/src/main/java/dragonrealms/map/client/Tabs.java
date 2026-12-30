package dragonrealms.map.client;

import dragonheroes.client.Press;
import dragonrealms.DragonRealms;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;

/** The three maps are one book: the world, the realms, and the place where one is. */
public final class Tabs {
    public static final int WORLD = 0, REALMS = 1, PLACE = 2, WIDE = 56;

    private Tabs() {
    }

    public static MutableComponent text(String key, Object... with) {
        return Component.translatable("map." + DragonRealms.ID + "." + key, with);
    }

    /** @param now the one that is open */
    public static List<Press> make(int x, int y, int now) {
        List<Press> all = new ArrayList<>();
        String[] names = {"world", "realms", "place"};
        for (int i = 0; i < 3; i++) {
            int to = i;
            Press press = new Press(x + i * (WIDE + 2), y, WIDE, 15, text("tab." + names[i]), () -> {
                if (to != now) go(to);
            }).chosen(() -> to == now);
            if (i == PLACE && !dragonrealms.crime.client.MapKey.somewhere()) {
                press.active = false;
                press.tip(text("tab.place.none"));
            }
            all.add(press);
        }
        return all;
    }

    public static void go(int to) {
        switch (to) {
            case WORLD -> Minecraft.getInstance().gui.setScreen(new MapScreen());
            case REALMS -> dragonrealms.accord.client.ChartClient.open(Minecraft.getInstance().gui.screen());
            default -> dragonrealms.crime.client.MapKey.plan();
        }
    }
}
