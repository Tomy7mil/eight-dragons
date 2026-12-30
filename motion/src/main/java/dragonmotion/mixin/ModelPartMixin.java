package dragonmotion.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragonmotion.client.Bend;
import dragonmotion.client.Figure;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ModelPart.class)
public abstract class ModelPartMixin implements Bend.Bendable {
    @Shadow
    @Final
    private List<ModelPart.Cube> cubes;
    @Unique
    private @Nullable Figure dragonMotion$figure;
    @Unique
    private int dragonMotion$limb;
    @Unique
    private boolean dragonMotion$slim;
    @Unique
    private float dragonMotion$angle, dragonMotion$at, dragonMotion$longer = 1;

    @Override
    public void dragonMotion$bend(float angle, float at, float longer) {
        this.dragonMotion$angle = angle;
        this.dragonMotion$at = at;
        this.dragonMotion$longer = longer;
    }

    @Override
    public float dragonMotion$angle() {
        return this.dragonMotion$angle;
    }

    @Override
    public float dragonMotion$at() {
        return this.dragonMotion$at;
    }

    @Override
    public float dragonMotion$longer() {
        return this.dragonMotion$longer;
    }

    @Override
    public void dragonMotion$shape(@Nullable Figure figure, int limb, boolean slim) {
        this.dragonMotion$figure = figure;
        this.dragonMotion$limb = limb;
        this.dragonMotion$slim = slim;
    }

    @Override
    public @Nullable Figure dragonMotion$figure() {
        return this.dragonMotion$figure;
    }

    @Override
    public int dragonMotion$limb() {
        return this.dragonMotion$limb;
    }

    @Override
    public boolean dragonMotion$slim() {
        return this.dragonMotion$slim;
    }

    // every model is reset before it is posed again
    @Inject(method = "loadPose", at = @At("TAIL"))
    private void dragonMotion$straighten(PartPose pose, CallbackInfo ci) {
        this.dragonMotion$angle = 0;
        this.dragonMotion$longer = 1;
        this.dragonMotion$figure = null;
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart;translateAndRotate(Lcom/mojang/blaze3d/vertex/PoseStack;)V", shift = At.Shift.AFTER))
    private void dragonMotion$begin(PoseStack stack, VertexConsumer buffer, int light, int overlay, int color, CallbackInfo ci) {
        if (this.dragonMotion$angle != 0 || this.dragonMotion$longer != 1 || this.dragonMotion$figure != null) Bend.begin((ModelPart) (Object) this, stack.last());
    }

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void dragonMotion$end(PoseStack stack, VertexConsumer buffer, int light, int overlay, int color, CallbackInfo ci) {
        if (this.dragonMotion$angle != 0 || this.dragonMotion$longer != 1 || this.dragonMotion$figure != null) Bend.end((ModelPart) (Object) this);
    }

    @Inject(method = "compile", at = @At("HEAD"), cancellable = true)
    private void dragonMotion$draw(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color, CallbackInfo ci) {
        if (!Bend.active()) return;
        Bend.draw(this.cubes, pose, buffer, light, overlay, color);
        ci.cancel();
    }
}
