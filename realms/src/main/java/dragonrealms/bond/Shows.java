package dragonrealms.bond;

import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Small things done with the body for a moment, on top of whatever else somebody is at: to duck twice for a greeting, to jump, to wave, to nod, to point. And what is to be said a little later. */
public final class Shows {
    public enum What {
        /** down and up again, twice or three times: how players greet */
        BOB(26),
        HOP(30), WAVE(46), NOD(36), CHEER(44), POINT(56), LAUGH(40);

        final int lasts;

        What(int lasts) {
            this.lasts = lasts;
        }
    }

    private static final class Show {
        final Citizen who;
        final What what;
        final int from;
        @Nullable
        final LivingEntity to;
        @Nullable
        final Vec3 at;
        Act before = Act.IDLE;

        Show(Citizen who, What what, int from, @Nullable LivingEntity to, @Nullable Vec3 at) {
            this.who = who;
            this.what = what;
            this.from = from;
            this.to = to;
            this.at = at;
        }
    }

    private record Later(int when, Runnable what) {
    }

    private static final List<Show> NOW = new ArrayList<>();
    private static final List<Later> LATER = new ArrayList<>();
    private static int clock;

    private Shows() {
    }

    static void clear() {
        NOW.clear();
        LATER.clear();
        clock = 0;
    }

    /** Whether somebody could spare a moment for it. */
    public static boolean free(Citizen who) {
        return who.isAlive() && who.drive == null && who.awake() && !who.isAggressive() && !Folks.busy(who) && !(who instanceof Companion c && (c.down() || c.battle.on()));
    }

    /** @param to whom they look at meanwhile; delay: ticks until it begins, for nobody answers at once */
    public static void play(Citizen who, What what, int delay, @Nullable LivingEntity to, @Nullable Vec3 at) {
        if (!free(who)) return;
        for (Show s : NOW) if (s.who == who) return;
        NOW.add(new Show(who, what, clock + delay, to, at));
    }

    /** So many ticks from now. */
    public static void after(int ticks, Runnable what) {
        if (LATER.size() < 200) LATER.add(new Later(clock + ticks, what));
    }

    static void tick(MinecraftServer server) {
        clock++;
        if (!LATER.isEmpty()) for (Later l : List.copyOf(LATER)) if (l.when <= clock) {
            LATER.remove(l);
            dragonrealms.Safely.run("What is said later", l.what);
        }
        if (NOW.isEmpty()) return;
        for (Iterator<Show> it = NOW.iterator(); it.hasNext(); ) {
            Show s = it.next();
            int t = clock - s.from;
            if (t < 0) continue;
            if (!free(s.who) || t > s.what.lasts) {
                if (s.who.isAlive() && s.who.act() == act(s.what, t - 1)) s.who.act(s.before);
                it.remove();
                continue;
            }
            if (t == 0) s.before = s.who.act() == Act.SNEAK ? Act.IDLE : s.who.act();
            run(s, t);
        }
    }

    @Nullable
    private static Act act(What what, int t) {
        return switch (what) {
            case BOB -> t % 9 < 5 ? Act.SNEAK : Act.IDLE;
            case HOP -> null;
            case WAVE -> Act.WAVE;
            case NOD -> Act.LISTEN;
            case CHEER -> Act.CHEER;
            case POINT -> Act.POINT;
            case LAUGH -> Act.LAUGH;
        };
    }

    private static void run(Show s, int t) {
        Citizen w = s.who;
        if (s.before.seated() && s.what != What.WAVE) return;
        Act act = act(s.what, t);
        if (act != null) w.act(act);
        Vec3 look = s.at != null ? s.at : s.to == null || s.to.isRemoved() ? null : s.to.getEyePosition();
        if (look != null) {
            w.getLookControl().setLookAt(look.x, look.y, look.z, 40, 40);
            boolean still = w.getDeltaMovement().horizontalDistanceSqr() < 0.002;
            if (still || s.what == What.POINT) {
                float yaw = net.minecraft.util.Mth.approachDegrees(w.getYRot(), w.yawTo(look), 18);
                w.setYRot(yaw);
                w.setYBodyRot(yaw);
            }
        }
        if (s.what == What.HOP && (t == 0 || t == 13) && w.onGround()) {
            w.setDeltaMovement(w.getDeltaMovement().x, 0.42, w.getDeltaMovement().z);
            w.setOnGround(false);
            w.syncVelocity = true;
        }
        if (s.what == What.CHEER && t % 12 == 4 && w.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, w.getX(), w.getY(1.05), w.getZ(), 3, 0.4, 0.2, 0.4, 0);
        if (s.what == What.POINT && t == 2) w.swingForAttack(InteractionHand.MAIN_HAND);
    }
}
