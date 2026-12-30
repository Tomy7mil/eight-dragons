package dragonrelics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonrelics.Relic;
import dragonrelics.Worn;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Puts the sculpt of a relic on whoever wears it, and capes on their back. Curios only asks for the slots that are set to be shown. */
final class WornRenderer implements ICurioRenderer {
    private final Relic relic;

    WornRenderer(Relic relic) {
        this.relic = relic;
    }

    /** Rings and bracelets: the first slot is for the right arm, the second for the left. */
    private boolean onOneArm() {
        return this.relic.slot.equals("ring") || this.relic.slot.equals("bracelet");
    }

    @Override
    public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(ItemStack stack, SlotContext context, PoseStack pose, SubmitNodeCollector collector, int light, S state,
                                                                                            RenderLayerParent<S, M> parent, EntityRendererProvider.Context provider, float yRot, float xRot) {
        if (state.isInvisible || !(parent.getModel() instanceof HumanoidModel<?> model) || !(state instanceof HumanoidRenderState human)) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        boolean slim = state instanceof AvatarRenderState avatar && avatar.skin.model() == PlayerModelType.SLIM, left = this.onOneArm() && context.index() % 2 == 1;
        for (Sculpt.Part part : Sculpt.of(this.relic.id)) {
            Sculpt.Bone bone = left && part.bone() == Sculpt.Bone.RIGHT_ARM ? Sculpt.Bone.LEFT_ARM : part.bone();
            ModelPart limb = bone(model, bone);
            if (!shows(human, limb, bone)) continue;
            pose.pushPose();
            limb.translateAndRotate(pose);
            Snug snug = this.snug(part.bone(), bone, human, context.entity(), slim, provider);
            submit(part, bone, left, snug, Joint.of(limb, snug.sleeve(slim)), pose, collector, light, overlay, state.ageInTicks);
            pose.popPose();
        }
        if (this.relic.slot.equals("back") && shows(human, model.body, Sculpt.Bone.BODY) && !human.chestEquipment.has(DataComponents.GLIDER)) {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            Cape.of(context.entity(), human).submit(this.relic, pose, collector, light, overlay, isArmor(human.chestEquipment), state.ageInTicks - Mth.floor(state.ageInTicks));
            pose.popPose();
        }
    }

    private static boolean isArmor(ItemStack stack) {
        return stack.has(DataComponents.EQUIPPABLE) && !stack.has(DataComponents.GLIDER);
    }

    /** Limbs may be hidden by their model or by the state, as in the view of the first person of Dragon Motion. */
    private static boolean shows(HumanoidRenderState state, ModelPart limb, Sculpt.Bone bone) {
        var set = state.getModelPartVisibility();
        String name = bone.name().toLowerCase(java.util.Locale.ROOT);
        return set != null && set.containsKey(name) ? set.getBoolean(name) : limb.visible;
    }

    static ModelPart bone(HumanoidModel<?> model, Sculpt.Bone bone) {
        return switch (bone) {
            case HEAD -> model.head;
            case BODY -> model.body;
            case RIGHT_ARM -> model.rightArm;
            case LEFT_ARM -> model.leftArm;
            case RIGHT_LEG -> model.rightLeg;
            case LEFT_LEG -> model.leftLeg;
        };
    }

    /**
     * How this relic lies on a limb with what is worn there.
     *
     * @param carved the bone it was carved for, that of the right arm for whatever may be on either
     * @param state  null in first person, where no armour is drawn
     */
    private Snug snug(Sculpt.Bone carved, Sculpt.Bone bone, @Nullable HumanoidRenderState state, @Nullable LivingEntity player, boolean slim, EntityRendererProvider.@Nullable Context provider) {
        boolean arm = Snug.middle(bone) != 0;
        float[] reach = Sculpt.reach(this.relic.id, carved);
        if (reach == null) return Snug.on(bone, Under.Size.NOTHING, false, slim, 1, 1);
        if (this.relic.slot.equals("hands")) {
            // a cuff goes into the sleeve; only armour that covers the hand itself is under a glove
            Under.Size armour = armour(bone, state, 7, 10, provider);
            return Snug.on(bone, armour, armour.x() > 0, slim, GLOVE, GLOVE);
        }
        Under.Size armour = bone == Sculpt.Bone.HEAD ? armour(bone, state, Math.clamp(reach[0], -8, -3), Math.clamp(reach[1], -6, 0), provider) : armour(bone, state, reach[0], reach[1], provider), under = armour;
        if (arm && player != null) {
            Relic glove = glove(player);
            // above a sleeve one does not see the glove: it is in it
            if (glove != null && armour.x() == 0) under = Snug.on(bone, Under.Size.NOTHING, false, slim, GLOVE, GLOVE).outside(Sculpt.size(glove.id, reach[0], reach[1]));
        }
        Snug snug = Snug.on(bone, under, armour.x() > 0, slim, arm ? 0.75F : 1, arm ? 0.55F : 0.7F);
        // a bracelet, and no half of a suit of armour
        return this.relic.slot.equals("bracelet") ? snug.low(reach[1], 0.7F) : snug;
    }

