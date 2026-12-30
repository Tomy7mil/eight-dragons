package dragonlegends.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AllayRenderState;
import net.minecraft.client.renderer.entity.state.CopperGolemRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.GhastRenderState;
import net.minecraft.client.renderer.entity.state.GuardianRenderState;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.client.renderer.entity.state.HoglinRenderState;
import net.minecraft.client.renderer.entity.state.IllagerRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PiglinRenderState;
import net.minecraft.client.renderer.entity.state.RavagerRenderState;
import net.minecraft.client.renderer.entity.state.SnowGolemRenderState;
import net.minecraft.client.renderer.entity.state.VexRenderState;
import net.minecraft.util.Mth;

/**
 * What lives in the new bodies of {@link RemadeNether} apart from what the game itself moves. It is called when the game has set the pose of a body of ours, and only for those;
 * every joint starts from its place at rest, so that nothing adds up from picture to picture.
 */
public final class NetherLife {
    private NetherLife() {
    }

    public static void live(ModelPart root, Object of) {
        if (!(of instanceof EntityRenderState state)) return;
        float age = state.ageInTicks;
        switch (state) {
            case GhastRenderState ghast -> ghast(root, ghast, age);
            case HappyGhastRenderState _ -> {
                for (int i = 0; i < 9; i++) tentacle(root.getChild("body"), i, age, 0.12F);
            }
            case PiglinRenderState piglin -> jaw(root, piglin.isConverting ? 0.3F + 0.1F * Mth.sin(age * 0.9F) : 0.04F + 0.04F * Mth.sin(age * 0.09F));
            case HoglinRenderState hoglin -> jaw(root, hoglin.attackAnimationRemainingTicks > 0 ? 0.42F : 0.05F + 0.05F * Mth.sin(age * 0.12F));
            case IllagerRenderState illager -> clothes(root, illager);
            case RavagerRenderState _ -> sway(child(root, "body", "trunk", "tail"), 0.05F * Mth.sin(age * 0.05F), 0, 0.22F * Mth.sin(age * 0.07F));
            case VexRenderState vex -> {
                jaw(inner(root), vex.isCharging ? 0.5F + 0.12F * Mth.sin(age * 1.3F) : 0.05F + 0.1F * Math.max(0, Mth.sin(age * 0.21F)));
                tail(child(inner(root), "body", "rag0"), "rag", age * 0.22F, 0.13F);
            }
            case AllayRenderState _ -> {
                for (int i = 0; i < 4; i++) {
                    ModelPart tail = child(inner(root), "body", "tail" + i);
                    sway(tail, 0.14F * Mth.sin(age * 0.13F + i), 0, 0.05F * Mth.sin(age * 0.17F + 2 * i));
                    if (tail != null) sway(at(tail, "tail" + i + "b"), 0.2F * Mth.sin(age * 0.13F + i - 0.9F), 0, 0);
                }
            }
            case GuardianRenderState guardian -> jaw(root, guardian.attackTargetPosition != null ? 0.42F + 0.05F * Mth.sin(age * 1.1F) : 0.06F + 0.06F * Mth.sin(age * 0.08F));
            case SnowGolemRenderState snow -> {
                // under a pumpkin there is no room for a carrot
                ModelPart nose = child(root, "head", "nose");
                if (nose != null) nose.visible = snow.headBlock.isEmpty();
                sway(child(root, "upper_body", "scarf"), 0.05F * Mth.sin(age * 0.11F) - 0.5F * Math.min(0.6F, snow.walkAnimationSpeed), 0, 0.05F * Mth.sin(age * 0.07F));
            }
            // it never stops, but it hurries when its owner does
            case CopperGolemRenderState copper -> sway(child(root, "body", "key"), 0, 0, age * 0.035F + copper.walkAnimationPos * 0.3F);
            case LivingEntityRenderState living -> {
                if (root.hasChild("part11") && root.hasChild("core")) blaze(root, living, age);
            }
            default -> {
            }
        }
    }

