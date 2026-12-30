package dragonrealms.people.client;

import net.minecraft.client.model.HumanoidModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** Works out how somebody stands, walks and works. With Dragon Motion they have elbows, knees and its steps; without it, the simple limbs of the game. */
interface Poser {
    Poser ONE = ModList.get().isLoaded("dragon_motion") ? new MotionPoser() : new PlainPoser();

    /** Once for every drawing: looks at the entity and leaves what is needed in the state. */
    void look(LivingEntity who, PersonState state);

    void pose(HumanoidModel<?> model, PersonState state);

    /** The whole body turns, sinks and leans. The stack stands at the feet, y down, in blocks. */
    default void root(PersonState state, PoseStack stack) {
    }

    /** From the end of a straight arm to the hand of the bent one. */
    default void elbow(PersonState state, HumanoidArm arm, PoseStack stack) {
    }

    /** Puts the handle of a thing in the fist. The stack stands at the hand. @return false to hold it as the game does */
    default boolean seat(ItemStackRenderState item, ItemStack stack, boolean left, PoseStack pose) {
        return false;
    }

    /** Draws a torch or a lantern as a real thing in the hand. The stack stands in the space of the model. @return false for anything else */
    default boolean light(PersonState state, ItemStack stack, HumanoidArm arm, PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector, int light) {
        return false;
    }

    /** How much wider the trunk of this one is at a height below the neck, to each side, and how far its front stands out. Pixels. */
    default float side(PersonState state, float y) {
        return 0;
    }

    default float front(PersonState state, float x, float y) {
        return 0;
    }

    /** Radians that a limb bends at its joint. */
    default float bend(ModelPart part) {
        return 0;
    }

    /** Pixels from the start of the limb to its joint. */
    default float bendAt(ModelPart part) {
        return 6;
    }
}
