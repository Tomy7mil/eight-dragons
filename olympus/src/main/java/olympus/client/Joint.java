package olympus.client;

import dragonmotion.client.Bend;
import dragonmotion.client.Figure;
import net.minecraft.client.model.geom.ModelPart;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;

/** The knee, elbow or waist that Dragon Motion gives to a limb, and the shape of the body under it: what is worn there goes with them. */
interface Joint {
    boolean MOTION = ModList.get().isLoaded("dragon_motion");

    /** Bends another part, which stands where the limb stands, in the same way. */
    void give(ModelPart part);

    /** How the limb is bent now, or null if it is as straight as it always was. */
    @Nullable
    static Joint of(ModelPart limb) {
        return MOTION ? Motion.of(limb) : null;
    }

    /** Apart, so that it is only loaded with that mod. */
    final class Motion {
        private Motion() {
        }

        @Nullable
        static Joint of(ModelPart limb) {
            Bend.Bendable now = (Bend.Bendable) (Object) limb;
            // the limb itself is posed anew for the next player before this is drawn
            float angle = now.dragonMotion$angle(), at = now.dragonMotion$at(), longer = now.dragonMotion$longer();
            Figure figure = now.dragonMotion$figure();
            int which = now.dragonMotion$limb();
            boolean slim = now.dragonMotion$slim();
            if (angle == 0 && longer == 1 && figure == null) return null;
            return part -> {
                Bend.set(part, angle, at, longer);
                Bend.shape(part, figure, which, slim);
            };
        }
    }
}