    /** gloves are of leather, not of planks */
    private static final float GLOVE = 0.5F;

    private static Under.Size armour(Sculpt.Bone bone, @Nullable HumanoidRenderState state, float from, float to, EntityRendererProvider.@Nullable Context provider) {
        if (state == null || provider == null) return Under.Size.NOTHING;
        return switch (bone) {
            case HEAD -> Under.of(state.headEquipment, EquipmentSlot.HEAD, bone, from, to, provider);
            case RIGHT_ARM, LEFT_ARM -> Under.of(state.chestEquipment, EquipmentSlot.CHEST, bone, from, to, provider);
            case BODY -> Under.of(state.chestEquipment, EquipmentSlot.CHEST, bone, from, to, provider).max(Under.of(state.legsEquipment, EquipmentSlot.LEGS, bone, from, to, provider));
            case RIGHT_LEG, LEFT_LEG -> Under.of(state.feetEquipment, EquipmentSlot.FEET, bone, from, to, provider).max(Under.of(state.legsEquipment, EquipmentSlot.LEGS, bone, from, to, provider));
        };
    }

    private static void submit(Sculpt.Part part, Sculpt.Bone bone, boolean mirror, Snug snug, @Nullable Joint joint, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, float age) {
        Matrix4f limb = joint == null ? null : new Matrix4f(pose.last().pose());
        boolean still = part.motion() == Sculpt.Motion.NONE;
        if (!still) {
            // what turns or hovers keeps its shape and only goes where its place has gone
            Vector3f from = new Vector3f(part.pivot());
            if (mirror) from.x = -from.x;
            Vector3f to = new Vector3f(from);
            snug.lay(to);
            pose.translate(to.x - from.x, to.y - from.y, to.z - from.z);
        }
        var pivot = part.pivot();
        if (part.motion() != Sculpt.Motion.NONE) {
            pose.translate(pivot.x, pivot.y, pivot.z);
            switch (part.motion()) {
                case BOB -> pose.translate(0, Mth.sin(age * 0.11F) * 0.03F, 0);
                case SPIN -> pose.rotate(Axis.YP.rotation(age * 0.05F));
                default -> pose.rotate(Axis.YP.rotation((bone == Sculpt.Bone.LEFT_LEG || bone == Sculpt.Bone.LEFT_ARM ? 1 : -1) * (0.25F + Mth.sin(age * 0.45F) * 0.25F)));
            }
            pose.translate(-pivot.x, -pivot.y, -pivot.z);
        }
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(Sculpt.WHITE), (p, buffer) -> Sculpt.draw(p, buffer, part.quads(), mirror, still ? snug : null, joint, limb, light, overlay));
    }

    /** The gloves that one sees on somebody. */
    @Nullable
    private static Relic glove(LivingEntity player) {
        Worn worn = Worn.of(player);
        for (Relic relic : worn.relics()) if (relic.slot.equals("hands") && worn.shows(relic)) return relic;
        return null;
    }

    @Override
    public void renderFirstPersonHand(ItemStack stack, SlotContext context, HumanoidArm arm, PoseStack pose, SubmitNodeCollector collector, AvatarRenderState state, AbstractClientPlayer player, int light) {
        boolean left = arm == HumanoidArm.LEFT;
        if (this.onOneArm() && context.index() % 2 == 1 != left) return;
        for (Sculpt.Part part : Sculpt.of(this.relic.id)) {
            if (this.onOneArm() ? part.bone() != Sculpt.Bone.RIGHT_ARM : part.bone() != (left ? Sculpt.Bone.LEFT_ARM : Sculpt.Bone.RIGHT_ARM)) continue;
            pose.pushPose();
            // where the game puts the arm of the first person
            pose.translate((left ? 5 : -5) / 16F, 2 / 16F, 0);
            pose.rotate(Axis.ZP.rotation(left ? -0.1F : 0.1F));
            Sculpt.Bone bone = left ? Sculpt.Bone.LEFT_ARM : Sculpt.Bone.RIGHT_ARM;
            submit(part, bone, left && this.onOneArm(), this.snug(part.bone(), bone, null, player, player.getSkin().model() == PlayerModelType.SLIM, null), null, pose, collector, light, OverlayTexture.NO_OVERLAY, player.tickCount);
            pose.popPose();
        }
    }
}
