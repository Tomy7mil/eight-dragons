package dragonmotion.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonmotion.client.Bodies;
import dragonmotion.client.Grips;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin<S extends ArmedEntityRenderState, M extends EntityModel<S> & ArmedModel<S>> extends RenderLayer<S, M> {
    private ItemInHandLayerMixin(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    // the hand already does what the game would do with the item
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void dragonMotion$hold(S state, ItemStackRenderState item, ItemStack stack, HumanoidArm arm, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (!(state instanceof AvatarRenderState avatar) || item.isEmpty() || !Bodies.posed(avatar)) return;
        ci.cancel();
        if (Bodies.stowed(avatar, arm) || Bodies.drawLight(avatar, arm, pose, collector, light)) return;
        pose.pushPose();
        this.getParentModel().translateToHand(state, arm, pose);
        if (!Grips.seat(item, stack, arm == HumanoidArm.LEFT, Bodies.aimed(avatar, arm), pose)) {
            pose.rotateDegrees(Axis.XP, -90);
            pose.rotateDegrees(Axis.YP, 180);
            pose.translate((arm == HumanoidArm.LEFT ? -1 : 1) / 16F, 2 / 16F, -10 / 16F);
        }
        item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }
}
