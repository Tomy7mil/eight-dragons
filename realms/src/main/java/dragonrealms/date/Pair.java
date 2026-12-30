package dragonrealms.date;

import dragonheroes.Chimes;
import dragonrealms.bond.Ground;
import dragonrealms.people.Act;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Two players who do something together with the whole body: an embrace between friends, a hand against the other one, a dance. Both are led to where they belong, and stand there again afterwards. */
public final class Pair extends Scene {
    public enum Kind {
        /** ticks that it takes, and how far each stands from the middle */
        HUG(96, 0.31), FIVE(58, 0.5), DANCE(0, 0.4);

        final int lasts;
        final double far;

        Kind(int lasts, double far) {
            this.lasts = lasts;
            this.far = far;
        }
    }

    private static final int THERE = 14, READY = 26, FIRST = 46;

    private final Kind kind;
    private final Vec3 middle;
    private final double start;
    private final Entity[] mounts = new Entity[2];
    private final Vec3[] from = new Vec3[2];
    // only for a dance
    private final List<Integer> beats = new ArrayList<>(), steps = new ArrayList<>();
    private final int tune, last;
    private double turned, to;
    private final int[] made = new int[2], grade = new int[2], streak = new int[2], best = new int[2];

    private Pair(ServerPlayer one, ServerPlayer two, Kind kind, Vec3 middle) {
        super(one.level(), one);
        this.players.add(two);
        this.kind = kind;
        this.middle = middle;
        Vec3 way = one.position().subtract(two.position()).horizontal();
        this.start = way.lengthSqr() < 0.01 ? 0 : Math.atan2(way.z, way.x);
        this.tune = one.getRandom().nextInt(3);
        int before = -1;
        if (kind == Kind.DANCE) for (int i = 0; i < 27; i++) {
            this.beats.add(i < 9 ? 15 : i < 18 ? 13 : 11);
            int step = one.getRandom().nextInt(4);
            if (step == before) step = (step + 1 + one.getRandom().nextInt(3)) % 4;
            this.steps.add(before = step);
        }
        this.last = kind == Kind.DANCE ? READY + FIRST + this.beats.stream().mapToInt(Integer::intValue).sum() + 24 : kind.lasts;
    }

    private static Component text(String key, Object... with) {
        return Component.translatable("friend.dragon_realms." + key, with);
    }

    /** @return why it is not possible, or null if it has begun */
    @Nullable
    public static Component begin(ServerPlayer one, ServerPlayer two, Kind kind) {
        if (Dates.in(one) != null || Dates.in(two) != null || one.level() != two.level()) return text("bar.busy");
        if (one.distanceToSqr(two) > 6 * 6) return text("closer");
        Vec3 half = one.position().add(two.position()).scale(0.5), floor = Ground.floor(one.level(), half, 1);
        Vec3 middle = floor != null && Math.abs(floor.y - one.getY()) < 1.1 && Ground.clear(one.level(), one, floor) && Ground.clear(two.level(), two, floor) ? floor : null;
        if (middle == null) return text("noroom");
        Dates.begin(new Pair(one, two, kind, middle));
        return null;
    }

    private Vec3 at(int i) {
        double a = this.start + this.turned + i * Math.PI;
        return this.middle.add(Math.cos(a) * this.kind.far, 0, Math.sin(a) * this.kind.far);
    }

