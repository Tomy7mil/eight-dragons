package dragonrealms.date;

import dragonrealms.bond.BondContent;
import dragonrealms.bond.Bonds;
import dragonrealms.bond.Dear;
import dragonrealms.bond.Ground;
import dragonrealms.bond.Soul;
import dragonrealms.bond.Tie;
import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Said;
import dragonrealms.people.Talk.Answer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** A gesture of two bodies that stand before each other: an embrace, a kiss on the cheek, what one has to say at last, a question on one knee. */
public final class Moment extends Scene {
    public enum Kind {
        HUG(88), KISS(92), CONFESS(214), PROPOSE(246), GREET(88), WED(120), NIGHT(250);

        final int lasts;

        Kind(int lasts) {
            this.lasts = lasts;
        }
    }

    /** until both stand where they should */
    private static final int THERE = 24;

    private final Kind kind;
    private final Soul soul;
    private final Actor other;
    private final @Nullable Runnable then;
    private final boolean turned;
    private final double far;
    private Vec3 way;
    private boolean done;

    private Moment(ServerPlayer player, Soul soul, Citizen who, Kind kind, @Nullable Runnable then) {
        this(player, soul, who, kind, then, kind == Kind.KISS && player.getRandom().nextBoolean());
    }

    private Moment(ServerPlayer player, Soul soul, Citizen who, Kind kind, @Nullable Runnable then, boolean turned) {
        super(player.level(), player);
        this.kind = kind;
        this.soul = soul;
        this.then = then;
        this.turned = turned;
        this.other = new Actor(who);
        this.actors.add(this.other);
        this.other.eyes = player;
        this.way = who.position().subtract(player.position()).horizontal();
        this.way = this.way.lengthSqr() < 0.04 ? Vec3.directionFromRotation(0, player.getYRot()) : this.way.normalize();
        this.far = kind == Kind.PROPOSE ? 1.35 : kind == Kind.CONFESS ? 1.15 : 0.6;
        this.stand(this.far);
        List<DateNet.Cue> cues = new ArrayList<>();
        String key = kind.name().toLowerCase(java.util.Locale.ROOT);
        Component call = Story.call(player, soul), name = soul.title();
        switch (kind) {
            case HUG, GREET -> cues.add(new DateNet.Cue(THERE + 14, says(key, call)));
            case KISS -> cues.add(new DateNet.Cue(THERE + 30, says(this.turned ? "kissed" : "kiss", call)));
            case CONFESS -> {
                cues.add(new DateNet.Cue(8, Component.translatable("bond.dragon_realms.scene.love.0", name)));
                cues.add(new DateNet.Cue(84, Said.pick("bond.dragon_realms.love.confess.yes", who.getRandom())));
                cues.add(new DateNet.Cue(144, Component.translatable("bond.dragon_realms.scene.love.1")));
            }
            case PROPOSE -> {
                cues.add(new DateNet.Cue(10, Story.text("propose.0", name)));
                cues.add(new DateNet.Cue(70, Component.translatable("bond.dragon_realms.scene.ring.0", name)));
                cues.add(new DateNet.Cue(122, Said.pick("bond.dragon_realms.love.propose.yes", who.getRandom())));
                cues.add(new DateNet.Cue(182, Component.translatable("bond.dragon_realms.scene.ring.1")));
            }
            case NIGHT -> {
                cues.add(new DateNet.Cue(20, Component.translatable("date.dragon_realms.moment.night.0", name)));
                cues.add(new DateNet.Cue(112, Component.translatable("date.dragon_realms.moment.night.1")));
                cues.add(new DateNet.Cue(186, Component.translatable("date.dragon_realms.moment.night." + (this.turned ? "news" : "none"), name)));
            }
            case WED -> cues.add(new DateNet.Cue(12, Component.translatable("bond.dragon_realms.scene.wedding.1")));
        }
        DateNet.send(player, new DateNet.Moment(this.id, key, who.getId(), kind.lasts, cues));
    }

    private static Component says(String key, Component call) {
        String all = "date.dragon_realms.moment." + key;
        return Component.translatable(all + "." + (int) (Math.random() * Math.max(1, Said.count(all))), call);
    }

    /** From the window of a talk, which closes. */
    public static Answer begin(ServerPlayer player, Citizen who, Kind kind) {
        after(player, Bonds.of(player).meet(who), who, kind, null);
        return new Answer(null, false);
    }

    /** An embrace at the end of the day, and then the candle goes out: what is left of the night is nobody's business. @param news whether the morning brings some */
    public static Answer night(ServerPlayer player, Citizen who, boolean news, Runnable then) {
        if (who.isRemoved() || !who.isAlive() || who.guise().age() != dragonrealms.people.Age.ADULT || Dates.in(player) != null || !player.isAlive()) return new Answer(null, false);
        Dates.begin(new Moment(player, Bonds.of(player).meet(who), who, Kind.NIGHT, then, news));
        return new Answer(null, false);
    }

    static void after(ServerPlayer player, Soul soul, Citizen who, Kind kind, @Nullable Runnable then) {
        if (who.isRemoved() || !who.isAlive() || who.level() != player.level() || Dates.in(player) != null || !player.isAlive()) {
            if (then != null) then.run();
            return;
        }
        Dates.begin(new Moment(player, soul, who, kind, then));
    }

    /** The two of a wedding, however it is that they are. */
    public static void wed(ServerPlayer player, Soul soul, Citizen who, Runnable then) {
        after(player, soul, who, Kind.WED, then);
    }

