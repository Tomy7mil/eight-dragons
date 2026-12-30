package dragonlegends.fight;

import dragonlegends.DragonLegends;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

/** Where the pieces of the dragon are that can be hit, when it stands on the ground: the game only knows how it lies on its perch. */
public final class Body {
    private Body() {
    }

    public static void place(EnderDragon d, boolean sits, boolean limp) {
        if (!sits) return;
        EnderDragonPart[] all = d.getSubEntities();
        // it bends down to breathe: what it breathes comes out of its mouth
        Show show = d.getData(DragonLegends.SHOW);
        long t = d.level().getGameTime() - show.since();
        boolean blows = (show.pose() == Pose.BREATH || show.pose() == Pose.BEAM) && t > 15 && t < show.length() - 8;
        // head, neck and body, three pieces of the tail, and the two wings on which it leans
        put(d, all[0], limp ? 6.2 : blows ? 6.2 : 6.6, 0, limp ? 0.2 : blows ? 1.8 : 3.4);
        put(d, all[1], 4.1, 0, limp ? 0.2 : 2.2);
        put(d, all[2], 0.2, 0, limp ? 0 : 1);
        for (int i = 0; i < 3; i++) put(d, all[3 + i], -4.4 - 2.7 * i, 0, limp ? 0 : 0.9 - 0.4 * i);
        put(d, all[6], -0.2, 4.2, limp ? 0 : 1.7);
        put(d, all[7], -0.2, -4.2, limp ? 0 : 1.7);
    }

    public static void put(EnderDragon d, EnderDragonPart part, double ahead, double side, double up) {
        float y = d.getYRot() * Mth.DEG_TO_RAD, s = Mth.sin(y), c = Mth.cos(y);
        part.xo = part.xOld = part.getX();
        part.yo = part.yOld = part.getY();
        part.zo = part.zOld = part.getZ();
        part.setPos(d.getX() + s * ahead + c * side, d.getY() + up, d.getZ() - c * ahead + s * side);
    }
}
