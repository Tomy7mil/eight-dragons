package dragonrealms.bond;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The names of those who belong to somebody, for whoever wants to tell of them. */
public final class Kinsfolk {
    private Kinsfolk() {
    }

    /** Those who go with them. */
    public static List<Component> friends(ServerPlayer player) {
        Soul spouse = Bonds.of(player).spouse(player.getUUID());
        return Bonds.of(player).all(player.getUUID()).stream().filter(s -> s != spouse && s.birth == null).limit(24).map(s -> (Component) s.title()).toList();
    }

    /** Whom they have married, and their children. */
    public static List<Component> family(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        UUID id = player.getUUID();
        List<Component> all = new ArrayList<>();
        Soul spouse = bonds.spouse(id);
        if (spouse != null) all.add(spouse.title());
        for (Soul s : bonds.souls()) if (s != spouse && s.birth != null && s.birth.parents.contains(id) && all.size() < 24) all.add(s.title());
        return all;
    }
}
