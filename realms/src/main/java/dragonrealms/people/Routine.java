package dragonrealms.people;

import dragonrealms.faith.Regalia;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

/** The day of somebody: what the hour asks for, where to go for it and what to do there. Thinks now and then, less the further away the players are. */
final class Routine {
    enum Duty {
        WORK, STROLL, MEAL, TEMPLE, SLEEP, WATCH,
        /** the square on a day of feast, the temple when somebody is buried, and a roof when it rains */
        FEAST, MOURN, HOME
    }

    /** Something to do somewhere. */
    static final class Errand {
        final BlockPos at;
        Act act = Act.IDLE;
        /** how long to stay, in ticks */
        int time = 200;
        double speed = 0.86;
        /** what to look at there */
        @Nullable
        Vec3 face;
        float yaw = Float.NaN;
        Room.@Nullable Seat seat;
        @Nullable
        Room room;
        @Nullable
        BlockPos bed;
        @Nullable
        Citizen partner;
        ItemStack hand = ItemStack.EMPTY;
        int arrived = -1, fails;
        /** through here first, when the straight way leads nowhere */
        @Nullable
        BlockPos via;
        /** part of a service, whatever the hour; or something that cannot wait */
        boolean worship, urgent;
        /** who is on the other side of the counter, who is being cared for, and the fire to put out */
        @Nullable
        Citizen trades, heals, prisoner;
        /** what is said meanwhile, as a list of texts; and how far it has got */
        @Nullable
        String says;
        int line;
        @Nullable
        BlockPos fire;
        int waits, vias;
        /** the closest that one has got, to know when it is no use */
        double best = Double.MAX_VALUE;
        long since;
        /** what it is, for whoever wants to know: see {@link Report} */
        Report.@Nullable Aim aim;
        /** what is on both arms on the way there; and what comes when this is done, or null */
        ItemStack load = ItemStack.EMPTY;
        Pastimes.@Nullable Idea then;

        Errand(BlockPos at) {
            this.at = at;
        }

        Errand act(Act act, int time) {
            this.act = act;
            this.time = time;
            return this;
        }

        Errand hold(ItemStack hand) {
            this.hand = hand;
            return this;
        }

        Errand facing(@Nullable Vec3 face) {
            this.face = face;
            return this;
        }

        /** @param with names of people, things and places */
        Errand aim(String what, Object... with) {
            this.aim = new Report.Aim(what, with);
            return this;
        }
    }

