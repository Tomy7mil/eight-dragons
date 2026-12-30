package dragonrealms.bond;

import dragonrealms.people.Minds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Places where they have been through something together. Whoever comes by there again some days later says so. */
final class Past {
    private static final int MOST = 24;

    private Past() {
    }

    static void mark(Soul soul, String kind, Entity where, String what) {
        if (!(where.level() instanceof ServerLevel level)) return;
        String at = level.dimension().identifier() + "|" + where.getBlockX() + "|" + where.getBlockZ();
        // two things in the same place: the greater one stays
        soul.spots.removeIf(s -> s.startsWith(kind + "|") && near(s, level, where.position(), 30));
        soul.spots.addFirst(kind + "|" + at + "|" + Minds.day(level) + "|" + what);
        while (soul.spots.size() > MOST) soul.spots.removeLast();
    }

    private static boolean near(String spot, ServerLevel level, Vec3 at, double range) {
        String[] p = spot.split("\\|", -1);
        if (p.length < 6 || !p[1].equals(level.dimension().identifier().toString())) return false;
        try {
            double x = Integer.parseInt(p[2]) - at.x, z = Integer.parseInt(p[3]) - at.z;
            return x * x + z * z < range * range;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** "It was here that we brought down that dragon." */
    static void recall(Companion who, ServerPlayer lead) {
        if (who.bond() == null || who.bond().spots.isEmpty() || !(who.level() instanceof ServerLevel level) || who.distanceToSqr(lead) > 200) return;
        int day = Minds.day(level);
        for (int i = 0; i < who.bond().spots.size(); i++) {
            String s = who.bond().spots.get(i);
            if (!near(s, level, who.position(), 22)) continue;
            String[] p = s.split("\\|", -1);
            int then = Integer.parseInt(p[4]);
            if (day - then < 1) continue;
            Component what = p[5].isEmpty() ? Component.empty() : Component.translatable(p[5]);
            if (!Quips.say(who, lead, "recall." + p[0], 2400, what, day - then)) continue;
            // told: not again for some days
            who.bond().spots.set(i, p[0] + "|" + p[1] + "|" + p[2] + "|" + p[3] + "|" + (day + 4) + "|" + p[5]);
            return;
        }
    }
}
