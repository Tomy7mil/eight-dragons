package dragonrealms.date;

import dragonrealms.bond.Companion;
import dragonrealms.bond.Dear;
import dragonrealms.bond.Ground;
import dragonrealms.bond.Soul;
import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Talk.Answer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Hand in hand, as long as they walk: at the left side of the player, one step after the other. Whoever runs, jumps, fights or takes something with both hands lets go for a moment. */
public final class Hands implements Drive {
    private static final Map<UUID, Hands> ALL = new HashMap<>();

    private final ServerPlayer player;
    private final Companion mate;
    private int held;
    /** where the player was a tick ago, and how far they have come since */
    private Vec3 was, move = Vec3.ZERO;

    private Hands(ServerPlayer player, Companion mate) {
        this.player = player;
        this.mate = mate;
        this.was = player.position();
    }

    public static boolean on(ServerPlayer player, Companion mate) {
        Hands h = ALL.get(player.getUUID());
        return h != null && h.mate == mate;
    }

    public static Answer toggle(ServerPlayer player, Companion mate) {
        if (on(player, mate)) {
            off(player);
            return Answer.bye(Story.text("hand.off"));
        }
        off(player);
        Dear.follow(player, mate.bond());
        ALL.put(player.getUUID(), new Hands(player, mate));
        player.sendOverlayMessage(Story.text("hand.hint").withColor(0xF8D8A8));
        return Answer.bye(Story.text("hand.on", Story.call(player, mate.bond())));
    }

    static void off(ServerPlayer player) {
        Hands h = ALL.remove(player.getUUID());
        if (h == null) return;
        if (h.mate.drive == h) h.mate.drive = null;
        if (h.held > 0) DateNet.still(player);
        if (!h.mate.isRemoved()) h.mate.act(Act.IDLE);
    }

    static void clear() {
        ALL.clear();
    }

    static void tick() {
        for (Hands h : List.copyOf(ALL.values())) h.look();
    }

    private boolean close() {
        double speed = this.move.horizontalDistance();
        return this.player.onGround() && !this.player.isSprinting() && !this.player.isCrouching() && !this.player.isPassenger() && !this.player.isInWater() && !this.player.isUsingItem() && this.player.getOffhandItem().isEmpty() && speed < 0.27 && !this.mate.battle().on() && this.mate.distanceToSqr(this.player) < 9 && !this.mate.isInWater();
    }

    private void look() {
        this.move = this.player.position().subtract(this.was).horizontal();
        this.was = this.player.position();
        if (this.mate.isRemoved() || !this.mate.isAlive() || this.mate.down() || this.player.hasDisconnected() || !this.player.isAlive() || this.mate.level() != this.player.level() || this.mate.bond() == null || this.mate.bond().life != Soul.Life.BAND || this.mate.bond().order != Soul.Order.FOLLOW) {
            off(this.player);
            return;
        }
        if (this.close() && dragonrealms.people.Folks.visitor(this.mate) == null && Dates.in(this.player) == null && (this.mate.drive == null || this.mate.drive == this)) this.mate.drive = this;
        else if (this.mate.drive == this) this.mate.drive = null;
        boolean on = this.mate.drive == this;
        if (on && this.held++ % 40 == 0) DateNet.pose(this.player, Act.LEFT_HAND, 60);
        if (!on && this.held > 0) {
            this.held = 0;
            DateNet.still(this.player);
            this.mate.act(Act.IDLE);
        }
    }

    @Override
    public boolean tick(ServerLevel level, Citizen who) {
        // where the player will be when this is seen
        Vec3 move = this.move, ahead = Vec3.directionFromRotation(0, this.player.yBodyRot);
        Vec3 to = this.player.position().add(move.scale(3.2)).add(new Vec3(ahead.z, 0, -ahead.x).scale(0.72));
        Vec3 floor = Ground.floor(level, to, 1);
        if (floor == null || !Ground.clear(level, this.player, floor)) floor = Ground.floor(level, this.player.position().subtract(ahead.scale(0.9)), 1);
        if (floor == null) return true;
        Vec3 way = floor.subtract(who.position());
        double far = way.length();
        this.mate.stride.stop();
        who.setPos(who.position().add(way.scale(Math.min(1, (move.lengthSqr() > 0.001 ? 0.34 : 0.2) / Math.max(far, 0.01)))));
        who.needsSync = true;
        float yaw = net.minecraft.util.Mth.approachDegrees(who.getYRot(), this.player.yBodyRot, 14);
        who.setYRot(yaw);
        who.setYBodyRot(yaw);
        who.act(far < 0.5 ? Act.HOLD_HANDS : Act.IDLE);
        if (who.tickCount % 90 < 40) who.getLookControl().setLookAt(this.player, 20, 20);
        return true;
    }

    @Override
    public void touched(ServerPlayer by, Citizen who) {
        if (who.drive == this) who.drive = null;
        dragonrealms.people.Folks.talk(by, who);
    }
}
