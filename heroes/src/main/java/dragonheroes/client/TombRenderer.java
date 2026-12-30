package dragonheroes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonheroes.tomb.TombBlock;
import dragonheroes.tomb.TombBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Whose grave it is: the emblem of the lineage and the name, carved in front. */
public final class TombRenderer implements BlockEntityRenderer<TombBlockEntity, TombRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        String name = "", race = "";
        Direction facing = Direction.NORTH;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TombBlockEntity tomb, State state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(tomb, state, partial, camera, breaking);
        state.name = tomb.name();
        state.race = tomb.race();
        state.facing = tomb.getBlockState().getValue(TombBlock.FACING);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.rotate(Axis.YP.rotationDegrees(-state.facing.toYRot()));
        // now the front looks to the south; just before the stone
        pose.translate(0, 0, 2.05 / 16);
        if (!state.race.isEmpty()) collector.submitCustomGeometry(pose, RenderTypes.entityCutout(Ui.texture("race/" + state.race)), (p, buffer) -> {
            float r = 3.1F / 16, y = 9.4F / 16;
            float[][] corners = {{-r, y - r, 0, 1}, {r, y - r, 1, 1}, {r, y + r, 1, 0}, {-r, y + r, 0, 0}};
            for (float[] c : corners) buffer.addVertex(p, c[0], c[1], 0).setColor(-1).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(p, 0, 0, 1);
        });
        if (!state.name.isEmpty()) {
            Font font = Minecraft.getInstance().font;
            var text = Component.literal(state.name).getVisualOrderText();
            float size = Math.min(0.0105F, 0.52F / Math.max(1, font.width(text)));
            pose.translate(0, 5.2F / 16, 0.003);
            pose.scale(size, -size, size);
            collector.submitText(pose, -font.width(text) / 2F, 0, text, false, Font.DisplayMode.POLYGON_OFFSET, state.lightCoords, 0xFFE8D8A8, 0, 0);
        }
        pose.popPose();
    }
}