    private static void blaze(ModelPart root, LivingEntityRenderState state, float age) {
        // its spears look outwards, those above and below lean out and those in the middle lean in
        for (int i = 0; i < 12; i++) {
            ModelPart part = root.getChild("part" + i);
            part.yRot = (float) Mth.atan2(part.x, part.z);
            sway(at(part, "spear" + i), (i < 4 ? -0.21F : i < 8 ? 0.17F : -0.24F) + 0.05F * Mth.sin(age * 0.2F + i * 1.7F), 0, 0);
        }
        ModelPart core = root.getChild("core");
        core.y = core.getInitialPose().y() + 0.4F * Mth.sin(age * 0.12F);
        core.yRot = state.yRot * Mth.DEG_TO_RAD * 0.4F;
        ModelPart ember = core;
        for (int i = 0; i < 6 && ember.hasChild("ember" + i); i++) {
            ember = ember.getChild("ember" + i);
            sway(ember, 0.05F * Mth.sin(age * 0.23F - i), 0, 0.07F * Mth.sin(age * 0.19F - i * 0.9F));
        }
        ModelPart head = root.getChild("head");
        for (int i = 0; i < 6; i++) {
            ModelPart hair = at(head, "hair" + i + "_0");
            if (hair == null) continue;
            hair.yScale = 1 + 0.16F * Mth.sin(age * 0.47F + i * 2.3F) + 0.08F * Mth.sin(age * 1.13F + i);
            ModelPart top = at(hair, "hair" + i + "_1");
            sway(top, 0.16F * Mth.sin(age * 0.39F + i * 1.9F), 0, 0.16F * Mth.sin(age * 0.31F + i * 2.7F));
        }
    }

    private static void ghast(ModelPart root, GhastRenderState state, float age) {
        for (int i = 0; i < 9; i++) tentacle(root, i, age, 0.17F);
        ModelPart body = root.getChild("body"), calm = at(body, "calm"), fury = at(body, "fury");
        if (calm == null || fury == null) return;
        calm.visible = !state.isCharging;
        fury.visible = state.isCharging;
        jawOf(fury, 0.12F + 0.1F * Mth.sin(age * 0.8F));
    }

    /** The bend runs down the arm like a wave, from joint to joint. */
    private static void tentacle(ModelPart parent, int i, float age, float much) {
        ModelPart joint = parent.getChild("tentacle" + i);
        for (int k = 1; k < 4 && joint.hasChild("tentacle" + i + "_" + k); k++) {
            joint = joint.getChild("tentacle" + i + "_" + k);
            sway(joint, much * Mth.sin(age * 0.11F - k * 0.9F + i * 1.3F), 0, much * 0.45F * Mth.sin(age * 0.07F - k * 0.7F + i * 2.1F));
        }
    }

    /** The skirts of a coat give way to the legs under them. */
    private static void clothes(ModelPart root, IllagerRenderState state) {
        ModelPart body = root.getChild("body"), right = root.getChild("right_leg"), left = root.getChild("left_leg");
        float back = Math.max(0, Math.max(right.xRot, left.xRot)) * 0.8F;
        sway(at(body, "skirt-1"), Math.min(0, right.xRot) * 0.9F, 0, 0);
        sway(at(body, "skirt1"), Math.min(0, left.xRot) * 0.9F, 0, 0);
        sway(at(body, "apron"), Math.min(0, Math.min(right.xRot, left.xRot)) * 0.9F, 0, 0);
        sway(at(body, "back"), state.isRiding ? 0.5F : back, 0, 0);
        sway(at(body, "cloak"), Math.max(back * 0.7F, 0.4F * Math.min(1, state.walkAnimationSpeed)) + 0.02F * Mth.sin(state.ageInTicks * 0.09F), 0, 0);
    }

    private static void tail(ModelPart first, String name, float phase, float much) {
        ModelPart part = first;
        for (int i = 0; part != null; i++) {
            sway(part, much * Mth.sin(phase - i * 0.9F), 0, much * 0.6F * Mth.sin(phase * 0.7F - i * 0.8F));
            part = at(part, name + (i + 1));
        }
    }

    private static void jaw(ModelPart root, float open) {
        if (root != null && root.hasChild("head")) jawOf(root.getChild("head"), open);
    }

    private static void jawOf(ModelPart head, float open) {
        sway(at(head, "jaw"), open, 0, 0);
    }

    /** turned from its place at rest; nothing happens if there is no such joint */
    private static void sway(ModelPart part, float x, float y, float z) {
        if (part == null) return;
        part.xRot = part.getInitialPose().xRot() + x;
        part.yRot = part.getInitialPose().yRot() + y;
        part.zRot = part.getInitialPose().zRot() + z;
    }

    /** some models of the game call the bone root their root, and others what it hangs from */
    private static ModelPart inner(ModelPart root) {
        return root.hasChild("root") ? root.getChild("root") : root;
    }

    private static ModelPart at(ModelPart part, String name) {
        return part != null && part.hasChild(name) ? part.getChild(name) : null;
    }

    private static ModelPart child(ModelPart part, String... names) {
        for (String s : names) part = at(part, s);
        return part;
    }
}
