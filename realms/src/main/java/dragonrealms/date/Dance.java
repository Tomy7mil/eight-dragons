package dragonrealms.date;

import dragonrealms.bond.Bonds;
import dragonrealms.bond.Dear;
import dragonrealms.bond.Ground;
import dragonrealms.bond.Soul;
import dragonrealms.bond.Tie;
import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Talk.Answer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Two who turn around each other in time; the player gives the steps. */
public final class Dance extends Scene {
    private static final int READY = 26, FIRST = 46;

    private final Soul soul;
    private final Actor other;
    private final @Nullable Runnable then;
    private final Vec3 middle;
    private final double start;
    private final List<Integer> beats = new ArrayList<>(), steps = new ArrayList<>();
    private final int tune, last;
    private double turned, to;
    private int made, grade, best, streak;
    @Nullable
    private Entity mount;

    private Dance(ServerPlayer player, Soul soul, Citizen who, @Nullable Runnable then) {
        super(player.level(), player);
        this.soul = soul;
        this.then = then;
        this.middle = middle(player);
        Vec3 way = who.position().subtract(player.position()).horizontal();
        this.start = way.lengthSqr() < 0.01 ? 0 : Math.atan2(-way.z, -way.x);
        this.other = new Actor(who);
        this.other.eyes = player;
        this.actors.add(this.other);
        this.other.go(this.at(Math.PI), 0);
        this.tune = player.getRandom().nextInt(3);
        var dice = player.getRandom();
        int before = -1;
        for (int i = 0; i < 27; i++) {
            this.beats.add(i < 9 ? 15 : i < 18 ? 13 : 11);
            int step = dice.nextInt(4);
            // the same one twice at most, and never at first
            if (step == before) step = (step + 1 + dice.nextInt(3)) % 4;
            this.steps.add(before = step);
        }
        this.last = READY + FIRST + this.beats.stream().mapToInt(Integer::intValue).sum();
    }

    static void begin(ServerPlayer player, Soul soul, Citizen who, @Nullable Runnable then) {
        if (who.isRemoved() || !who.isAlive() || who.level() != player.level() || Dates.in(player) != null || !player.isAlive()) {
            if (then != null) then.run();
            return;
        }
        Dates.begin(new Dance(player, soul, who, then));
    }

    public static void open(ServerPlayer player, Citizen who) {
        ask(player, who);
    }

    static Answer ask(ServerPlayer player, Citizen who) {
        Soul soul = Bonds.of(player).meet(who);
        begin(player, soul, who, null);
        return new Answer(null, false);
    }

