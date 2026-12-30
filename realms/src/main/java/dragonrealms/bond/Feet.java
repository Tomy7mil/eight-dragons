package dragonrealms.bond;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Walks where the way says, and besides steps to any side without turning the body, for those who fight. */
public final class Feet extends MoveControl<Companion> {
    @Nullable
    private Vec3 step;
    private double fast;

    Feet(Companion who) {
        super(who);
    }

    /** What has to be given to the game for so many blocks in a tick, on ordinary ground. */
    static double push(double blocks) {
        return Math.sqrt(0.454 * blocks);
    }

    /** One tick in that direction. */
    void step(Vec3 direction, double blocks) {
        // only out of what is about to burst does somebody run who has been told to wait
        Vec3 post = blocks >= Stride.DASH ? null : ((Companion) this.mob).stride.post();
        if (post != null) {
            Vec3 off = this.mob.position().subtract(post).horizontal();
            if (off.lengthSqr() > 3.6 && off.dot(direction) > 0) direction = off.scale(-1);
        }
        this.step = direction;
        this.fast = blocks;
    }

    @Override
    public void tick() {
        if (this.step == null) {
            // the game forgets only what went ahead: the last step to a side would carry them on for seconds
            this.mob.setXxa(0);
            super.tick();
            return;
        }
        Vec3 d = this.step.horizontal();
        this.step = null;
        this.operation = Operation.WAIT;
        if (d.lengthSqr() < 1.0E-6) {
            this.mob.setZza(0);
            this.mob.setXxa(0);
            return;
        }
        d = d.normalize();
        float s = (float) push(this.fast), sin = Mth.sin(this.mob.getYRot() * Mth.DEG_TO_RAD), cos = Mth.cos(this.mob.getYRot() * Mth.DEG_TO_RAD);
        this.mob.setSpeed(s);
        // from the world to what is ahead and to the left of the body
        this.mob.setZza((float) (-sin * d.x + cos * d.z) * s);
        this.mob.setXxa((float) (cos * d.x + sin * d.z) * s);
    }
}
