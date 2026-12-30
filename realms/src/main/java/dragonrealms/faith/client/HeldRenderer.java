package dragonrealms.faith.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dragonrealms.faith.rig.Rig;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

/** A weapon in the hand is its whole model, not a picture: it points up from the fist, with its upper side towards the arm. */
record HeldRenderer(String name) implements NoDataSpecialModelRenderer {
    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        RigModel.State state = new RigModel.State();
        state.rig = Rig.get(this.name);
        state.lightCoords = light;
        state.outlineColor = outline;
        RigModel model = RigModel.get(this.name);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.rotateDegrees(Axis.XP, 90);
        RigRenderer.draw(state, pose, collector, model.texture, overlay, true);
        if (foil) {
            pose.scale(-1, -1, 1);
            pose.translate(0, -1.5F, 0);
            collector.order(2).submitModel(model, state, pose, RenderTypes.entitySolidGlint(model.texture), light, OverlayTexture.NO_OVERLAY, -1, null, 0);
        }
        pose.popPose();
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        for (int i = 0; i < 8; i++) output.accept(new Vector3f(i & 1, i >> 1 & 1, i >> 2));
    }

    record Unbaked(String name) implements NoDataSpecialModelRenderer.Unbaked {
        static final MapCodec<Unbaked> CODEC = Codec.STRING.fieldOf("rig").xmap(Unbaked::new, Unbaked::name);

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }

        @Override
        public HeldRenderer bake(SpecialModelRenderer.BakingContext context) {
            return new HeldRenderer(this.name);
        }
    }
}
