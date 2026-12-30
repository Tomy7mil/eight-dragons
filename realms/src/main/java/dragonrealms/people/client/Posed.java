package dragonrealms.people.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/** Everything with the shape of a body that is drawn for a person takes the same pose: the skin, and plate, robes or scales with a model of their own. */
public final class Posed {
    private Posed() {
    }

    /** End of {@link HumanoidModel#setupAnim}. */
    public static void apply(HumanoidModel<?> model, HumanoidRenderState state) {
        if (state instanceof PersonState person) Poser.ONE.pose(model, person);
    }
}
