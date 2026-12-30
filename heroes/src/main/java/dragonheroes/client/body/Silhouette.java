package dragonheroes.client.body;

import dragonmotion.client.Figure;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.neoforged.fml.ModList;

/** The figure that players choose for the body under their skin: as it is, slight, curved, broad or stout. It needs the joints of Dragon Motion. */
public final class Silhouette {
    private static final boolean MOTION = ModList.get().isLoaded("dragon_motion");

    private Silhouette() {
    }

    public static boolean possible() {
        return MOTION;
    }

    static void put(AvatarRenderState state, int figure) {
        if (MOTION) Shapes.put(state, figure);
    }

    /** Apart, so that it is only loaded with that mod. */
    private static final class Shapes {
        private static final Figure[] ALL = {null, new Figure(0.75F, 0.55F, 0.15F, 0, 0, 0, 0, 0), new Figure(1.05F, 0.6F, 0.5F, 0, 0, 0, 0, 0.1F), new Figure(0, 0.25F, 0, 0.6F, 0, 0.4F, 0.4F, 0.1F), new Figure(0, -0.3F, 0.35F, 0.3F, 1.05F, 0.1F, 0.3F, 0.3F)};

        static void put(AvatarRenderState state, int figure) {
            state.setRenderData(Figure.KEY, ALL[figure]);
        }
    }
}
