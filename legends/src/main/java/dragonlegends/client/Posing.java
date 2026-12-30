package dragonlegends.client;

import dragonlegends.DragonLegends;
import dragonlegends.fight.Pose;
import dragonlegends.fight.Show;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.WeakHashMap;

/** What a legend does right now, softened at both ends: a pose comes and goes, it does not jump. */
final class Posing {
    /** @param t ticks since it began, @param x the share of it that is over, @param w how much of it there is, @param sit whether it is on its perch, from 0 to 1 */
    record Now(int phase, Pose pose, float t, float x, float w, float sit) {
        static final Now NOTHING = new Now(1, Pose.NONE, 0, 0, 0, 0);

        float is(Pose p) {
            return this.pose == p ? this.w : 0;
        }

        /** from 0 to 1 between two moments, in ticks */
        float ramp(float a, float b) {
            return smooth((this.t - a) / (b - a));
        }

        /** up from a to b, down from c to d */
        float hump(float a, float b, float c, float d) {
            return this.ramp(a, b) * (1 - this.ramp(c, d));
        }
    }

    private static final class Memory {
        Show show = Show.CALM;
        float w, sit = -1, time;
        Pose pose = Pose.NONE;
        int since, length;
    }

    private static final Map<Entity, Memory> ALL = new WeakHashMap<>();

    private Posing() {
    }

    static float smooth(float x) {
        x = Math.clamp(x, 0F, 1F);
        return x * x * (3 - 2 * x);
    }

    static Now of(Entity e, float partial, boolean sits) {
        Memory m = ALL.computeIfAbsent(e, _ -> new Memory());
        Show show = e.getData(DragonLegends.SHOW);
        float time = e.level().getGameTime() + partial, step = m.time == 0 ? 1 : Math.clamp(time - m.time, 0F, 4F);
        m.time = time;
        if (show.pose() != Pose.NONE && (show.since() != m.since || show.pose() != m.pose)) {
            // a new one begins where the last one is still felt
            m.w = Math.min(m.w, 0.35F);
            m.pose = show.pose();
            m.since = show.since();
            m.length = Math.max(1, show.length());
        }
        boolean on = show.pose() != Pose.NONE && time - m.since < m.length + 2;
        m.w = Mth.approach(m.w, on ? 1 : 0, step / (on ? 6F : 8F));
        m.sit = m.sit < 0 ? sits ? 1 : 0 : Mth.approach(m.sit, sits ? 1 : 0, step / 16F);
        float t = Math.max(0, time - (float) m.since);
        return new Now(show.phase(), m.pose, t, Math.min(1, t / m.length), smooth(m.w), smooth(m.sit));
    }
}