    private void stand(double far) {
        ServerPlayer p = this.host();
        Vec3 to = Ground.floor(this.level, p.position().add(this.way.scale(far)), 1);
        // against a wall: from wherever there is room
        for (int i = 1; to == null && i < 8; i++) {
            Vec3 other = this.way.yRot((float) (Math.PI / 4 * i));
            to = Ground.floor(this.level, p.position().add(other.scale(far)), 1);
            if (to != null) this.way = other;
        }
        if (to == null) to = p.position().add(this.way.scale(far));
        this.other.go(to, (float) Math.toDegrees(Math.atan2(this.way.x, -this.way.z)));
    }

    @Override
    void play() {
        ServerPlayer p = this.host();
        if (this.t == THERE) {
            if (!this.other.there()) {
                Vec3 to = p.position().add(this.way.scale(this.far));
                Vec3 floor = Ground.floor(this.level, to, 1);
                this.other.body.setPos(floor == null ? to : floor);
            }
        }
        int t = this.t - THERE;
        switch (this.kind) {
            case HUG, GREET -> {
                if (t == 2) this.hug(56);
                if (t == 60) this.other.act(Act.IDLE, 10);
            }
            case KISS -> {
                if (t == 4) {
                    if (this.turned) this.other.act(Act.KISS_CHEEK, 42);
                    else this.pose(p, Act.KISS_CHEEK, 42);
                }
                if (t == 20) {
                    this.shine(ParticleTypes.HEART, 5);
                    this.level.playSound(null, this.other.body, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.8F, 1.5F);
                }
                if (t == 46) {
                    if (this.turned) this.pose(p, Act.TOUCHED, 26);
                    else this.other.act(Act.SHY, 26);
                }
            }
            case CONFESS -> {
                if (this.t == 6) this.pose(p, Act.TALK, 44);
                if (this.t == 44) this.other.act(Act.GASP, 34);
                if (this.t == 78) this.other.act(Act.TOUCHED, 30);
                if (this.t == 84) this.settle();
                if (this.t == 104) this.stand(0.6);
                if (this.t == 126) this.hug(70);
            }
            case PROPOSE -> {
                if (this.t == 6) this.pose(p, Act.KNEEL_ASK, 134, new ItemStack(BondContent.PROMISE.get()));
                if (this.t == 46) this.other.act(Act.GASP, 50);
                if (this.t == 98) this.other.act(Act.TOUCHED, 46);
                if (this.t == 122) this.settle();
                if (this.t == 142) this.stand(0.6);
                if (this.t == 164) this.hug(70);
                if (this.t > 122 && this.t % 6 == 0) this.shine(ParticleTypes.CHERRY_LEAVES, 4);
                if (this.t == 124 || this.t == 144 || this.t == 164) this.level.playSound(null, p, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.7F, 1.4F);
            }
            case NIGHT -> {
                if (t == 2) this.hug(80);
                if (this.t == 84) this.level.playSound(null, p, SoundEvents.CANDLE_EXTINGUISH, SoundSource.PLAYERS, 1, 0.8F);
                if (this.t == 180) this.stand(1.1);
                if (this.t == 188 && this.turned) {
                    this.other.act(Act.TOUCHED, 40);
                    this.level.playSound(null, p, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.4F);
                }
                if (this.t > 188 && this.turned && this.t % 8 == 0) this.shine(ParticleTypes.HEART, 2);
            }
            case WED -> {
                if (t == 2) {
                    this.pose(p, Act.KISS_CHEEK, 42);
                    this.other.act(Act.HUG, 46);
                }
                if (t == 48) this.hug(44);
                if (this.t % 4 == 0) this.shine(ParticleTypes.CHERRY_LEAVES, 6);
            }
        }
        if (this.t >= this.kind.lasts) this.end();
    }

    private void pose(ServerPlayer p, Act act, int ticks, ItemStack hold) {
        DateNet.pose(p, act, ticks, 0, Float.NaN, hold);
    }

    private void hug(int ticks) {
        this.pose(this.host(), Act.HUG, ticks);
        this.other.act(Act.HUG, ticks);
        this.shine(ParticleTypes.HEART, 5);
        this.level.playSound(null, this.other.body, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 0.5F, 0.8F);
    }

    private void shine(ParticleOptions what, int many) {
        Vec3 m = this.host().position().add(this.way.scale(0.3));
        boolean petals = what == ParticleTypes.CHERRY_LEAVES;
        this.level.sendParticles(what, m.x, m.y + (petals ? 2.7 : 1.9), m.z, many, petals ? 1.2 : 0.3, 0.2, petals ? 1.2 : 0.3, 0.01);
    }

    /** What it means, once and for all. */
    private void settle() {
        if (this.done) return;
        this.done = true;
        ServerPlayer p = this.host();
        Tie tie = Dear.bind(p, this.soul.id);
        int day = Dear.day(p);
        switch (this.kind) {
            case CONFESS -> Dear.together(p, this.other.body);
            case PROPOSE -> Dear.promised(p, this.other.body);
            case HUG, KISS, GREET -> {
                String what = this.kind == Kind.KISS ? "kiss" : "hug";
                if (!Dear.lately(tie, what, day, 1)) {
                    Dear.mark(tie, what, day);
                    if (tie.couple() || Dear.free(p, this.other.body)) Dear.warm(p, this.soul, 2, Dear.Way.TOUCH);
                }
                if (this.kind == Kind.GREET) Whims.seen(p, this.soul.id);
            }
            default -> {
            }
        }
    }

    private void end() {
        this.settle();
        this.clean();
        if (this.then != null) this.then.run();
    }

    @Override
    void choose(ServerPlayer player, int answer) {
        // whoever does not want to see it all has said it all the same
        if (answer == DateNet.LEAVE && this.t > 10) this.end();
    }

    @Override
    void broken(@Nullable ServerPlayer who) {
        this.clean();
        if (this.then != null) this.then.run();
    }
}
