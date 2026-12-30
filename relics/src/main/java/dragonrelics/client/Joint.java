package dragonrelics.client;

import dragonmotion.client.Bend;
import dragonmotion.client.Figure;
import net.minecraft.client.model.geom.ModelPart;
import net.neoforged.fml.ModList;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * The elbow, knee or waist that Dragon Motion gives to a limb: what is worn past it turns with the far piece.
 *
 * @param shape moves a point as the body under it is shaped, or null
 */
record Joint(float angle, float at, @Nullable Consumer<Vector3f> shape) {
    private static final boolean MOTION = ModList.get().isLoaded("dragon_motion");

    /** How the limb is bent now, or null if it is straight. */
    @Nullable
    static Joint of(ModelPart limb) {
        return of(limb, false);
    }

    /** @param sleeve whether what is worn lies over a sleeve of armour on a thin arm: those are taken in for women, and it has to come along */
    @Nullable
    static Joint of(ModelPart limb, boolean sleeve) {
        return MOTION ? Motion.of(limb, sleeve) : null;
    }

    /** @param point in the space of the limb, in blocks */
    void bend(Vector3f point) {
        if (this.shape != null) this.shape.accept(point);
        if (this.angle == 0) return;
        float y = point.y - this.at;
        if (y < -1.0E-4F) return;
        // half the turn on the joint itself, so that both pieces meet
        boolean on = y < 1.0E-4F;
        point.sub(0, this.at, 0);
        if (on) point.z *= Math.min(1.22F, 1 / (float) Math.cos(this.angle / 2));
        point.rotateX(on ? this.angle / 2 : this.angle).add(0, this.at, 0);
    }

    /** Apart, so that it is only loaded with that mod. */
    private static final class Motion {
        @Nullable
        static Joint of(ModelPart limb, boolean sleeve) {
            Bend.Bendable part = (Bend.Bendable) (Object) limb;
            Figure figure = part.dragonMotion$figure();
            if (figure == null) return part.dragonMotion$angle() == 0 ? null : new Joint(part.dragonMotion$angle(), part.dragonMotion$at() / 16, null);
            int which = part.dragonMotion$limb();
            boolean slim = part.dragonMotion$slim();
            return new Joint(part.dragonMotion$angle(), part.dragonMotion$at() / 16, point -> {
                figure.move(which, slim, sleeve && slim && figure.woman(), point.mul(16));
                point.div(16);
            });
        }
    }
}
