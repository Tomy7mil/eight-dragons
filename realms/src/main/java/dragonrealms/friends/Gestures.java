package dragonrealms.friends;

import dragonrealms.date.Company;
import dragonrealms.date.Dates;
import dragonrealms.people.Act;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What two do with their hands: signs, which end when one walks away, and walking hand in hand, which takes a rest whenever one of them runs, jumps or needs both hands. */
final class Gestures {
    private static final class Hold {
        final ServerPlayer one, two;
        boolean on;
        int t;

        Hold(ServerPlayer one, ServerPlayer two) {
            this.one = one;
            this.two = two;
        }
    }

    private static final Map<ServerPlayer, Vec3> SIGNS = new HashMap<>();
    private static final List<Hold> HOLDS = new ArrayList<>();

    private Gestures() {
    }

    static void clear() {
        SIGNS.clear();
        HOLDS.clear();
    }

    static void began(ServerPlayer player) {
        SIGNS.put(player, player.position());
    }

    static boolean hand(ServerPlayer one, ServerPlayer two) {
        for (Hold h : HOLDS) if (h.one == one && h.two == two || h.one == two && h.two == one) return true;
        return false;
    }

    static void take(ServerPlayer one, ServerPlayer two) {
        let(one);
        let(two);
        HOLDS.add(new Hold(one, two));
        for (ServerPlayer p : new ServerPlayer[]{one, two}) p.sendOverlayMessage(Asks.text("hand.how").withColor(0xE9D8B0));
    }

    static void let(ServerPlayer player) {
        for (Hold h : List.copyOf(HOLDS)) if (h.one == player || h.two == player) {
            HOLDS.remove(h);
            if (h.on) for (ServerPlayer p : new ServerPlayer[]{h.one, h.two}) if (!p.hasDisconnected()) Company.still(p);
        }
    }

    static void gone(ServerPlayer player) {
        let(player);
        SIGNS.remove(player);
    }

    private static boolean calm(ServerPlayer p) {
        return p.onGround() && !p.isSprinting() && !p.isCrouching() && !p.isPassenger() && !p.isInWater() && !p.isUsingItem() && !Friends.fights(p) && Dates.in(p) == null;
    }

    static void tick(MinecraftServer server) {
        if (!SIGNS.isEmpty()) SIGNS.entrySet().removeIf(e -> {
            ServerPlayer p = e.getKey();
            if (p.hasDisconnected() || p.isRemoved()) return true;
            if (p.position().distanceToSqr(e.getValue()) < 0.09) return p.tickCount % 240 == 0;
            Company.still(p);
            return true;
        });
        for (Hold h : List.copyOf(HOLDS)) {
            h.t++;
            if (h.one.hasDisconnected() || h.two.hasDisconnected() || !h.one.isAlive() || !h.two.isAlive() || h.one.isRemoved() || h.two.isRemoved() || h.one.level() != h.two.level() || h.one.distanceToSqr(h.two) > 24 * 24) {
                let(h.one);
                continue;
            }
            Vec3 way = h.two.position().subtract(h.one.position());
            float turned = Math.abs(Mth.wrapDegrees(h.one.yBodyRot - h.two.yBodyRot));
            boolean on = calm(h.one) && calm(h.two) && way.horizontalDistance() < (h.on ? 1.9 : 1.5) && Math.abs(way.y) < 0.6 && turned < (h.on ? 80 : 60);
            if (on && (!h.on || h.t % 40 == 0)) {
                // who has the other one at the left gives the left hand
                Vec3 ahead = Vec3.directionFromRotation(0, h.one.yBodyRot);
                boolean left = new Vec3(ahead.z, 0, -ahead.x).dot(way) > 0;
                Company.gesture(h.one, left ? Act.LEFT_HAND : Act.HOLD_HANDS, 60);
                Company.gesture(h.two, left ? Act.HOLD_HANDS : Act.LEFT_HAND, 60);
            } else if (!on && h.on) {
                Company.still(h.one);
                Company.still(h.two);
            }
            h.on = on;
        }
    }
}