    private static final int FOREVER = 1_000_000;
    private static final SoundEvent STONE = sound("block.stone.hit"), ANVIL = sound("block.anvil.place");

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(name));
    }

    private final Citizen who;
    private Duty duty = Duty.WORK;
    @Nullable
    private Errand errand;
    private int nextThought, strollUntil, nextGlance, glanceUntil;
    @Nullable
    private LivingEntity glance;
    double near = 64;
    private final List<BlockPos> opened = new ArrayList<>();
    @Nullable
    private BlockPos bench;
    private boolean benchLooked;
    @Nullable
    private List<BlockPos> field;
    private int patrol = -1;

    /** who they walk with, and until which game time */
    @Nullable
    private LivingEntity lead;
    private long leadUntil;

    /** who looks after the wounds of this one */
    @Nullable
    Citizen aid;

    /** the last thing that they have done to the end, and what they do now */
    private Report.@Nullable Aim before;
    final Courtesy courtesy;
    /** a place to which there is no way, and until when they do not try again */
    @Nullable
    private BlockPos refused;
    private int refusedUntil;
    /** until when something may go on that the hour has already ended; 0 while there is nothing of the kind */
    private int grace;
    /** who has come to them at their work, and until when they attend to them */
    @Nullable
    private Citizen guest;
    private int guestUntil;

    Routine(Citizen who) {
        this.who = who;
        this.courtesy = new Courtesy(who);
    }

    // ---- for those who want to know

    @Nullable
    Errand errand() {
        return this.errand;
    }

    @Nullable
    LivingEntity lead() {
        return this.lead;
    }

    boolean playing() {
        return this.who.tickCount < this.playsUntil;
    }

    /** Stands there because somebody has put them there. */
    boolean posed() {
        return this.pose != null;
    }

    boolean travels() {
        return !this.road.isEmpty();
    }

    /** What they have done before this, or null. */
    Report.@Nullable Aim before() {
        return this.before;
    }

    /** What the hour will ask for next, or null if that is a long way off. */
    Report.@Nullable Aim next(ServerLevel level) {
        if (this.who.guest) return null;
        Errand e = this.errand;
        if (e != null && e.then != null) return null;
        int t = this.time(level), d = this.who.guise().dice(12);
        Duty now = this.usual(t, d);
        for (int ahead = 500; ahead <= 6000; ahead += 500) {
            Duty then = this.usual((t + ahead) % 24000, d);
            if (then == now) continue;
            return new Report.Aim(switch (then) {
                case MEAL -> "eat";
                case TEMPLE, MOURN -> "pray";
                case SLEEP -> "sleep";
                case STROLL -> "stroll";
                case WATCH -> "duty";
                case FEAST -> "feast";
                case HOME -> "home";
                case WORK -> "work." + this.who.job().id();
            });
        }
        return null;
    }

    /** What they were on the way to when something came in between, to go on with it afterwards; null if there was nothing of the kind. */
    private Pastimes.@Nullable Idea later() {
        Errand e = this.errand;
        if (e == null || e.aim == null || e.arrived >= 0 && this.who.tickCount - e.arrived > e.time / 2 || e.seat != null || e.bed != null || e.partner != null || e.heals != null || e.fire != null || e.worship || e.act == Act.LUTE || e.says != null && !e.says.equals("load")) return null;
        long until = this.who.level().getGameTime() + 2400;
        return (level, w) -> {
            if (level.getGameTime() > until || e.trades != null && (!e.trades.isAlive() || !e.trades.awake())) return null;
            Errand again = new Errand(e.at).act(e.act, e.time).hold(e.hand).facing(e.face);
            again.speed = e.speed;
            again.yaw = e.yaw;
            again.trades = e.trades;
            again.says = e.says;
            again.aim = e.aim;
            again.load = e.load;
            again.then = e.then;
            return again;
        };
    }

    /** Somebody has come to them: they look up from what they do and see to them for so long. */
    void attends(Citizen guest, int ticks) {
        this.guest = guest;
        this.guestUntil = this.who.tickCount + ticks;
    }

    /** Back to where they were, after a step aside. */
    void again() {
        if (this.errand != null && this.errand.arrived >= 0 && this.errand.seat == null && this.errand.bed == null) {
            this.errand.time = Math.max(40, this.errand.time - (this.who.tickCount - this.errand.arrived));
            this.errand.arrived = -1;
        }
        this.nextThought = this.who.tickCount;
    }

    /** The way that they had taken does not lead there. */
    void fails() {
        if (this.errand != null) this.errand.fails++;
    }

    /** Right here, for so long. */
    void still(Act act, int ticks) {
        Report.Aim was = this.errand == null ? null : this.errand.aim;
        this.leave();
        Errand e = new Errand(this.who.blockPosition()).act(act, ticks);
        e.aim = was;
        e.since = this.who.level().getGameTime();
        e.arrived = this.who.tickCount;
        this.errand = e;
        this.who.act(act);
    }

    /** Something that others have thought of: goes there and does it. */
    void take(Errand e) {
        this.leave();
        e.since = this.who.level().getGameTime();
        this.errand = e;
    }

    /** Has nothing on their hands that others count on, also while on duty. */
    boolean spare() {
        Errand e = this.errand;
        return this.lead == null && this.pose == null && this.road.isEmpty() && this.duty != Duty.SLEEP && this.duty != Duty.MOURN
                && (e == null || e.partner == null && !e.worship && !e.urgent && e.bed == null && e.trades == null && e.heals == null && e.prisoner == null && e.act != Act.LUTE);
    }

    /** Has got to where the errand is and is busy with it. */
    boolean there(Errand e) {
        return this.errand == e && e.arrived >= 0;
    }

    boolean has(Errand e) {
        return this.errand == e;
    }

    /** Doing nothing that could not be left for a talk. */
    boolean idle() {
        Errand e = this.errand;
        return this.lead == null && (this.duty == Duty.STROLL || this.duty == Duty.WORK && this.who.job() != Job.PRIEST) && (e == null || e.partner == null && !e.worship && !e.urgent && e.bed == null && e.trades == null && e.act != Act.LUTE);
    }

    /** At work, and nothing else. */
    boolean works() {
        return this.errand != null && this.errand.arrived >= 0 && this.duty == Duty.WORK && this.errand.partner == null && this.errand.says == null;
    }

    /** Does that now, if it can be done. */
    boolean begin(ServerLevel level, Pastimes.Idea idea) {
        this.leave();
        Errand e = idea.plan(level, this.who);
        if (e == null) return false;
        e.since = level.getGameTime();
        this.errand = e;
        return true;
    }

    /** What they are saying while at it, or null. */
    @Nullable
    String said() {
        return this.errand == null || this.errand.arrived < 0 ? null : this.errand.says;
    }

    /** what the eyes are on */
    @Nullable
    Vec3 looks() {
        return this.errand == null ? null : this.errand.face;
    }

    /** Drops whatever it was, right now. */
    void leave() {
        if (this.who.level().isClientSide()) return;
        if (this.who.isSleeping()) this.who.stopSleeping();
        Errand e = this.errand;
        this.errand = null;
        this.grace = 0;
        if (e != null) {
            if (e.aim != null && e.arrived >= 0 && this.who.tickCount - e.arrived > 60) this.before = e.aim;
            if (e.seat != null && e.room != null) {
                e.room.taken.remove(e.seat.at());
                if (e.arrived >= 0) {
                    BlockPos to = e.seat.at().relative(Direction.fromYRot(e.seat.yaw()));
                    this.who.setPos(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
                }
            }
            if (e.partner != null && e.partner.routine.errand != null && e.partner.routine.errand.partner == this.who) e.partner.routine.errand.time = 0;
        }
        if (e != null && e.heals != null && e.heals.routine.aid == this.who) e.heals.routine.aid = null;
        if (e != null && e.act == Act.LUTE && this.who.town != null) this.who.town.stops(this.who);
        if (e != null && e.says != null && this.who.town != null) this.who.town.hushes(this.who);
        this.who.setNoGravity(false);
        this.who.noPhysics = false;
        this.who.act(Act.IDLE);
    }

    /** where the road goes: one place after the other */
    private final java.util.ArrayDeque<Vec3> road = new java.util.ArrayDeque<>();
    private int slow, playsUntil;

    /** Walks to these places in the open, and then goes away. */
    void travel(Vec3... to) {
        this.leave();
        this.road.clear();
        this.road.addAll(List.of(to));
        this.slow = 0;
    }

    /** Stands and plays for so many ticks, wherever that is. */
    void plays(int ticks) {
        this.playsUntil = this.who.tickCount + ticks;
    }

    @Nullable
    private Act pose;

    /** Stays where it is, doing just that. */
    void stands(Act act) {
        this.pose = act;
    }

    private boolean stands() {
        if (this.pose == null) return false;
        this.who.getNavigation().stop();
        this.who.act(this.pose);
        return true;
    }

    private boolean plays(ServerLevel level) {
        Citizen w = this.who;
        if (w.tickCount >= this.playsUntil) {
            if (this.playsUntil > 0) {
                this.playsUntil = 0;
                if (w.town != null) w.town.stops(w);
                w.act(Act.IDLE);
                w.hold(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
            return false;
        }
        w.getNavigation().stop();
        w.hold(EquipmentSlot.MAINHAND, new ItemStack(People.LUTE.get()));
        w.act(Act.LUTE);
        if (this.near < 24) this.tune(level, w.tickCount % 100000 + 20);
        return true;
    }

    private boolean journey(ServerLevel level) {
        Citizen w = this.who;
        Vec3 to = this.road.peek();
        if (to == null) return false;
        double x = to.x - w.getX(), z = to.z - w.getZ(), far = Math.sqrt(x * x + z * z);
        if (far < 3) {
            this.road.poll();
            // those who live on being heard stop where somebody is
            if (w.role().equals("bard") && this.near < 14 && !this.road.isEmpty()) this.plays(900);
            if (this.road.isEmpty()) w.leaves = level.getGameTime();
            return true;
        }
        if (w.tickCount % 3 == 0) this.doors(level);
        if (this.near < 6 && (w.role().equals("peddler") || w.role().equals("caravan")) && this.slow < 400) {
            // perhaps they want to buy something
            this.slow++;
            w.getNavigation().stop();
            ServerPlayer player = (ServerPlayer) level.getNearestPlayer(w, 8);
            if (player != null) w.getLookControl().setLookAt(player, 12, 30);
            w.act(this.slow < 50 ? Act.WAVE : Act.IDLE);
            return true;
        }
        w.act(Act.IDLE);
        if (!w.getNavigation().isDone() || w.tickCount % 10 != 0) return true;
        double step = Math.min(far, 15) / far;
        BlockPos next = Roads.surface(level, w.getX() + x * step, w.getZ() + z * step);
        boolean goes = next != null && w.getNavigation().moveTo(next.getX() + 0.5, next.getY(), next.getZ() + 0.5, 1, 0.92);
        if (!goes) {
            Vec3 other = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosTowards(w, 12, 6, to, Math.PI / 2);
            if (other != null) w.getNavigation().moveTo(other.x, other.y, other.z, 0.92);
            else if (unseen(level, w.position())) w.leaves = 0;
        }
        return true;
    }

    /** At the side of somebody, not in their way. */
    void follow(LivingEntity player, long until) {
        this.leave();
        this.lead = player;
        this.leadUntil = until;
    }

    /** Takes somebody to a place who walks behind. */
    void leads(BlockPos to, Citizen prisoner) {
        this.leave();
        Errand e = new Errand(to).act(Act.GUARD, 80);
        e.speed = 0.85;
        e.urgent = true;
        e.prisoner = prisoner;
        e.aim("jail", Report.name(prisoner));
        e.since = this.who.level().getGameTime();
        this.errand = e;
    }

    @Nullable
    private Act gesture;
    private int gestureUntil;

    /** For a moment, with whatever else they are at; and then on with it. */
    void gesture(Act act, int ticks) {
        this.gesture = act;
        this.gestureUntil = this.who.tickCount + ticks;
        this.who.act(act);
    }

    /** @return whether the body is busy with a gesture */
    private boolean gestures() {
        if (this.gesture == null) return false;
        Citizen w = this.who;
        if (w.tickCount < this.gestureUntil) {
            w.act(this.gesture);
            if (this.glance != null) w.setYBodyRot(Mth.approachDegrees(w.yBodyRot, w.yawTo(this.glance.position()), 9));
            return true;
        }
        this.gesture = null;
        Errand e = this.errand;
        w.act(e == null ? Act.IDLE : e.arrived >= 0 ? e.act : e.load.isEmpty() ? Act.IDLE : Act.CARRY);
        return false;
    }

    /** Goes back to their own things. */
    void release() {
        this.lead = null;
        this.waited = null;
        this.nextThought = this.who.tickCount + 30;
    }

    /** whom they wait for where they are, after having walked with them */
    @Nullable
    private LivingEntity waited;

    /** Stays here for a while, until that one comes back. */
    void waitsFor(LivingEntity one, int ticks) {
        this.lead = null;
        this.still(Act.IDLE, ticks);
        if (this.errand != null) {
            this.errand.aim("waits", Report.name(one));
            this.errand.urgent = true;
        }
        this.waited = one;
    }

    boolean waitingFor(LivingEntity one) {
        return this.waited == one && this.errand != null && this.errand.aim != null && this.errand.aim.what().equals("waits");
    }

    /** The one that this one walks behind has got where they were going. */
    boolean delivered() {
        return this.lead instanceof Citizen guard && (guard.routine.errand == null || guard.routine.errand.arrived >= 0) && this.who.distanceToSqr(guard) < 40;
    }

    /** Goes up to a player, whatever it was doing. */
    void visit(ServerPlayer player) {
        if (this.errand != null && !this.errand.urgent) this.leave();
        this.nextThought = this.who.tickCount + 45;
        this.who.getNavigation().moveTo(player, 1.05);
    }

    /** Stands there and looks at somebody for so many ticks more. */
    void waits(LivingEntity one, int ticks) {
        this.nextThought = Math.max(this.nextThought, this.who.tickCount + ticks);
        this.who.getNavigation().stop();
        this.who.getLookControl().setLookAt(one, 20, 40);
        this.who.setYBodyRot(Mth.rotLerp(0.3F, this.who.yBodyRot, this.who.yawTo(one.position())));
    }

    boolean follows(LivingEntity one) {
        return this.lead == one;
    }

    boolean follows() {
        return this.lead != null;
    }

    private boolean accompany(ServerLevel level) {
        Citizen w = this.who;
        if (this.lead == null) return false;
        if (level.getGameTime() > this.leadUntil || this.lead.isRemoved() || !this.lead.isAlive() || this.lead.level() != level || w.realm() != null && !w.realm().contains(this.lead.position())) {
            this.lead = null;
            if (w.guest) w.leaves = level.getGameTime() + 200;
            return false;
        }
        double far = w.distanceToSqr(this.lead);
        boolean taken = w.taken > 0;
        if (taken) w.act(Act.HANDS_UP);
        if (w.tickCount % 3 == 0) this.doors(level);
        if (far < (taken ? 4 : 9)) w.getNavigation().stop();
        else if (w.tickCount % 12 == 0 && far > (taken ? 5 : 16)) {
            if (far > 900 && unseen(level, w.position())) {
                BlockPos at = Room.start(level, this.lead.blockPosition().relative(this.lead.getDirection().getOpposite(), 3));
                if (at != null) w.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            } else w.getNavigation().moveTo(this.lead, far > 100 ? 1.35 : 1);
        }
        if (far < 400) w.getLookControl().setLookAt(this.lead, 12, 30);
        return true;
    }

    // ---- hours

    static int hour(ServerLevel level) {
        return level.dimensionType().hasFixedTime() ? 6000 : (int) Math.floorMod(level.getDefaultClockTime(), 24000L);
    }

    /** The hour, as each one of them keeps it. */
    private int time(ServerLevel level) {
        return Math.floorMod(hour(level) + this.who.guise().dice(11) % 900 - 450, 24000);
    }

    /** Nobody does things on the dot. */
    Duty duty(ServerLevel level) {
        Citizen w = this.who;
        int t = this.time(level), d = w.guise().dice(12);
        Job job = w.job();
        if (w.guest) return Duty.WATCH;
        if (w.town != null && !job.fights && job != Job.COOK) {
            if (w.town.alerted()) return Duty.HOME;
            if (w.town.feasts() && !w.town.wet()) return Duty.FEAST;
            if (w.town.mourns(w)) return Duty.MOURN;
        }
        Duty duty = this.usual(t, d);
        // it is no use to lie down a moment before one has to get up
        if (duty == Duty.SLEEP && !w.isSleeping()) {
            Duty soon = this.usual((t + 1100) % 24000, d);
            if (soon != Duty.SLEEP) duty = soon;
        }
        // the bell calls everybody, but only those go in who miss it
        if (duty == Duty.TEMPLE && w.mind.need(Mind.Need.FAITH) < 40 && !w.mind.is(Trait.PIOUS) && this.duty != Duty.TEMPLE) duty = Duty.STROLL;
        return duty == Duty.STROLL && w.town != null && w.town.wet() ? Duty.HOME : duty;
    }

    private Duty usual(int t, int d) {
        Citizen w = this.who;
        Job job = w.job();
        if (job.fights) {
            // half of them by day, half by night
            boolean night = d % 2 == 0;
            if (night ? t > 1500 && t < 9000 : t > 14500 && t < 22000) return Duty.SLEEP;
            return !night && t > 5600 && t < 6700 || night && t > 12000 && t < 12900 ? Duty.MEAL : Duty.WATCH;
        }
        if (job == Job.BEGGAR) return t > 5600 && t < 11000 && d % 2 == 0 ? Duty.STROLL : Duty.WORK;
        if (job == Job.COOK) return t > 16000 && t < 22600 ? Duty.SLEEP : Duty.WORK;
        if (job == Job.PRIEST) return t > 14500 && t < 22600 ? Duty.SLEEP : Duty.WORK;
        if (t >= 14600 && t < 23000) return Duty.SLEEP;
        if (t >= 13100 && t < 14600) return d % 3 == 0 ? Duty.MEAL : Duty.SLEEP;
        if (t >= 11900 && t < 13100) return d % 5 == 0 ? Duty.MEAL : Duty.TEMPLE;
        if (t >= 10400 && t < 11900) return Duty.STROLL;
        // some eat early and some late: nobody finds a seat if all of them come at once
        if (d % 2 == 0 ? t >= 5300 && t < 6700 : t >= 6500 && t < 7900) return d % 4 == 0 ? Duty.STROLL : Duty.MEAL;
        return w.tickCount < this.strollUntil ? Duty.STROLL : Duty.WORK;
    }

    // ---- every tick

    void tick(ServerLevel level) {
        Citizen w = this.who;
        if ((w.tickCount + w.getId()) % 20 == 0) this.near = near(level, w);
        if (w.visitor != null) {
            w.getNavigation().stop();
            boolean still = w.act().seated() || w.act() == Act.BEG;
            if (!still) {
                w.act(w.tickCount % 160 < 90 ? Act.TALK : Act.LISTEN);
                w.setYBodyRot(Mth.rotLerp(0.15F, w.yBodyRot, w.yawTo(w.visitor.position())));
            }
            w.getLookControl().setLookAt(w.visitor, 20, 40);
            this.nextThought = w.tickCount + 10;
            return;
        }
        if (w.isSleeping()) {
            if ((w.tickCount + w.getId()) % 40 == 0 && this.duty(level) != Duty.SLEEP) this.leave();
            return;
        }
        if (this.accompany(level) || this.plays(level) || this.journey(level) || this.stands()) {
            if (w.guest && w.tickCount % 40 == 0 && level.getGameTime() > w.leaves && (this.near > 40 || unseen(level, w.position()))) w.discard();
            return;
        }
        if (this.near < 40) this.look(level);
        if (this.near < 80 && this.courtesy.tick(level)) {
            if (w.tickCount % 3 == 0) this.doors(level);
            return;
        }
        if (!w.getNavigation().isDone() && w.tickCount % 3 == 0) this.doors(level);
        else if (!this.opened.isEmpty() && w.tickCount % 10 == 0) this.shut(level, false);
        // whoever has a weapon pointed at them sees nothing else
        if (this.near < 12 && (w.tickCount + w.getId()) % 6 == 0 && level.getNearestPlayer(w, 11) instanceof ServerPlayer armed && Senses.menaced(level, w, armed)) this.glance = armed;
        Errand e = this.errand;
        if (!this.gestures() && e != null && e.arrived >= 0) this.perform(level, e);
        if (w.tickCount < this.nextThought) return;
        this.nextThought = w.tickCount + (this.near < 32 ? 8 : this.near < 64 ? 16 : 40) + w.getRandom().nextInt(4);
        this.think(level);
    }

    static double near(ServerLevel level, Citizen who) {
        double best = 160 * 160;
        for (ServerPlayer player : level.players()) if (!player.isSpectator()) best = Math.min(best, player.distanceToSqr(who));
        return Math.sqrt(best);
    }

    /** Eyes go to who passes by, for a while. */
    private void look(ServerLevel level) {
        Citizen w = this.who;
        Errand e = this.errand;
        if (e != null && e.partner != null && e.arrived >= 0) {
            w.getLookControl().setLookAt(e.partner, 12, 30);
            return;
        }
        if (w.tickCount >= this.nextGlance) {
            this.nextGlance = w.tickCount + 50 + w.getRandom().nextInt(110);
            this.glance = null;
            boolean busy = e != null && e.arrived >= 0 && (e.act == Act.PRAY || e.act == Act.READ);
            if (!busy) {
                LivingEntity found = level.getNearestPlayer(w, 9);
                if ((found == null || found.isInvisible() || w.getRandom().nextInt(3) == 0) && w.town != null) found = w.town.nearest(w, 7, c -> !c.isSleeping());
                if (found instanceof ServerPlayer player && w.getRandom().nextInt(3) == 0 && w.hasLineOfSight(player) && w.awake()) Senses.remark(level, w, player);
                if (found != null && w.hasLineOfSight(found)) {
                    this.glance = found;
                    this.glanceUntil = w.tickCount + 40 + w.getRandom().nextInt(60);
                }
            }
        }
        if (this.glance != null && w.tickCount < this.glanceUntil && this.glance.isAlive() && this.glance.distanceToSqr(w) < 100) {
            if (Math.abs(Mth.wrapDegrees(w.yawTo(this.glance.position()) - w.yBodyRot)) < 80) w.getLookControl().setLookAt(this.glance, 8, 30);
        } else if (e != null && e.arrived >= 0 && e.face != null && e.act != Act.PRAY) w.getLookControl().setLookAt(e.face.x, e.face.y, e.face.z, 8, 30);
    }

    // ---- doors

    void doors(ServerLevel level) {
        Path path = this.who.getNavigation().getPath();
        if (path == null || path.isDone()) return;
        for (int i = Math.max(0, path.getNextNodeIndex() - 1); i < Math.min(path.getNodeCount(), path.getNextNodeIndex() + 2); i++) {
            BlockPos at = path.getNodePos(i);
            if (at.distToCenterSqr(this.who.position()) > 5) continue;
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof DoorBlock door && DoorBlock.isWoodenDoor(state) && !state.getValue(DoorBlock.OPEN)) {
                door.setOpen(this.who, level, state, at, true);
                this.opened.add(at.immutable());
            } else if (state.getBlock() instanceof FenceGateBlock && !state.getValue(FenceGateBlock.OPEN)) {
                Direction d = state.getValue(FenceGateBlock.FACING);
                Vec3 way = Vec3.atCenterOf(at).subtract(this.who.position());
                if (way.x * d.getStepX() + way.z * d.getStepZ() < 0) d = d.getOpposite();
                level.setBlock(at, state.setValue(FenceGateBlock.OPEN, true).setValue(FenceGateBlock.FACING, d), 10);
                level.playSound(null, at, SoundEvents.FENCE_GATE_OPEN, SoundSource.BLOCKS, 0.6F, 1);
                this.opened.add(at.immutable());
            }
        }
        if (!this.opened.isEmpty() && this.who.tickCount % 9 == 0) this.shut(level, false);
    }

    /** Behind them, when nobody else is in the way. */
    private void shut(ServerLevel level, boolean now) {
        Path path = this.who.getNavigation().getPath();
        for (Iterator<BlockPos> it = this.opened.iterator(); it.hasNext(); ) {
            BlockPos at = it.next();
            double far = at.distToCenterSqr(this.who.position());
            if (!now && far < 3.2) continue;
            if (!now && far < 16 && path != null && !path.isDone()) {
                boolean ahead = false;
                for (int i = path.getNextNodeIndex(); i < path.getNodeCount() && !ahead; i++) ahead = path.getNodePos(i).equals(at);
                if (ahead) continue;
            }
            if (!level.isLoaded(at)) {
                it.remove();
                continue;
            }
            if (!now && this.who.town != null && this.who.town.nearest(this.who, 200, c -> at.distToCenterSqr(c.position()) < 2.6) != null) continue;
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof DoorBlock door) door.setOpen(this.who, level, state, at, false);
            else if (state.getBlock() instanceof FenceGateBlock && state.getValue(FenceGateBlock.OPEN)) {
                level.setBlock(at, state.setValue(FenceGateBlock.OPEN, false), 10);
                level.playSound(null, at, SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 0.6F, 1);
            }
            it.remove();
        }
    }

    // ---- now and then

    private void think(ServerLevel level) {
        Citizen w = this.who;
        if (w.guest && level.getGameTime() > w.leaves && (this.near > 48 || this.unseen(level, w.position()))) {
            w.discard();
            return;
        }
        Duty now = this.duty(level);
        if (this.errand == null || !this.errand.urgent && !this.errand.worship) {
            Errand urgent = Senses.urgent(level, w, this.errand);
            if (urgent != null) {
                if (urgent.then == null) urgent.then = this.later();
                this.leave();
                urgent.since = level.getGameTime();
                this.errand = urgent;
            }
        }
        if (now != this.duty && !(this.errand != null && (this.errand.worship || this.errand.urgent)) && !this.finishes(now)) {
            this.duty = now;
            this.leave();
        }
        this.lights(level);
        if (this.errand == null) {
            this.errand = w.mind.whim(level, now);
            if (this.errand == null) this.errand = this.plan(level, now);
            // there was no way to it a moment ago: something else then
            if (this.errand != null && this.errand.at.equals(this.refused) && w.tickCount < this.refusedUntil) {
                this.drops(this.errand);
                Room here = Room.look(level, w.blockPosition(), 6);
                this.errand = here.floor.isEmpty() ? null : new Errand(any(here.floor)).act(Act.LOOK, 160).aim("around");
            }
            if (this.errand == null) return;
            this.errand.since = level.getGameTime();
        }
        Errand e = this.errand;
        if (e.arrived >= 0) {
            if (w.tickCount - e.arrived < e.time) return;
            // one thing leads to the other
            Errand next = e.then == null ? null : e.then.plan(level, w);
            boolean work = this.duty == Duty.WORK && e.partner == null && e.trades == null;
            this.leave();
            this.nextThought = w.tickCount + 1 + w.getRandom().nextInt(6);
            if (next != null) {
                next.since = level.getGameTime();
                this.errand = next;
            } else if (work && now == Duty.WORK && w.getRandom().nextInt(9) == 0 && w.job() != Job.COOK && w.job() != Job.PRIEST && w.job() != Job.BEGGAR) this.strollUntil = w.tickCount + 1100;
            return;
        }
        this.go(level, e);
    }

    /** Nobody leaves a thing in the middle because a bell has rung: what they are at, or on the way to, comes to its end first if that does not take too long. */
    private boolean finishes(Duty now) {
        Errand e = this.errand;
        if (e == null || e.bed != null || now == Duty.HOME && this.who.town != null && this.who.town.alerted() || this.duty == Duty.SLEEP) return false;
        if (this.grace == 0) this.grace = this.who.tickCount + (now == Duty.HOME ? 160 : 700);
        return this.who.tickCount < this.grace;
    }

    /** What was only thought of is not going to be: the seat is free again. */
    private void drops(Errand e) {
        if (e.seat != null && e.room != null) e.room.taken.remove(e.seat.at());
        if (e.partner != null && e.partner.routine.errand != null && e.partner.routine.errand.partner == this.who) e.partner.routine.errand.time = 0;
        if (e.act == Act.LUTE && this.who.town != null) this.who.town.stops(this.who);
        if (e.says != null && this.who.town != null) this.who.town.hushes(this.who);
        if (e.heals != null && e.heals.routine.aid == this.who) e.heals.routine.aid = null;
    }

    /** By night those who walk around carry a light. */
    private void lights(ServerLevel level) {
        Citizen w = this.who;
        boolean dark = level.getSkyDarken() > 5 && level.canSeeSky(w.blockPosition().above());
        if (w.fights()) w.fight.stance(dark);
        else w.hold(EquipmentSlot.OFFHAND, dark ? new ItemStack(Items.LANTERN) : ItemStack.EMPTY);
    }

    private void go(ServerLevel level, Errand e) {
        Citizen w = this.who;
        double dx = e.at.getX() + 0.5 - w.getX(), dz = e.at.getZ() + 0.5 - w.getZ(), flat = dx * dx + dz * dz, dy = Math.abs(e.at.getY() - w.getY());
        double reach = e.bed != null ? 4.5 : e.seat != null ? 2.6 : e.partner != null ? 1.0 : 0.6;
        if (flat < reach && dy < 1.6) {
            this.arrive(level, e);
            return;
        }
        // nobody would see the difference
        if (this.near > 72 || e.fails >= 4 && this.unseen(level, w.position()) && this.unseen(level, Vec3.atCenterOf(e.at))) {
            Citizen behind = e.prisoner;
            // both or none of them
            if (behind == null || behind.isRemoved() || this.near > 72 && behind.routine.near > 72 || this.unseen(level, behind.position())) {
                w.getNavigation().stop();
                w.setPos(e.at.getX() + 0.5, e.at.getY(), e.at.getZ() + 0.5);
                if (behind != null && !behind.isRemoved()) behind.setPos(w.position());
                this.arrive(level, e);
                return;
            }
        }
        // goes back for whoever does not keep up; if there is no way between the two, there is one all the same after a while
        if (e.prisoner != null && !e.prisoner.isRemoved() && e.prisoner.distanceToSqr(w) > 100) {
            e.since += this.near < 32 ? 8 : 16;
            if (w.getNavigation().isDone()) w.getNavigation().moveTo(e.prisoner, 1.1);
            BlockPos beside = ++e.waits > (this.unseen(level, w.position()) ? 10 : 24) ? Room.start(level, e.prisoner.blockPosition()) : null;
            if (beside != null) {
                w.getNavigation().stop();
                w.setPos(beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5);
                e.waits = 0;
            }
            return;
        }
        // there is no way, and everybody sees that they stand there: they give it up and do something else
        if (e.fails >= 5 && e.bed == null && !e.worship && !e.urgent && e.prisoner == null && w.getNavigation().isDone()) {
            this.refused = e.at;
            this.refusedUntil = w.tickCount + 1200;
            this.leave();
            return;
        }
        // the bed is where nobody gets: a corner is better than to stand before it all night
        if (e.fails >= 7 && e.bed != null && w.getNavigation().isDone()) {
            this.leave();
            this.errand = new Errand(w.blockPosition()).act(Act.BEG, 1200).aim("corner");
            this.errand.since = level.getGameTime();
            return;
        }
        if (level.getGameTime() - e.since > 20 * 100) {      // no way to get there
            e.fails = Math.max(e.fails, 4);
            if (level.getGameTime() - e.since > 20 * 150) this.leave();
        }
        if (!w.getNavigation().isDone() || !w.onGround() && !Swim.deep(w)) return;
        if (w.town != null && !w.town.mayPath()) {
            this.nextThought = w.tickCount + 1 + w.getRandom().nextInt(5);
            return;
        }
        if (e.via != null && e.via.distToCenterSqr(w.position()) < 30) {
            e.via = null;
            e.best = Double.MAX_VALUE;
        }
        BlockPos to = e.via == null ? e.at : e.via;
        double left = e.via == null ? Math.sqrt(flat) + dy : Math.sqrt(to.distToCenterSqr(w.position()));
        if (left > e.best - 1.5) e.fails++;
        else {
            e.best = left;
            e.fails = 0;
        }
        // from one end of the place to the other the way goes through the square
        if (e.via == null && e.fails >= 1 && e.vias < 2 && w.town != null && left > 24) {
            Room square = w.town.square();
            BlockPos middle = square.floor.isEmpty() ? null : square.floor.get(Math.min(square.floor.size() - 1, 40));
            if (middle != null && middle.distToCenterSqr(w.position()) > 260) {
                e.vias++;
                e.via = middle;
                e.best = Double.MAX_VALUE;
                return;
            }
        }
        // doors are often on the other side of the house: a way may be far longer than the distance, and who did not get there looks harder
        w.getNavigation().setMaxVisitedNodesMultiplier(e.fails == 0 ? 1.5F : 5);
        Path path = w.getNavigation().createPath(to, 0, (int) Math.clamp(left * 1.7 + 28 + e.fails * 25, 40, 130));
        // rather a second look than to walk up to the wall behind which it is, and stand there with all the others
        if (path != null && !path.canReach() && e.fails == 0 && left > 8 && this.near < 56) {
            w.getNavigation().stop();
            w.getNavigation().setMaxVisitedNodesMultiplier(4);
            Path better = w.getNavigation().createPath(to, 0, 130);
            if (better != null && (better.canReach() || better.getNodeCount() > path.getNodeCount())) path = better;
        }
        w.getNavigation().resetMaxVisitedNodesMultiplier();
        if (path == null || path.getNodeCount() < 2) {
            // the last step is not on the net of ways
            if (flat < 4 && dy < 1.6) w.getMoveControl().setWantedPosition(e.at.getX() + 0.5, e.at.getY(), e.at.getZ() + 0.5, e.speed);
            else if (e.fails >= 1 && this.frees(level)) this.nextThought = w.tickCount + 4;
            else this.nextThought = w.tickCount + Math.min(240, 30 + e.fails * 15);
            return;
        }
        w.getNavigation().moveTo(path, e.speed);
        if (e.load.isEmpty()) w.act(Act.IDLE);
        else {
            w.hold(EquipmentSlot.MAINHAND, e.load);
            w.act(Act.CARRY);
        }
    }

    /** On top of a counter, behind a barrel, in a corner without a way out: one step, and they stand on the street again. */
    private boolean frees(ServerLevel level) {
        Citizen w = this.who;
        BlockPos from = w.blockPosition(), best = null;
        if (Room.open(level, from)) return false;
        double close = 12;
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-2, -2, -2), from.offset(2, 1, 2))) {
            double far = p.distToCenterSqr(w.position());
            if (far >= close || !Room.open(level, p)) continue;
            close = far;
            best = p.immutable();
        }
        if (best == null) return false;
        w.setPos(best.getX() + 0.5, best.getY(), best.getZ() + 0.5);
        return true;
    }

    /** No player looks this way, or none could see it. */
    static boolean unseen(ServerLevel level, Vec3 at) {
        for (ServerPlayer player : level.players()) {
            Vec3 way = at.add(0, 1, 0).subtract(player.getEyePosition());
            double far = way.length();
            if (far > 90) continue;
            if (far < 6) return false;
            if (player.getLookAngle().dot(way.scale(1 / far)) < 0.35) continue;
            if (level.clip(new ClipContext(player.getEyePosition(), at.add(0, 1, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) return false;
        }
        return true;
    }

    private void arrive(ServerLevel level, Errand e) {
        Citizen w = this.who;
        w.getNavigation().stop();
        e.arrived = w.tickCount;
        if (e.bed != null) {
            this.sleep(level, e.bed);
            return;
        }
        if (e.seat != null) {
            w.setNoGravity(true);
            w.noPhysics = true;
            w.setDeltaMovement(Vec3.ZERO);
            Vec3 front = Vec3.directionFromRotation(0, e.seat.yaw()).scale(0.12);
            w.setPos(e.seat.at().getX() + 0.5 + front.x, e.seat.at().getY(), e.seat.at().getZ() + 0.5 + front.z);
            w.face(e.seat.yaw());
        }
        if (!w.fights()) w.hold(EquipmentSlot.MAINHAND, e.hand);
        else if (!e.load.isEmpty()) w.fight.stance(false);
        if (e.trades != null) e.trades.routine.attends(w, e.time);
        // nobody stops with the nose at a wall
        if (e.seat == null && e.face == null && e.partner == null && e.trades == null && Float.isNaN(e.yaw) && sight(level, w.blockPosition(), w.yBodyRot) < 2.5) e.yaw = this.outwards();
        w.act(e.act);
    }

    /** How far one sees from there, 8 blocks at most. */
    private static double sight(ServerLevel level, BlockPos at, float yaw) {
        Vec3 eye = Vec3.atBottomCenterOf(at).add(0, 1.4, 0), to = eye.add(Vec3.directionFromRotation(0, yaw).scale(8));
        HitResult hit = level.clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? 8 : hit.getLocation().distanceTo(eye);
    }

    private void sleep(ServerLevel level, BlockPos head) {
        Citizen w = this.who;
        w.hold(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        w.hold(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        w.act(Act.IDLE);
        this.shut(level, true);
        w.setPose(Pose.SLEEPING);
        w.setSleepingPos(head);
        w.setPos(head.getX() + 0.5, head.getY() + 0.6875, head.getZ() + 0.5);
        w.setDeltaMovement(Vec3.ZERO);
        w.needsSync = true;
    }

    // ---- while at it

    private void perform(ServerLevel level, Errand e) {
        Citizen w = this.who;
        int t = w.tickCount - e.arrived;
        if (this.guest != null && (w.tickCount > this.guestUntil || !this.guest.isAlive() || this.guest.distanceToSqr(w) > 30)) {
            this.guest = null;
            if (e.partner == null && !e.act.seated()) w.act(e.act);
        }
        boolean host = this.guest != null && e.seat == null && e.partner == null && !e.worship && e.says == null && e.act != Act.DOWN;
        if (host && t % 60 == 0) w.act(t / 60 % 2 == 0 ? Act.LISTEN : Act.TALK);
        if (e.seat != null) {
            w.setDeltaMovement(Vec3.ZERO);
            w.setYBodyRot(e.seat.yaw());
        } else {
            float yaw = host ? w.yawTo(this.guest.position()) : e.partner != null ? w.yawTo(e.partner.position()) : e.trades != null && e.trades.isAlive() ? w.yawTo(e.trades.position()) : e.face != null ? w.yawTo(e.face) : e.yaw;
            if (!Float.isNaN(yaw) && w.getNavigation().isDone()) {
                float to = Mth.approachDegrees(w.yBodyRot, yaw, 9);
                w.setYRot(to);
                w.setYBodyRot(to);
                if (this.glance == null || w.tickCount >= this.glanceUntil) w.setYHeadRot(Mth.approachDegrees(w.yHeadRot, yaw, 9));
            }
        }
        if (e.fire != null && t % 26 == 17) {
            Vec3 at = Vec3.atCenterOf(e.fire);
            level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.6, at.z, 30, 0.7, 0.4, 0.7, 0.1);
            this.noise(level, SoundEvents.BUCKET_EMPTY, 0.7F, 1);
            if (w.town.quench(e.fire)) e.time = 0;
        }
        if (e.act == Act.DOWN && t % 40 == 20) {
            w.heal(this.aid != null && this.aid.act() == Act.KNEEL_AID ? 4 : 1);
            if (w.getHealth() > w.getMaxHealth() * 0.7F) {
                e.time = 0;
                if (this.aid != null) Said.tell(w, Said.pick("people.dragon_realms.thanks", w.getRandom()));
            }
        }
        if (e.heals != null && (e.heals.act() != Act.DOWN || !e.heals.isAlive())) e.time = 0;
        // whoever they have come for has gone on
        if (e.trades != null && t > 30 && (!e.trades.isAlive() || e.trades.isRemoved() || e.trades.distanceToSqr(w) > 42)) e.time = Math.min(e.time, t + 12);
        // who waits for somebody does not speak to the air
        if (e.partner != null && e.partner.routine.errand != null && e.partner.routine.errand.partner == w && e.partner.routine.errand.arrived < 0) {
            w.act(Act.IDLE);
            return;
        }
        if (this.near > 24) return;
        if (host) return;
        if (e.says != null && this.speaks(level, e, t)) return;
        // what is heard and seen of work, only for who is there
        switch (e.act) {
            case HAMMER -> {
                // nobody hammers in the Echo, where all that lives there listens
                if (t % 26 == 14 && !level.dimension().identifier().getNamespace().equals("dragon_deep")) {
                    if (e.face != null) level.sendParticles(ParticleTypes.CRIT, e.face.x, e.face.y + 0.55, e.face.z, 4, 0.1, 0.05, 0.1, 0.12);
                    this.noise(level, ANVIL, 0.09F, 1.5F);
                }
            }
            case HOE -> {
                if (t % 32 == 18 && e.face != null) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), e.face.x, e.face.y + 0.1, e.face.z, 5, 0.2, 0.02, 0.2, 0.05);
                    this.noise(level, SoundEvents.HOE_TILL.value(), 0.25F, 1);
                }
            }
            case SWEEP -> {
                if (t % 24 == 10) {
                    Vec3 front = Vec3.directionFromRotation(0, w.yBodyRot).scale(0.8);
                    level.sendParticles(ParticleTypes.POOF, w.getX() + front.x, w.getY() + 0.1, w.getZ() + front.z, 1, 0.2, 0, 0.2, 0.005);
                    this.noise(level, SoundEvents.BRUSH_GENERIC, 0.18F, 1.1F);
                }
            }
            case MINE -> {
                if (t % 30 == 17) {
                    if (e.face != null) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), e.face.x, e.face.y, e.face.z, 5, 0.2, 0.2, 0.2, 0.05);
                    this.noise(level, STONE, 0.35F, 0.9F);
                }
            }
            case CAST -> {
                if (t % 3 == 0) {
                    Vec3 front = Vec3.directionFromRotation(0, w.yBodyRot).scale(0.55);
                    level.sendParticles(ParticleTypes.ENCHANT, w.getX() + front.x, w.getY() + 1.5, w.getZ() + front.z, 1, 0.25, 0.3, 0.25, 0.02);
                }
            }
            case DRINK, EAT -> {
                if (t % 150 == 60) this.noise(level, e.act == Act.EAT ? SoundEvents.GENERIC_EAT.value() : SoundEvents.GENERIC_DRINK.value(), 0.2F, 1);
            }
            case TALK, LISTEN, LAUGH -> {
                if (e.trades != null) {
                    // over the counter
                    boolean mine = t / 60 % 2 == 0;
                    w.act(mine ? Act.TALK : Act.LISTEN);
                    if (t % 120 == 6 && w.getRandom().nextInt(3) == 0) Voices.murmur(w);
                    if (t % 60 == 30) w.mind.gossip(level, e.trades);
                    if (t == 90) this.noise(level, dragonheroes.Chimes.COINS, 0.35F, 1);
                }
                // they take turns
                if (e.partner == null) break;
                Errand theirs = e.partner.routine.errand;
                if (theirs != null && theirs.says != null && (theirs.says.equals("quarrel") || w.act() == Act.HUG && e.partner.act() == Act.HUG)) break;
                if (t == 240 && w.town != null && e.says == null && w.getId() < e.partner.getId()) w.town.plans.make(level, w, e.partner);
                boolean mine = t / 70 % 2 == 0 == w.getId() < e.partner.getId();
                w.act(mine ? t / 70 % 5 == 4 ? Act.LAUGH : Act.TALK : Act.LISTEN);
                if (t % 70 == 6 && mine) {
                    w.mind.gossip(level, e.partner);
                    if (w.getRandom().nextInt(3) == 0) Voices.murmur(w);
                    // about what there really is, if there is something; and if not, about nothing in particular
                    if (this.near < 14 && level.getNearestPlayer(w, 14) instanceof ServerPlayer hears && (Banter.about(level, w, e.partner, hears) || t < 80 && w.getRandom().nextInt(2) == 0 && dragonrealms.bond.Scenes.folk(level, w, e.partner, hears))) break;
                    if (w.getRandom().nextInt(7) == 0 && this.near < 12) Said.tell(w, Said.pick("people.dragon_realms.gossip", w.getRandom()));
                }
            }
            case LUTE -> this.tune(level, t);
            case DICE -> {
                if (t % 60 == 34) this.noise(level, SoundEvents.WOODEN_BUTTON_CLICK_ON, 0.25F, 1.8F);
                if (t % 60 == 44) this.noise(level, SoundEvents.WOODEN_BUTTON_CLICK_ON, 0.2F, 1.5F);
                if (t % 180 == 70 && this.near < 10) Said.tell(w, Said.pick("people.dragon_realms.dice", w.getRandom()));
            }
            case FEED -> {
                if (t % 40 == 12 && e.face != null) {
                    level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, Items.WHEAT_SEEDS), e.face.x, e.face.y + 0.3, e.face.z, 6, 0.3, 0.1, 0.3, 0.03);
                    this.noise(level, SoundEvents.CROP_PLANTED.value(), 0.3F, 1.1F);
                }
            }
            default -> {
            }
        }
    }

    /** What goes with it: a story in some parts, a quarrel in turns, a word to whom one helps. */
    private boolean speaks(ServerLevel level, Errand e, int t) {
        Citizen w = this.who;
        String key = "people.dragon_realms." + e.says;
        switch (e.says) {
            case "story" -> {
                w.act(t / 60 % 7 == 6 ? Act.POINT : Act.TALK);
                if (t % 110 != 20) return true;
                int many = 0;
                while (Said.count(key + "." + many) > 0) many++;
                int story = many == 0 ? 0 : Math.floorMod(w.guise().dice(84) + (int) (level.getGameTime() / 24000), many), parts = Said.count(key + "." + story);
                if (e.line >= parts) {
                    e.time = Math.min(e.time, t + 60);
                    if (w.town != null) for (Citizen c : w.town.people()) if (c.distanceToSqr(w) < 36 && c.act() == Act.LISTEN) c.act(c.getRandom().nextBoolean() ? Act.CHEER : Act.LAUGH);
                    // who has listened to the end is one of them
                    if (e.line == parts) for (ServerPlayer p : level.players()) if (p.distanceToSqr(w) < 64) Minds.like(p, w, 4, "story");
                    e.line++;
                    return true;
                }
                Said.tell(w, Component.translatable(key + "." + story + "." + e.line++));
                Voices.murmur(w);
                return true;
            }
            case "quarrel" -> {
                Citizen other = e.partner;
                if (other == null) return true;
                boolean mine = t / 70 % 2 == 0;
                (mine ? w : other).act(Act.POINT);
                (mine ? other : w).act(Act.LISTEN);
                if (t % 70 == 10) {
                    Said.tell(mine ? w : other, Said.pick(key, w.getRandom()));
                    Voices.shout(mine ? w : other);
                }
                if (w.town != null && w.town.settled() && t > 200) e.time = Math.min(e.time, t + 120);
                return true;
            }
            case "settle" -> {
                if (t == 20 || t == 130) Said.tell(w, Said.pick(key, w.getRandom()));
                if (t == 200 && w.town != null && w.town.quarrel() instanceof Citizen loud) {
                    loud.mind.touch(14);
                    Said.tell(loud, Said.pick(key + ".calm", w.getRandom()));
                }
            }
            case "load" -> {
                // the arms are empty now, and the other one has something
                if (t == 14) {
                    w.hold(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                    this.noise(level, SoundEvents.ITEM_PICKUP, 0.4F, 0.7F);
                    if (w.getRandom().nextInt(2) == 0) Said.tell(w, Said.pick(key, w.getRandom()));
                }
                if (t == 80 && e.trades != null && w.getRandom().nextInt(2) == 0) Said.tell(e.trades, Said.pick("people.dragon_realms.load.thanks", w.getRandom()));
            }
            case "seek" -> {
                if (t == 12) Said.tell(w, Said.pick(key, w.getRandom()));
                if (t == 60 && e.trades != null) Said.tell(e.trades, Said.pick("people.dragon_realms.seek.yes", w.getRandom()));
            }
            case "pair" -> {
                if (e.partner == null) return true;
                if (t == 60 && w.getRandom().nextBoolean()) Said.tell(w, Said.pick(key, w.getRandom()));
                if (t > e.time - 70) {
                    w.act(Act.HUG);
                    e.partner.act(Act.HUG);
                    if (t % 20 == 0) level.sendParticles(ParticleTypes.HEART, w.getX(), w.getEyeY() + 0.4, w.getZ(), 1, 0.2, 0.1, 0.2, 0);
                    return true;
                }
            }
            case "give" -> {
                if (t == 30) {
                    Said.tell(w, Said.pick(key, w.getRandom()));
                    Citizen poor = w.town == null ? null : w.town.nearest(w, 4, c -> c.job() == Job.BEGGAR);
                    if (poor != null) Said.tell(poor, Said.pick("people.dragon_realms.thanks", w.getRandom()));
                }
            }
            default -> {
                if (t == 40) Said.tell(w, Said.pick(key, w.getRandom()));
            }
        }
        return false;
    }

    /** Eight bars that everybody plays in their own way: five notes that never quarrel with each other. */
    private void tune(ServerLevel level, int t) {
        if (t < 20 || t % 6 != 0) return;
        Citizen w = this.who;
        int beat = t / 6, bar = beat / 8 % 4;
        long h = (w.soul() + (bar == 2 ? 7 : bar == 3 ? 3 : 0)) * 0x9E3779B97F4A7C15L ^ (beat % 8) * 0xBF58476D1CE4E5B9L;
        int d = (int) ((h ^ h >>> 29) >>> 40 & 15);
        if (beat % 8 != 0 && d > 10) return;
        int[] scale = {0, 3, 5, 7, 10, 12, 15};
        int note = beat % 16 == 0 ? 0 : scale[d % scale.length];
        float pitch = (float) Math.pow(2, (note - 9 + w.guise().dice(76) % 5) / 12.0);
        level.playSound(null, w.getX(), w.getEyeY(), w.getZ(), SoundEvents.NOTE_BLOCK_GUITAR.value(), SoundSource.NEUTRAL, 0.5F, pitch);
        if (beat % 8 == 0) level.playSound(null, w.getX(), w.getEyeY(), w.getZ(), SoundEvents.NOTE_BLOCK_GUITAR.value(), SoundSource.NEUTRAL, 0.35F, pitch / 2 + 0.25F);
        if (beat % 4 == 0) level.sendParticles(ParticleTypes.NOTE, w.getX(), w.getEyeY() + 0.5, w.getZ(), 0, d / 16.0, 0, 0, 1);
    }

    private void noise(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, this.who.getX(), this.who.getY(), this.who.getZ(), sound, SoundSource.NEUTRAL, volume, pitch * (0.92F + this.who.getRandom().nextFloat() * 0.16F));
    }

    /** when the bell began to call them, and when they heard it last */
    private long firstCall, lastCall = -1000;

    /** A service has begun: goes there and stays while it is asked for. */
    void worship(ServerLevel level, BlockPos altar, BlockPos place, int ticks) {
        Errand e = this.errand;
        // not all of them drop what they hold at the first stroke of the bell, and get stuck in the same door
        long now = level.getGameTime();
        if (now - this.lastCall > 400) this.firstCall = now;
        this.lastCall = now;
        if (ticks < 200 && this.who.job() != Job.PRIEST && (e == null || !e.worship) && now - this.firstCall < this.who.guise().dice(88) % 240) return;
        if (e == null || !e.worship || !e.at.equals(place)) {
            this.leave();
            e = new Errand(place.immutable());
            e.worship = true;
            e.facing(Vec3.atCenterOf(altar)).act(this.who.job() == Job.PRIEST ? Act.PREACH : Act.PRAY, ticks).aim(this.who.job() == Job.PRIEST ? "preach" : "service");
            e.since = level.getGameTime();
            this.errand = e;
        }
        if (e.arrived >= 0) e.time = this.who.tickCount - e.arrived + Math.max(ticks, 50);
    }

    // ---- what to do next

    @Nullable
    private Errand plan(ServerLevel level, Duty duty) {
        Citizen w = this.who;
        if (w.town == null) return this.alone(level, duty);
        return switch (duty) {
            case SLEEP -> this.bed(level);
            case MEAL -> {
                // hunger decides about the plate, not the dice
                boolean hungry = w.mind.need(Mind.Need.FOOD) > 35;
                if (hungry) w.mind.meet(Mind.Need.FOOD);
                yield this.gather(level, j -> j == Job.COOK, hungry ? Act.EAT : Act.DRINK, 900);
            }
            case TEMPLE -> {
                w.mind.meet(Mind.Need.FAITH);
                yield this.gather(level, j -> j == Job.PRIEST, Act.PRAY, 1400);
            }
            case STROLL -> this.stroll(level);
            case WATCH -> this.watch(level);
            case FEAST -> this.feast(level);
            case MOURN -> {
                Errand e = this.gather(level, j -> j == Job.PRIEST, Act.PRAY, 900);
                yield e.aim != null && e.aim.what().equals("pray") ? e.aim("mourn") : e;
            }
            case HOME -> this.shelter(level);
            case WORK -> this.work(level);
        };
    }

    /** Somebody without a town (from an egg): works and walks around where they are. */
    private Errand alone(ServerLevel level, Duty duty) {
        if (duty == Duty.SLEEP && level.getBlockState(this.who.home).getBlock() instanceof BedBlock) return this.bed(level);
        if (this.who.getRandom().nextInt(3) == 0) {
            Room room = Room.look(level, this.who.home, 7);
            if (!room.floor.isEmpty()) return new Errand(any(room.floor)).act(Act.IDLE, 80 + this.who.getRandom().nextInt(100)).aim("around");
        }
        return this.work(level);
    }

    private <T> T any(List<T> list) {
        return list.get(this.who.getRandom().nextInt(list.size()));
    }

    private Errand bed(ServerLevel level) {
        Citizen w = this.who;
        BlockPos home = w.home;
        BlockState state = level.getBlockState(home);
        if (state.getBlock() instanceof BedBlock) {
            BlockPos head = state.getValue(BedBlock.PART) == BedPart.HEAD ? home : home.relative(state.getValue(BedBlock.FACING));
            if (w.town == null || w.town.nearest(w, 200, c -> c.isSleeping() && c.getSleepingPos().filter(head::equals).isPresent()) == null) {
                BlockPos beside = Room.start(level, home);
                Errand e = new Errand(beside == null ? home : beside).act(Act.IDLE, FOREVER).aim("sleep");
                e.bed = head;
                return e;
            }
        }
        // no bed: on the floor against the wall
        return new Errand(this.spot()).act(Act.BEG, 1200).aim("corner");
    }

    private BlockPos spot() {
        return this.who.spot == null ? this.who.home : this.who.spot;
    }

    /** A stall under the open sky and not a house. */
    private static boolean outside(ServerLevel level, Room room) {
        int n = 0, open = 0;
        for (int i = 0; i < room.floor.size(); i += 1 + room.floor.size() / 12, n++) if (level.canSeeSky(room.floor.get(i).above())) open++;
        return open * 2 > n;
    }

    /** To the tavern or the temple: a free seat, or a place to stand or to kneel. */
    Errand gather(ServerLevel level, Predicate<Job> host, Act act, int time) {
        Citizen w = this.who;
        List<BlockPos> hosts = w.town.spots(host, w.position());
        if (hosts.isEmpty()) return this.stroll(level);
        BlockPos at = hosts.get(w.guise().dice(21) % Math.min(2, hosts.size()));
        Room room = w.town.room(at, 9);
        if (room.floor.isEmpty()) return this.stroll(level);
        List<Room.Seat> free = room.seats.stream().filter(s -> !room.taken.contains(s.at())).toList();
        Errand e;
        if (!free.isEmpty()) {
            e = this.sit(level, room, this.any(free)).act(act == Act.PRAY ? Act.SIT : act, time + w.getRandom().nextInt(400));
        } else {
            BlockPos cell = null;
            for (int i = 0; i < 8 && cell == null; i++) {
                BlockPos c = this.any(room.floor);
                if (c.distSqr(at) > 5 && w.town.nearest(w, 40, o -> o.distanceToSqr(Vec3.atBottomCenterOf(c)) < 1.7) == null) cell = c;
            }
            if (cell == null) return this.stroll(level);
            e = new Errand(cell).act(act == Act.EAT ? Act.DRINK : act, 400 + w.getRandom().nextInt(400)).facing(Vec3.atCenterOf(at));
        }
        // a stall in the square is no tavern
        String where = level.canSeeSky(e.at.above()) ? ".out" : "";
        e.aim(e.act == Act.EAT ? "eat" + where : e.act == Act.DRINK ? "drink" + where : host.test(Job.PRIEST) ? "pray" : "tavern");
        if (e.act == Act.EAT) e.hold(new ItemStack(w.guise().dice(3) % 2 == 0 ? Items.BREAD : Items.COOKED_CHICKEN));
        if (e.act == Act.DRINK) e.hold(new ItemStack(People.MUG.get()));
        return e;
    }

    Errand sit(ServerLevel level, Room room, Room.Seat seat) {
        BlockPos front = seat.at().relative(Direction.fromYRot(seat.yaw()));
        Errand e = new Errand(Room.stands(level, front) ? front : seat.at());
        e.seat = seat;
        e.room = room;
        room.taken.add(seat.at());
        return e;
    }

    /** Goes up to somebody who has time too. Both keep it in mind. */
    @Nullable
    Errand meet(ServerLevel level, Citizen friend) {
        Citizen w = this.who;
        BlockPos at = Room.start(level, friend.blockPosition()), beside = null;
        if (at != null) for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(w.getRandom())) if (Room.stands(level, at.relative(d))) beside = at.relative(d);
        if (beside == null) return null;
        int time = 300 + w.getRandom().nextInt(500);
        Pastimes.Idea after = friend.routine.later();
        friend.routine.leave();
        Errand theirs = new Errand(at).act(Act.LISTEN, time + 200).aim("talk", Report.name(w)), mine = new Errand(beside).act(Act.TALK, time).aim("talk", Report.name(friend));
        theirs.partner = w;
        theirs.then = after;
        mine.partner = friend;
        theirs.since = level.getGameTime();
        friend.routine.errand = theirs;
        w.mind.meet(Mind.Need.COMPANY);
        friend.mind.meet(Mind.Need.COMPANY);
        return mine;
    }

    /** In the square with music: who plays, who dances and who drinks. */
    private Errand feast(ServerLevel level) {
        Citizen w = this.who;
        var dice = w.getRandom();
        w.mind.meet(Mind.Need.FUN);
        if (w.town.musician() == null && w.guise().dice(77) % 4 == 0) {
            BlockPos at = Pastimes.open(level, w);
            if (at != null) {
                w.town.plays(w);
                return new Errand(at).act(Act.LUTE, 1500).hold(new ItemStack(People.LUTE.get())).aim("lute");
            }
        }
        Citizen plays = w.town.musician();
        int d = dice.nextInt(10);
        if (plays != null && d < 6) {
            BlockPos at = Pastimes.around(level, w, plays.position(), 3, 8);
            if (at != null) return new Errand(at).act(d < 4 ? Act.DANCE : Act.CHEER, 300 + dice.nextInt(500)).facing(plays.getEyePosition()).aim(d < 4 ? "dance" : "music");
        }
        if (d < 8) {
            Room square = w.town.square();
            if (!square.floor.isEmpty()) return new Errand(this.any(square.floor)).act(d == 7 ? Act.LAUGH : Act.DRINK, 300 + dice.nextInt(300)).hold(new ItemStack(People.MUG.get())).aim("feast");
        }
        return this.stroll(level);
    }

    /** Home, or to the tavern if one would be there alone. */
    private Errand shelter(ServerLevel level) {
        Citizen w = this.who;
        boolean danger = w.town.alerted();
        Room room = w.town.room(w.home, 5);
        if (!danger && w.guise().dice(24) % 2 == 0 || room.floor.isEmpty()) {
            Errand e = this.gather(level, j -> j == Job.COOK, Act.DRINK, 700);
            return danger || e.aim == null || !e.aim.what().startsWith("drink") ? e : e.aim("shelter");
        }
        Errand e = new Errand(this.any(room.floor)).aim(danger ? "danger" : w.town.wet() ? "rain" : "home");
        e.speed = 1.12;
        return w.getRandom().nextInt(3) == 0 ? e.act(Act.READ, 500).hold(new ItemStack(People.OPEN_BOOK.get())) : e.act(Act.IDLE, 300);
    }

    /** Through the square and the streets, stopping to talk with who has time too. */
    private Errand stroll(ServerLevel level) {
        Citizen w = this.who;
        if (w.getRandom().nextInt(5) < 3) {
            Citizen friend = w.town.nearest(w, 16, c -> Pastimes.free(c) && c.routine.duty == Duty.STROLL && !Kin.rivals(w, c));
            Errand talk = friend == null ? null : this.meet(level, friend);
            if (talk != null) return talk;
        }
        Room square = w.town.square();
        if (square.floor.isEmpty()) return this.work(level);
        if (w.getRandom().nextInt(4) == 0) {
            List<Room.Seat> free = square.seats.stream().filter(s -> !square.taken.contains(s.at())).toList();
            if (!free.isEmpty()) return this.sit(level, square, this.any(free)).act(Act.SIT, 500 + w.getRandom().nextInt(500)).aim("bench");
        }
        Errand e = new Errand(this.any(square.floor)).act(w.getRandom().nextInt(3) == 0 ? Act.LOOK : Act.IDLE, 60 + w.getRandom().nextInt(160)).aim("stroll");
        e.speed = 0.76;
        return e;
    }

    /** Guards: a while at their post, then to that of another one and back. */
    private Errand watch(ServerLevel level) {
        Citizen w = this.who;
        this.patrol = (this.patrol + 1) % 3;
        if (level.isDarkOutside() && this.near < 60 && w.getRandom().nextInt(3) == 0) {
            Errand door = this.door(level);
            if (door != null) return door;
        }
        if (this.patrol != 0 && w.job() == Job.GUARD) {
            List<BlockPos> close = w.town.spots(j -> j.fights, w.position()).stream().filter(p -> p.distSqr(this.spot()) < 48 * 48 && Math.abs(p.getY() - this.spot().getY()) < 6).toList();
            if (close.size() > 1) {
                Errand e = new Errand(this.any(close)).act(Act.GUARD, 160 + w.getRandom().nextInt(200)).aim("round");
                e.speed = 0.8;
                return e;
            }
        }
        Errand e = new Errand(this.spot()).act(Act.GUARD, 700 + w.getRandom().nextInt(900)).aim("post", Component.translatable("doing.dragon_realms.until." + this.relief(level)));
        e.yaw = this.outwards();
        return e;
    }

    /** Which part of the day it is when they are relieved: a guard always knows. */
    private String relief(ServerLevel level) {
        int t = this.time(level), d = this.who.guise().dice(12);
        for (int ahead = 200; ahead < 24000; ahead += 200) {
            Duty then = this.usual((t + ahead) % 24000, d);
            if (then == Duty.WATCH) continue;
            int hour = (t + ahead) % 24000;
            return then == Duty.MEAL ? hour < 9000 ? "noon" : "dusk" : hour > 12500 && hour < 20000 ? "night" : "dawn";
        }
        return "dawn";
    }

    /** Somebody has forgotten to shut a door, and it is night. */
    @Nullable
    private Errand door(ServerLevel level) {
        BlockPos from = this.who.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-9, -2, -9), from.offset(9, 2, 9))) {
            BlockState state = level.getBlockState(p);
            if (!(state.getBlock() instanceof DoorBlock) || !DoorBlock.isWoodenDoor(state) || !state.getValue(DoorBlock.OPEN) || state.getValue(DoorBlock.HALF) != net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) continue;
            if (this.who.town == null || this.who.town.nearest(this.who, 200, c -> p.distToCenterSqr(c.position()) < 6) != null || level.getNearestPlayer(p.getX(), p.getY(), p.getZ(), 5, false) != null) continue;
            BlockPos door = p.immutable();
            for (Direction d : Direction.Plane.HORIZONTAL) if (Room.stands(level, door.relative(d, 2))) {
                this.opened.add(door);
                return new Errand(door.relative(d, 2)).act(Act.POINT, 30).facing(Vec3.atCenterOf(door)).aim("door");
            }
        }
        return null;
    }

    /** To where there is most to see: away from the walls, and from the middle of the place if it is all the same. */
    private float outwards() {
        ServerLevel level = (ServerLevel) this.who.level();
        BlockPos at = this.errand == null ? this.spot() : this.errand.at;
        Vec3 way = this.who.town == null ? Vec3.ZERO : Vec3.atCenterOf(at).subtract(Vec3.atCenterOf(this.who.town.realm.centre())).horizontal().normalize();
        Direction best = Direction.SOUTH;
        double most = -1;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            double value = sight(level, at, d.toYRot()) + (way.x * d.getStepX() + way.z * d.getStepZ()) * (this.who.job().fights ? 1.5 : -0.8);
            if (value > most) {
                most = value;
                best = d;
            }
        }
        return best.toYRot();
    }

    private Errand work(ServerLevel level) {
        Citizen w = this.who;
        var dice = w.getRandom();
        BlockPos at = this.spot();
        if (!this.benchLooked) {
            this.benchLooked = true;
            this.bench = this.bench(level, at);
        }
        Vec3 front = this.bench == null ? null : Vec3.atCenterOf(this.bench);
        Errand here = new Errand(at).facing(front);
        if (front == null) here.yaw = this.outwards();
        int some = 240 + dice.nextInt(400);
        // a pause is a pause: they look around and not at the wall behind the bench
        Errand pause = new Errand(at).act(Act.IDLE, 120 + dice.nextInt(200)).aim("pause");
        pause.yaw = this.outwards();
        String work = "work." + w.job().id();
        switch (w.job()) {
            case FARMER -> {
                if (this.field == null) this.field = this.field(level, at);
                if (this.field.isEmpty()) return dice.nextInt(4) > 0 ? here.act(Act.HOE, some).hold(new ItemStack(Items.IRON_HOE)).aim(work) : pause;
                BlockPos crop = this.any(this.field);
                for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(dice)) {
                    BlockPos side = crop.relative(d);
                    if (!Room.free(level, side) || !Room.free(level, side.above())) continue;
                    Errand e = new Errand(side).facing(Vec3.atCenterOf(crop));
                    if (dice.nextInt(6) == 0 && !level.isRaining()) return e.act(Act.SPLASH, 78).hold(new ItemStack(Items.WATER_BUCKET)).aim("water");
                    if (dice.nextInt(6) == 0) return e.act(Act.CROUCH, 120 + dice.nextInt(100)).aim("crops");
                    return e.act(Act.HOE, 150 + dice.nextInt(200)).hold(new ItemStack(Items.IRON_HOE)).aim(work);
                }
                return pause;
            }
            case SMITH -> {
                return dice.nextInt(5) == 0 ? pause : here.act(Act.HAMMER, some).hold(new ItemStack(People.HAMMER.get())).aim(work);
            }
            case MINER -> {
                return dice.nextInt(4) == 0 ? pause : here.act(Act.MINE, some).hold(new ItemStack(Items.IRON_PICKAXE)).aim(work);
            }
            case COOK -> {
                if (dice.nextInt(3) == 0 && w.town != null) {
                    Room room = w.town.room(at, 9);
                    if (!room.floor.isEmpty()) return new Errand(this.any(room.floor)).act(Act.SWEEP, 200 + dice.nextInt(200)).hold(new ItemStack(People.BROOM.get())).aim(outside(level, room) ? "sweep.out" : "sweep.tavern");
                }
                if (dice.nextInt(3) > 0) return here.act(Act.STIR, some).hold(new ItemStack(People.MUG.get())).aim(work);
                return pause.act(Act.IDLE, some).aim(w.town != null && outside(level, w.town.room(at, 9)) ? "bar.out" : "bar");
            }
            case MERCHANT -> {
                int k = dice.nextInt(5);
                if (k == 1) return here.act(Act.READ, some).hold(new ItemStack(People.OPEN_BOOK.get())).aim("accounts");
                if (k == 2) return here.act(Act.COUNT, some / 2).aim("count");
                // it is no use to call out if there is nobody
                boolean ears = k == 0 && (this.near < 12 || w.town != null && w.town.nearest(w, 9, c -> !c.isSleeping()) != null);
                return pause.act(ears ? Act.WAVE : Act.IDLE, ears ? 60 : some).aim(ears ? "hail" : work);
            }
            case MAGE -> {
                return dice.nextInt(5) < 2 ? here.act(Act.CAST, some).aim("spell") : here.act(Act.READ, some).hold(new ItemStack(People.OPEN_BOOK.get())).aim(work);
            }
            case TAMER -> {
                if (dice.nextInt(3) == 0) return here.act(Act.SWEEP, some).hold(new ItemStack(People.BROOM.get())).aim("sweep.stable");
                return pause.act(Act.IDLE, some / 2).hold(new ItemStack(Items.LEAD)).aim(work);
            }
            case HUNTER -> {
                return dice.nextInt(4) == 0 ? pause : here.act(Act.CARVE, some).hold(new ItemStack(Items.STICK)).aim(work);
            }
            case PRIEST -> {
                int t = hour(level);
                Act act = t > 11700 && t < 13300 ? Act.PREACH : dice.nextInt(3) == 0 ? Act.READ : dice.nextInt(3) == 0 ? Act.SWEEP : Act.PRAY;
                return here.act(act, some).hold(act == Act.READ || act == Act.PREACH ? act == Act.READ ? new ItemStack(People.OPEN_BOOK.get()) : Regalia.book(w.faith()) : act == Act.SWEEP ? new ItemStack(People.BROOM.get()) : ItemStack.EMPTY)
                        .aim(act == Act.PREACH ? "preach" : act == Act.READ ? "scripture" : act == Act.SWEEP ? "sweep.temple" : "pray");
            }
            case LORD -> {
                return dice.nextInt(3) == 0 ? here.act(Act.READ, some).hold(new ItemStack(People.OPEN_BOOK.get())).aim("papers") : dice.nextInt(3) == 0 ? here.act(Act.WRITE, some).aim("letter") : pause.act(Act.IDLE, some).aim(work);
            }
            case BEGGAR -> {
                return here.act(Act.BEG, some * 2).aim(work);
            }
            default -> {
                return here.act(Act.GUARD, some).aim("post", Component.translatable("doing.dragon_realms.until." + this.relief(level)));
            }
        }
    }

    /** What this one works at, next to the spot. */
    @Nullable
    private BlockPos bench(ServerLevel level, BlockPos at) {
        BlockPos best = null;
        int most = 0;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-2, -1, -2), at.offset(2, 1, 2))) {
            BlockState state = level.getBlockState(p);
            if (state.isAir() || p.equals(at)) continue;
            int near = 4 - Math.abs(p.getX() - at.getX()) - Math.abs(p.getZ() - at.getZ()), value = value(this.who.job(), state);
            if (value > 0 && value * 8 + near > most) {
                most = value * 8 + near;
                best = p.immutable();
            }
        }
        return best;
    }

    private static int value(Job job, BlockState state) {
        Block b = state.getBlock();
        boolean fire = b == Blocks.FURNACE || b == Blocks.SMOKER || b == Blocks.BLAST_FURNACE || b == Blocks.CAMPFIRE || b == Blocks.CAULDRON;
        return switch (job) {
            case SMITH -> state.is(BlockTags.ANVIL) ? 4 : b == Blocks.SMITHING_TABLE || b == Blocks.GRINDSTONE ? 2 : fire ? 1 : 0;
            case COOK -> fire ? 3 : b == Blocks.BARREL ? 2 : 0;
            case MINER -> state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.ORES) ? 3 : b == Blocks.STONECUTTER ? 2 : 0;
            case MAGE -> b == Blocks.ENCHANTING_TABLE || b == Blocks.LECTERN ? 4 : b == Blocks.BREWING_STAND ? 3 : b == Blocks.BOOKSHELF ? 1 : 0;
            case MERCHANT -> b == Blocks.BARREL || b == Blocks.CHEST || state.is(BlockTags.WOODEN_SLABS) ? 2 : 0;
            case HUNTER -> b == Blocks.FLETCHING_TABLE ? 4 : b == Blocks.CRAFTING_TABLE ? 1 : 0;
            case PRIEST -> b == Blocks.LECTERN ? 4 : state.is(BlockTags.CANDLES) ? 2 : 0;
            case LORD -> b == Blocks.LECTERN ? 2 : 0;
            default -> 0;
        };
    }

    private List<BlockPos> field(ServerLevel level, BlockPos at) {
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-8, -2, -8), at.offset(8, 2, 8))) {
            BlockState state = level.getBlockState(p);
            if (state.getBlock() instanceof CropBlock || state.isAir() && level.getBlockState(p.below()).getBlock() instanceof FarmlandBlock) all.add(p.immutable());
        }
        java.util.Collections.shuffle(all, new java.util.Random(at.asLong()));
        return all.size() > 40 ? new ArrayList<>(all.subList(0, 40)) : all;
    }

    String what() {
        return this.errand == null ? this.duty + " -" : this.duty + " " + (this.errand.arrived >= 0 ? this.errand.act : "going");
    }

    /** In a few words, to find out what is wrong with somebody. */
    String story() {
        Errand e = this.errand;
        return this.duty + (e == null ? " nothing" : " " + e.act + " at " + e.at.toShortString() + (e.bed != null ? " bed" : "") + (e.seat != null ? " seat" : "") + (e.arrived >= 0 ? " there" : " fails=" + e.fails + " best=" + Math.round(e.best))) + " is at " + this.who.blockPosition().toShortString();
    }

    /** Already where the hour asks for, when brought to life. */
    void begin(ServerLevel level) {
        this.near = near(level, this.who);
        this.duty = this.duty(level);
        Errand e = this.plan(level, this.duty);
        if (e == null) return;
        e.since = level.getGameTime();
        this.errand = e;
        if (e.partner != null) return;
        this.who.setPos(e.at.getX() + 0.5, e.at.getY(), e.at.getZ() + 0.5);
        this.arrive(level, e);
    }
}
