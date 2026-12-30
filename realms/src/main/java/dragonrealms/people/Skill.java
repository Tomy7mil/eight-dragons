package dragonrealms.people;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;

/** What the life among people teaches, where Path of the Dragon is installed. */
public final class Skill {
    private static final boolean THERE = ModList.get().isLoaded("dragon_skills");

    private Skill() {
    }

    /** @param kind a word of its own for every kind of thing, as doing the same over and over teaches less and less */
    public static void teach(ServerPlayer player, String kind, float amount) {
        if (THERE) Link.teach(player, kind, amount);
    }

    private static final class Link {
        static void teach(ServerPlayer player, String kind, float amount) {
            dragonskills.Progress.teach(player, kind, amount);
        }
    }
}
