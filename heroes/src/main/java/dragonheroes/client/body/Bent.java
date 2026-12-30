package dragonheroes.client.body;

import dragonmotion.client.Bend;
import net.minecraft.client.model.geom.ModelPart;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;

/** The elbow, knee or waist that Dragon Motion gives to a limb. @param at pixels from the start of the limb */
record Bent(float angle, float at) {
    private static final boolean MOTION = ModList.get().isLoaded("dragon_motion");

    @Nullable
    static Bent of(ModelPart limb) {
        return MOTION ? Motion.of(limb) : null;
    }

    /** Apart, so that it is only loaded with that mod. */
    private static final class Motion {
        @Nullable
        static Bent of(ModelPart limb) {
            Bend.Bendable part = (Bend.Bendable) (Object) limb;
            return part.dragonMotion$angle() == 0 ? null : new Bent(part.dragonMotion$angle(), part.dragonMotion$at());
        }
    }
}
