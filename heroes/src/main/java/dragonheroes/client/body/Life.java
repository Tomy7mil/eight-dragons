package dragonheroes.client.body;

import com.google.common.collect.MapMaker;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/** What somebody has been doing for the last second, so that tails, wings and ears can answer to it a bit later. */
final class Life {
    private static final Map<LivingEntity, Life> ALL = new MapMaker().weakKeys().makeMap();
    private static final int PAST = 32;
    /** ticks between a joint of a chain and the next one */
    private static final float DELAY = 1.15F;
    static final int LINKS = 14;

    /** Everything as it is at one moment. turn: degrees per tick, rise and go: blocks per tick, for every link of a chain; the rest from 0 to 1. */
    static final class Now {
        final float[] turn = new float[LINKS], rise = new float[LINKS], go = new float[LINKS];
        float age, air, beat, phase, water, crouch, lying, sit, sleep, hurt;
        int seed;
    }

    private final float[] turn = new float[PAST], rise = new float[PAST], go = new float[PAST];
    private final float[] was = new float[8], is = new float[8];
    private float turned, turning, rising, risen, went, phase, lastPhase, yaw;
    private Vec3 at;
    private int tick;

    private Life(LivingEntity avatar) {
        this.tick = avatar.tickCount;
        this.at = avatar.position();
        this.yaw = avatar.yBodyRot;
        this.phase = this.lastPhase = avatar.getId() % 20;
    }

    static Now of(LivingEntity avatar, float partial, float age) {
        Life life = ALL.computeIfAbsent(avatar, Life::new);
        int passed = avatar.tickCount - life.tick;
        if (passed < 0 || passed > 20) {
            ALL.put(avatar, life = new Life(avatar));
        } else if (passed > 0) {
            Vec3 way = avatar.position().subtract(life.at).scale(1.0 / passed);
            float turn = Mth.wrapDegrees(avatar.yBodyRot - life.yaw) / passed;
            for (int i = 0; i < Math.min(passed, 6); i++) life.step(avatar, way, turn);
            life.tick = avatar.tickCount;
            life.at = avatar.position();
            life.yaw = avatar.yBodyRot;
        }
        return life.now(avatar, partial, age);
    }

    private void step(LivingEntity avatar, Vec3 way, float turn) {
        if (way.lengthSqr() > 16) way = Vec3.ZERO;
        double r = avatar.yBodyRot * Mth.DEG_TO_RAD;
        // springs that go a bit too far and come back
        this.turning = this.turning * 0.70F + (Math.clamp(turn, -30, 30) - this.turned) * 0.24F;
        this.turned += this.turning;
        this.rising = this.rising * 0.66F + (Math.clamp((float) way.y, -1.4F, 1) - this.risen) * 0.28F;
        this.risen += this.rising;
        this.went += (Math.clamp((float) (-Math.sin(r) * way.x + Math.cos(r) * way.z), -0.3F, 0.7F) - this.went) * 0.25F;
        push(this.turn, this.turned);
        push(this.rise, this.risen);
        push(this.go, this.went);
        System.arraycopy(this.is, 0, this.was, 0, this.is.length);
        boolean lying = avatar.isFallFlying() || avatar.isVisuallySwimming(), sleeping = avatar.hasPose(Pose.SLEEPING);
        boolean air = !avatar.onGround() && !avatar.isInWater() && !avatar.isPassenger() && !avatar.onClimbable() && !lying && !sleeping;
        this.follow(0, air ? 1 : 0, air ? 0.4F : 0.18F);
        // falling fast they only glide
        this.follow(1, air ? way.y < -0.55 ? 0.12F : 1 : 0, 0.3F);
        this.follow(2, avatar.isInWater() ? 1 : 0, 0.12F);
        this.follow(3, avatar.isCrouching() ? 1 : 0, 0.35F);
        this.follow(4, lying || avatar.isAutoSpinAttack() ? 1 : 0, 0.25F);
        this.follow(5, avatar.isPassenger() ? 1 : 0, 0.3F);
        this.follow(6, sleeping ? 1 : 0, 0.5F);
        this.follow(7, avatar.hurtTime > 0 ? 1 : 0, avatar.hurtTime > 0 ? 0.7F : 0.12F);
        this.lastPhase = this.phase;
        this.phase += 0.09F + this.is[1] * 1.15F;
    }

    private void follow(int what, float to, float speed) {
        this.is[what] += (to - this.is[what]) * speed;
    }

    private static void push(float[] past, float value) {
        System.arraycopy(past, 0, past, 1, PAST - 1);
        past[0] = value;
    }

    private static float past(float[] past, float ago) {
        int i = Math.min(PAST - 2, (int) ago);
        return past[i] + (past[i + 1] - past[i]) * Math.min(1, ago - i);
    }

    private Now now(LivingEntity avatar, float partial, float age) {
        Now now = new Now();
        for (int i = 0; i < LINKS; i++) {
            float ago = 1 - partial + i * DELAY;
            now.turn[i] = past(this.turn, ago);
            now.rise[i] = past(this.rise, ago);
            now.go[i] = past(this.go, ago);
        }
        now.age = age;
        now.seed = avatar.getId();
        now.phase = Mth.lerp(partial, this.lastPhase, this.phase);
        now.air = this.mix(0, partial);
        now.beat = this.mix(1, partial);
        now.water = this.mix(2, partial);
        now.crouch = this.mix(3, partial);
        now.lying = this.mix(4, partial);
        now.sit = this.mix(5, partial);
        now.sleep = this.mix(6, partial);
        now.hurt = this.mix(7, partial);
        return now;
    }

    private float mix(int what, float partial) {
        return Mth.lerp(partial, this.was[what], this.is[what]);
    }
}
