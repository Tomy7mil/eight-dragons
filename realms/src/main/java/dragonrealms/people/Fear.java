package dragonrealms.people;

import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.BiConsumer;

/** Those who do not fight: run from what is dangerous and hide, or run to tell the guards what they have seen. */
public final class Fear {
    /** Called when somebody alarmed has got to a guard: the crime is known from then on, whatever time was left. */
    public static BiConsumer<Citizen, ServerPlayer> onTold = (_, _) -> {
    };
    /** a sprinting player is faster */
    private static final double RUN = 1.24;

    private final Citizen who;
    @Nullable
    private LivingEntity from;
    private int until, next, cries;
    private boolean telling, told;
    /** where something terrible lies: runs to tell the first guard */
    @Nullable
    private Vec3 horror;

    Fear(Citizen who) {
        this.who = who;
    }

    public boolean on() {
        return this.from != null || this.horror != null;
    }

    @Nullable
    LivingEntity of() {
        return this.from;
    }

    void of(LivingEntity danger, int ticks) {
        if (this.telling && this.from != danger) return;
        this.from = danger;
        this.until = Math.max(this.until, this.who.tickCount + ticks);
        this.next = 0;
        this.breaks(danger);
    }

    /** Nobody explains to the one of whom they are afraid why they run. */
    private void breaks(LivingEntity danger) {
        if (this.who.visitor == danger) Talk.shut(this.who);
        else Talk.breaks(this.who, "fear");
    }

    void alarm(ServerPlayer culprit, int ticks) {
        this.telling = true;
        this.told = false;
        this.from = culprit;
        this.until = this.who.tickCount + ticks;
        this.next = this.cries = 0;
        this.breaks(culprit);
    }

    void fright(Vec3 at, int ticks) {
        if (this.from != null) return;
        this.horror = at;
        this.until = this.who.tickCount + ticks;
        this.next = this.who.tickCount + 25;
        Talk.breaks(this.who, "fear");
    }

    private boolean horrified(ServerLevel level) {
        Citizen w = this.who;
        if (w.tickCount > this.until) {
            this.horror = null;
            w.act(Act.IDLE);
            return false;
        }
        if (w.tickCount < this.next) return true;
        w.routine.doors(level);
        Citizen guard = w.town == null ? null : w.town.nearest(w, 120, c -> c.job().fights && c.awake());
        if (guard != null && guard.distanceToSqr(w) < 12) {
            if (!guard.fight.seeks() && !guard.fight.on()) guard.fight.search(this.horror, 700);
            this.until = Math.min(this.until, w.tickCount + 40);
            w.act(Act.POINT);
        } else if (w.getNavigation().isDone()) {
            this.next = w.tickCount + 10;
            w.act(Act.ALARM);
            Vec3 to = guard != null ? guard.position() : Vec3.atBottomCenterOf(w.home);
            if (!w.getNavigation().moveTo(to.x, to.y, to.z, 1, RUN)) w.act(Act.COWER);
        }
        return true;
    }

    void calm() {
        this.horror = null;
        if (this.from == null) return;
        this.from = null;
        this.telling = false;
        this.until = 0;
        this.who.getNavigation().stop();
        this.who.act(Act.IDLE);
    }

    boolean tick(ServerLevel level) {
        Citizen w = this.who;
        if (w.fights()) return false;
        if (this.from == null && this.horror != null && !w.isSleeping()) return this.horrified(level);
        if (this.from == null) {
            // monsters close by
            if (w.isSleeping() || w.routine.near > 48 || (w.tickCount + w.getId()) % 30 != 0) return false;
            Mob near = level.getNearestEntity(level.getEntitiesOfClass(Mob.class, w.getBoundingBox().inflate(28, 24, 28), m -> Beasts.dragon(m) && m.isAlive() || m instanceof Enemy && m.isAlive() && m.distanceToSqr(w) < 90 && Math.abs(m.getY() - w.getY()) < 5 && w.hasLineOfSight(m)),
                    net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().range(28).ignoreLineOfSight(), w, w.getX(), w.getY(), w.getZ());
            if (near == null) return false;
            w.routine.leave();
            this.of(near, 160);
            // the guard cannot be everywhere, but it has ears
            if (w.town != null && w.town.cries()) {
                Voices.shout(w);
                Said.tell(w, Said.pick("people.dragon_realms.cry", w.getRandom()));
                w.town.rouse(near.position());
            }
        }
        if (w.tickCount > this.until || this.from.isRemoved() || !this.from.isAlive() && w.tickCount > this.until - 60) {
            this.calm();
            return false;
        }
        w.routine.doors(level);
        if (w.tickCount >= this.cries) {
            this.cries = w.tickCount + 50 + w.getRandom().nextInt(50);
            Voices.shout(w);
            if (this.telling && !this.told) Said.tell(w, Said.pick("people.dragon_realms.alarm", w.getRandom()));
            else if (w.getRandom().nextInt(3) == 0) Said.tell(w, Said.pick("people.dragon_realms.fear", w.getRandom()));
        }
        boolean moves = !w.getNavigation().isDone();
        double far = this.from.distanceTo(w);
        if (this.telling && !this.told) {
            Citizen guard = w.town == null ? null : w.town.nearest(w, 160, c -> c.job().fights && c.awake());
            if (guard != null) {
                w.act(Act.ALARM);
                if (guard.distanceToSqr(w) < 16) {
                    this.told = true;
                    if (this.from instanceof ServerPlayer culprit) onTold.accept(w, culprit);
                    return true;
                }
                if (w.tickCount >= this.next || !moves) {
                    this.next = w.tickCount + 20;
                    w.getNavigation().moveTo(guard, RUN);
                }
                return true;
            }
        }
        if (far < 12 && (w.tickCount >= this.next || !moves)) {
            this.next = w.tickCount + 25;
            w.act(Act.ALARM);
            BlockPos home = w.home;
            Vec3 away;
            // home, if the danger is not on the way
            if (home.distToCenterSqr(this.from.position()) > home.distToCenterSqr(w.position()) && home.distToCenterSqr(w.position()) > 9) away = Vec3.atBottomCenterOf(home);
            else away = DefaultRandomPos.getPosAway(w, 14, 5, this.from.position());
            if (away != null) w.getNavigation().moveTo(away.x, away.y, away.z, 1, RUN);
            else if (!moves) w.act(Act.COWER);
        } else if (!moves) {
            w.act(Act.COWER);
            w.getLookControl().setLookAt(this.from, 10, 30);
        }
        return true;
    }

    /** Whether somebody is on the way to tell what this one has done. */
    public boolean telling(ServerPlayer culprit) {
        return this.telling && !this.told && this.from == culprit;
    }

    /** On the way to tell somebody what they have seen. */
    boolean telling() {
        return this.telling && !this.told;
    }

    /** Beggars look away. */
    static boolean honest(Citizen citizen) {
        return citizen.job() != Job.BEGGAR;
    }
}
