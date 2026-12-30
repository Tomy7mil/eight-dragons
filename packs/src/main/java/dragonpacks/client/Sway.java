package dragonpacks.client;

import com.google.common.collect.MapMaker;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/** How the pack of somebody moves: it is lifted by jumps and steps, leans away when running, and what hangs from it swings. */
public final class Sway {
    private static final Map<LivingEntity, Sway> ALL = new MapMaker().weakKeys().makeMap();
    private static final int JAW = 14;

    /** a value on a spring */
    private static final class Spring {
        private final float pull, keep;
        private float now, before, speed;

        Spring(float pull, float keep) {
            this.pull = pull;
            this.keep = keep;
        }

        void tick(float to, float limit) {
            this.before = this.now;
            this.speed = (this.speed + (to - this.now) * this.pull) * this.keep;
            this.now = Math.clamp(this.now + this.speed, -limit, limit);
            // one strange number would hide the pack for ever
            if (!Float.isFinite(this.now + this.speed)) this.now = this.before = this.speed = 0;
        }

        float at(float partial) {
            return Mth.lerp(partial, this.before, this.now);
        }
    }

    private final LivingEntity wearer;
    private final Spring lift = new Spring(0.35F, 0.72F), lean = new Spring(0.2F, 0.7F), roll = new Spring(0.25F, 0.72F), swingX = new Spring(0.16F, 0.9F), swingZ = new Spring(0.16F, 0.9F);
    private Vec3 at;
    private float yaw;
    private int seen, bite;

    private Sway(LivingEntity wearer) {
        this.wearer = wearer;
        this.at = wearer.position();
        this.yaw = wearer.yBodyRot;
    }

    static Sway of(LivingEntity wearer) {
        Sway sway = ALL.computeIfAbsent(wearer, Sway::new);
        sway.seen = 40;
        return sway;
    }

    static void tickAll() {
        ALL.values().removeIf(s -> --s.seen < 0 || s.wearer.isRemoved());
        ALL.values().forEach(Sway::tick);
    }

    /** The mimic snaps. */
    public static void bite(Entity entity) {
        if (entity instanceof LivingEntity wearer) of(wearer).bite = JAW;
    }

    private void tick() {
        Vec3 now = this.wearer.position(), moved = now.subtract(this.at);
        float turned = Mth.wrapDegrees(this.wearer.yBodyRot - this.yaw);
        this.at = now;
        this.yaw = this.wearer.yBodyRot;
        if (moved.lengthSqr() > 16) moved = Vec3.ZERO;
        if (this.bite > 0) this.bite--;
        double r = this.yaw * Mth.DEG_TO_RAD;
        float ahead = (float) (-Math.sin(r) * moved.x + Math.cos(r) * moved.z), aside = (float) (-Math.cos(r) * moved.x - Math.sin(r) * moved.z);
        float pace = Math.min(1, this.wearer.walkAnimation.speed()), step = this.wearer.walkAnimation.position() * 0.6662F;
        boolean ground = this.wearer.onGround();
        // up is -y in the space of the body, in pixels
        this.lift.tick(ground ? -Math.abs(Mth.sin(step)) * pace * 0.55F : Math.clamp((float) moved.y * 1.6F, -1F, 0.35F), 1.3F);
        this.lean.tick(pace * 0.045F + Math.clamp((float) -moved.y * 0.16F, -0.02F, 0.16F), 0.22F);
        this.roll.tick(ground ? Mth.sin(step) * pace * 0.035F : 0, 0.1F);
        this.swingX.tick(Math.clamp(ahead * 2.2F, -0.8F, 0.8F) + Mth.sin(step * 2) * pace * 0.22F + Math.clamp((float) -moved.y, -0.4F, 0.6F), 1.1F);
        this.swingZ.tick(Math.clamp(aside * 2 + turned * 0.012F, -0.6F, 0.6F) + Mth.sin(step) * pace * 0.16F, 0.8F);
    }

    /** In pixels. */
    float lift(float partial) {
        return this.lift.at(partial);
    }

    float lean(float partial) {
        return Math.max(-0.03F, this.lean.at(partial));
    }

    float roll(float partial) {
        return this.roll.at(partial);
    }

    float swingX(float partial) {
        return this.swingX.at(partial);
    }

    float swingZ(float partial) {
        return this.swingZ.at(partial);
    }

    /** How far the mouth of the mimic is open: it breathes, now and then it licks its lips, and it snaps when it bites. */
    float jaw(float age, float partial) {
        float idle = 0.1F + 0.05F * Mth.sin(age * 0.09F) + 0.3F * Mth.square(Math.max(0, Mth.sin(age * 0.021F) - 0.85F) / 0.15F);
        if (this.bite <= 0) return idle;
        float t = (JAW - this.bite + partial) / JAW;
        return t < 0.45F ? Mth.lerp(t / 0.45F, idle, 1) : t < 0.6F ? Mth.lerp((t - 0.45F) / 0.15F, 1, 0) : Mth.lerp((t - 0.6F) / 0.4F, 0, idle);
    }
}