    /** Where there is most room close by. */
    private static Vec3 middle(ServerPlayer player) {
        var level = player.level();
        Vec3 best = player.position();
        int most = -1;
        for (BlockPos p : BlockPos.withinManhattan(player.blockPosition(), 3)) {
            int free = 0;
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) if (Ground.stands(level, p.offset(x, 0, z))) free++;
            if (free <= most || !Ground.stands(level, p) || !Ground.clear(level, player, Vec3.atBottomCenterOf(p)) && !p.equals(player.blockPosition())) continue;
            most = free;
            best = Ground.floor(level, Vec3.atBottomCenterOf(p), 1);
            if (free == 9) break;
        }
        return best == null ? player.position() : best;
    }

    private Vec3 at(double more) {
        double a = this.start + this.turned + more;
        return this.middle.add(Math.cos(a) * 0.4, 0, Math.sin(a) * 0.4);
    }

    private static float yaw(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
    }

    @Override
    void play() {
        ServerPlayer p = this.host();
        if (this.t == 1) {
            this.mount = this.seat(p, p.position(), p.position());
            if (this.mount == null) {
                this.broken(p);
                return;
            }
            DateNet.send(p, new DateNet.Steps(this.id, this.other.body.getId(), this.middle, READY + FIRST, this.beats, this.steps, this.tune));
        }
        if (this.mount == null || !this.seated(p)) {
            this.broken(p);
            return;
        }
        Vec3 one = this.at(0), two = this.at(Math.PI);
        if (this.t <= READY) {
            float in = this.t / (float) READY;
            Vec3 feet = this.mount.position().subtract(0, 0.6, 0);
            this.mount.setPos(feet.add(one.subtract(feet).scale(in * in)).add(0, 0.6, 0));
            if (this.t == READY) {
                this.other.rest(Act.WALTZ);
                this.pose(p, Act.WALTZ, 1200);
            }
            return;
        }
        int since = this.t - READY - FIRST;
        if (since >= -24) {
            this.turned += (this.to - this.turned) * 0.16;
            // the music for everybody else; the player hears what belongs to the steps
            int at = 0;
            for (int i = 0; i < this.beats.size(); i++) {
                if (at == since) {
                    this.to += Math.PI / 7;
                    Tune.beat(this.tune, i, false, (sound, volume, pitch) -> this.level.playSound(p, this.middle.x, this.middle.y + 1, this.middle.z, sound.value(), SoundSource.RECORDS, volume, pitch));
                }
                at += this.beats.get(i);
            }
        }
        this.mount.setPos(one.add(0, 0.6, 0));
        Citizen body = this.other.body;
        body.setDeltaMovement(Vec3.ZERO);
        body.setPos(two);
        float yaw = yaw(two, one);
        body.setYRot(yaw);
        body.setYBodyRot(yaw);
        body.needsSync = true;
        if (this.t > this.last + 24) this.end();
    }

    @Override
    void stepped(ServerPlayer player, int grade) {
        if (this.made >= this.steps.size()) return;
        this.made++;
        this.grade += Math.clamp(grade, 0, 2);
        this.streak = grade > 0 ? this.streak + 1 : 0;
        this.best = Math.max(this.best, this.streak);
        Citizen who = this.other.body;
        if (grade == 2) this.level.sendParticles(ParticleTypes.NOTE, this.middle.x, this.middle.y + 2.1, this.middle.z, 0, player.getRandom().nextFloat(), 0, 0, 1);
        if (this.streak > 0 && this.streak % 6 == 0) this.level.sendParticles(ParticleTypes.HEART, this.middle.x, this.middle.y + 2.1, this.middle.z, 4, 0.4, 0.2, 0.4, 0);
        if (grade == 0 && this.made % 2 == 0) this.level.playSound(null, who, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 0.5F, 0.8F);
    }

    private void end() {
        ServerPlayer p = this.host();
        Citizen who = this.other.body;
        float share = this.grade / (2F * this.steps.size());
        this.clean();
        Tie tie = Dear.bind(p, this.soul.id);
        int day = Dear.day(p);
        boolean love = tie.couple() || Dear.free(p, who) && Dear.heart(p, this.soul.id) >= 8;
        boolean today = Dear.lately(tie, "dance", day, 1);
        Dear.mark(tie, "dance", day);
        if (!today) {
            Dear.like(p, this.soul.id, 2 + Math.round(share * 4), "dance");
            if (love) Dear.warm(p, this.soul, 3 + Math.round(share * 8), Dear.Way.PLAY);
            this.soul.remember("dance");
        }
        String how = share > 0.8 ? "great" : share > 0.45 ? "good" : "poor";
        dragonrealms.people.Said.tell(who, Component.translatable("date.dragon_realms.danced." + how + "." + p.getRandom().nextInt(2), Story.call(p, this.soul)));
        Dear.tell(p, Story.text("danced.result", Math.round(share * 100), this.best));
        if (share > 0.45 && tie.couple()) Moment.after(p, this.soul, who, Moment.Kind.HUG, this.then);
        else if (this.then != null) this.then.run();
    }

    @Override
    void choose(ServerPlayer player, int answer) {
        if (answer == DateNet.LEAVE) this.broken(null);
    }

    @Override
    void broken(@Nullable ServerPlayer who) {
        this.clean();
        if (this.then != null) this.then.run();
    }
}