    private float yaw(int i) {
        Vec3 way = this.at(1 - i).subtract(this.at(i));
        return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    private void pose(int i, Act act, int ticks) {
        DateNet.pose(this.players.get(i), act, ticks, 0, this.kind == Kind.DANCE ? Float.NaN : this.yaw(i), ItemStack.EMPTY);
    }

    @Override
    void play() {
        if (this.t == 1) for (int i = 0; i < 2; i++) {
            ServerPlayer p = this.players.get(i);
            this.from[i] = p.position();
            Vec3 out = Ground.floor(this.level, this.middle.add(this.at(i).subtract(this.middle).scale(0.8 / this.kind.far)), 1);
            this.mounts[i] = this.seat(p, p.position(), out == null ? p.position() : out);
            if (this.mounts[i] == null) {
                this.broken(p);
                return;
            }
            int other = this.players.get(1 - i).getId();
            DateNet.send(p, this.kind == Kind.DANCE ? new DateNet.Steps(this.id, other, this.middle, READY + FIRST, this.beats, this.steps, this.tune) : new DateNet.Moment(this.id, this.kind == Kind.HUG ? "hug" : "five", other, this.kind.lasts, List.of()));
        }
        for (ServerPlayer p : List.copyOf(this.players)) if (!this.seated(p)) {
            this.broken(p);
            return;
        }
        int there = this.kind == Kind.DANCE ? READY : THERE;
        if (this.t <= there) {
            float in = this.t / (float) there;
            for (int i = 0; i < 2; i++) this.mounts[i].setPos(this.from[i].lerp(this.at(i), in * in * (3 - 2 * in)).add(0, 0.6, 0));
            if (this.t == there && this.kind == Kind.DANCE) {
                this.pose(0, Act.WALTZ, 1200);
                this.pose(1, Act.WALTZ_LED, 1200);
            }
        }
        switch (this.kind) {
            case HUG -> {
                if (this.t == THERE) for (int i = 0; i < 2; i++) this.pose(i, Act.HUG, 62);
                if (this.t == THERE + 6) this.level.playSound(null, this.middle.x, this.middle.y + 1, this.middle.z, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.5F, 0.8F);
            }
            case FIVE -> {
                if (this.t == THERE) for (int i = 0; i < 2; i++) this.pose(i, Act.HIGH_FIVE, 30);
                if (this.t == THERE + 13) {
                    this.level.playSound(null, this.middle.x, this.middle.y + 1.8, this.middle.z, SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 0.9F, 1.7F);
                    this.level.sendParticles(ParticleTypes.CRIT, this.middle.x, this.middle.y + 1.95, this.middle.z, 6, 0.05, 0.05, 0.05, 0.15);
                }
            }
            case DANCE -> {
                if (this.t > there) this.dance();
            }
        }
        if (this.t >= this.last && !this.over) this.end();
    }

    private void dance() {
        int since = this.t - READY - FIRST;
        if (since >= -24) {
            this.turned += (this.to - this.turned) * 0.16;
            int at = 0;
            for (int i = 0; i < this.beats.size(); i++) {
                if (at == since) {
                    this.to += Math.PI / 7;
                    // the two hear what belongs to their steps
                    Tune.beat(this.tune, i, false, (sound, volume, pitch) -> {
                        for (ServerPlayer p : this.level.players()) if (!this.has(p) && p.distanceToSqr(this.middle) < 30 * 30) Chimes.tell(p, sound.value(), volume * (float) (1 - Math.sqrt(p.distanceToSqr(this.middle)) / 32), pitch);
                    });
                }
                at += this.beats.get(i);
            }
        }
        for (int i = 0; i < 2; i++) this.mounts[i].setPos(this.at(i).add(0, 0.6, 0));
    }

    @Override
    void stepped(ServerPlayer player, int grade) {
        int i = this.players.indexOf(player);
        if (i < 0 || this.made[i] >= this.steps.size()) return;
        this.made[i]++;
        this.grade[i] += Math.clamp(grade, 0, 2);
        this.streak[i] = grade > 0 ? this.streak[i] + 1 : 0;
        this.best[i] = Math.max(this.best[i], this.streak[i]);
        if (grade == 2) this.level.sendParticles(ParticleTypes.NOTE, this.middle.x, this.middle.y + 2.1, this.middle.z, 0, player.getRandom().nextFloat(), 0, 0, 1);
    }

    private void end() {
        List<ServerPlayer> both = List.copyOf(this.players);
        this.clean();
        for (ServerPlayer p : both) dragonrealms.bond.Kinship.together(p, this.kind == Kind.DANCE ? 2 : 1);
        if (this.kind != Kind.DANCE || this.steps.isEmpty()) return;
        float share = (this.grade[0] + this.grade[1]) / (4F * this.steps.size());
        for (int i = 0; i < 2; i++) both.get(i).sendOverlayMessage(text("danced", Math.round(share * 100), this.best[i]).copy().withColor(0xF8D8A8));
    }

    @Override
    void choose(ServerPlayer player, int answer) {
        if (answer == DateNet.LEAVE) this.broken(null);
    }

    @Override
    void broken(@Nullable ServerPlayer who) {
        this.clean();
    }
}
