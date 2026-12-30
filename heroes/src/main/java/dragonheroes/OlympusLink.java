package dragonheroes;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

/** The only class that touches Wrath of Olympus; not loaded without it. */
final class OlympusLink {
    private OlympusLink() {
    }

    /** The gods look at who comes. */
    static void look() {
        olympus.boss.Boss.might = Giants::measure;
    }

    static void fx(ServerLevel level, String kind, String theme, Vec3 at, float scale, int life) {
        Payloads.fx(level, FxKind.valueOf(kind), Theme.valueOf(theme), at, scale, life);
    }

    static void fx(ServerLevel level, String kind, String theme, Vec3 at, Vec3 way, float scale, float extra, int life, int entity) {
        Payloads.fx(level, FxKind.valueOf(kind), Theme.valueOf(theme), at, way, scale, extra, life, entity);
    }
}
