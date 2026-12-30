package dragonrealms.build;

import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/** Where things are in a place, for those who are sent there. */
public final class Leads {
    private Leads() {
    }

    /** @param what tavern, board, temple or ruler. Null if its drawing is not at hand yet, or there is nothing of the kind */
    @Nullable
    public static BlockPos spot(ServerLevel level, Realm realm, String what) {
        Guide guide = Guides.of(level, realm);
        if (guide == null) return null;
        BlockPos c = realm.centre();
        if (what.equals("board")) {
            Mark best = null;
            for (Mark mark : guide.marks) if (mark.sort() == Mark.Sort.BOARD && (best == null || mark.at().distSqr(BlockPos.ZERO) < best.at().distSqr(BlockPos.ZERO))) best = mark;
            return best == null ? null : best.at().offset(c);
        }
        for (String id : what.equals("ruler") ? new String[]{"town_hall", "palace", "tavern"} : new String[]{what}) for (Guide.Lodge l : guide.lodges) if (l.id().equals(id) && l.door() != null) return l.door().offset(c);
        return null;
    }
}
