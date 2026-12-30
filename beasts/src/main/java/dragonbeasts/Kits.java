package dragonbeasts;

import net.minecraft.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

/** Which creature knows what. */
public final class Kits {
    private static final Map<EntityType<?>, Kit> ALL = new IdentityHashMap<>();

    private Kits() {
    }

    static void add(EntityType<?> type, Kit kit) {
        ALL.put(type, kit);
        for (Trick t : kit.tricks) {
            Voices.add(t.name);
            Voices.add(t.name + ".act");
        }
    }

    /** For another mod, when all are loaded: a creature of it knows what one of the game knows, not more and not less. */
    public static void twin(EntityType<?> ours, EntityType<?> like, Kit.Other other) {
        Kit kit = ALL.get(like);
        if (kit != null) ALL.put(ours, new Kit(kit, other));
    }

    @Nullable
    public static Kit of(EntityType<?> type) {
        return ALL.get(type);
    }

    public static Collection<Map.Entry<EntityType<?>, Kit>> all() {
        return Collections.unmodifiableCollection(ALL.entrySet());
    }

    static void load() {
        Undead.load();
        Bones.load();
        Crawlers.load();
        Ends.load();
        Raiders.load();
        Nether.load();
        Waters.load();
        Wilds.load();
    }
}
