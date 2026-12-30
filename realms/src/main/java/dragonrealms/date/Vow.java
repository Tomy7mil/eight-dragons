package dragonrealms.date;

import dragonrealms.bond.Soul;
import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Said;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Before the priest: what the player promises, what the other one says to that, and a kiss. */
public final class Vow extends Scene {
    /** the sort of an evening in which both stand, see {@link DateNet.Begin} */
    static final int STANDING = 4;

    private final Soul soul;
    private final Actor other;
    private final Runnable then;
    private int said = -1;

    private Vow(ServerPlayer player, Soul soul, Citizen who, Runnable then) {
        super(player.level(), player);
        this.soul = soul;
        this.then = then;
        this.other = new Actor(who);
        this.other.eyes = player;
        this.actors.add(this.other);
        var way = who.position().subtract(player.position()).horizontal();
        way = way.lengthSqr() < 0.04 ? net.minecraft.world.phys.Vec3.directionFromRotation(0, player.getYRot()) : way.normalize();
        this.other.go(player.position().add(way.scale(1.15)), (float) Math.toDegrees(Math.atan2(way.x, -way.z)));
        DateNet.send(player, new DateNet.Begin(this.id, List.of(player.getId(), who.getId()), player.position().add(way.scale(0.57)), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), STANDING, true, List.of(Story.text("vow.part"))));
        List<Component> all = new ArrayList<>();
        for (int i = 0; i < 3; i++) all.add(Story.text("vow." + i));
        this.line(who.getId(), Story.text("vow.ask"), Component.empty(), all, 80);
    }

    public static void begin(ServerPlayer player, Soul soul, Citizen who, Runnable then) {
        if (Dates.in(player) != null || who.isRemoved()) {
            then.run();
            return;
        }
        Dates.begin(new Vow(player, soul, who, then));
    }

    private void line(int speaker, Component line, Component said, List<Component> answers, int mood) {
        DateNet.send(this.host(), new DateNet.Line(this.id, speaker, line, said, answers, mood, 0, 0, Component.empty(), 600));
    }

    @Override
    void play() {
        if (this.said < 0) {
            if (this.t > 700) this.choose(this.host(), 0);
            return;
        }
        if (this.t == this.said + 95) this.kiss();
    }

    private void kiss() {
        ServerPlayer p = this.host();
        Citizen who = this.other.body;
        this.clean();
        Moment.wed(p, this.soul, who, this.then);
    }

    @Override
    void choose(ServerPlayer player, int answer) {
        if (this.said >= 0) {
            if (this.t > this.said + 16) this.kiss();
            return;
        }
        this.said = this.t;
        int n = Math.clamp(answer, 0, 2);
        this.pose(player, Act.TOUCHED, 60);
        this.other.act(Act.TOUCHED, 90);
        this.line(this.other.body.getId(), Component.translatable("date.dragon_realms.vow.reply." + player.getRandom().nextInt(Math.max(1, Said.count("date.dragon_realms.vow.reply")))), Story.text("vow." + n), List.of(), 100);
    }

    @Override
    void broken(@Nullable ServerPlayer who) {
        this.clean();
        this.then.run();
    }
}
