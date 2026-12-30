package dragonrelics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dragonrelics.RelicItem;
import dragonrelics.altar.AltarBlockEntity;
import dragonrelics.altar.AltarMenu;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The four crystals that turn around the altar, its lights and the relic that floats over it. */
public class AltarRenderer implements BlockEntityRenderer<AltarBlockEntity, AltarRenderer.State> {
    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState relic = new ItemStackRenderState();
        boolean filled;
        float time;
        int color, level;
    }

    private final ItemModelResolver items;

    public AltarRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AltarBlockEntity altar, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(altar, state, partial, camera, breaking);
        ItemStack relic = altar.getItem(AltarMenu.RELIC);
        state.time = altar.age + partial;
        state.filled = !relic.isEmpty();
        state.color = relic.getItem() instanceof RelicItem item ? item.relic.tier.color : 0x8A6CE0;
        state.level = state.filled ? RelicItem.level(relic) : 0;
        this.items.updateForTopItem(state.relic, relic, ItemDisplayContext.FIXED, altar.getLevel(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        float time = state.time;
        for (int i = 0; i < 4; i++) {
            // they come closer and turn faster when there is something to look at
            float angle = time * (state.filled ? 0.05F : 0.02F) + i * Mth.HALF_PI, far = state.filled ? 0.46F : 0.56F;
            pose.pushPose();
            pose.translate(0.5F + Mth.cos(angle) * far, 1.2F + Mth.sin(time * 0.07F + i * 1.6F) * 0.07F, 0.5F + Mth.sin(angle) * far);
            pose.rotate(Axis.YP.rotation(-angle));
            pose.rotate(Axis.XP.rotation(0.25F));
            for (Sculpt.Part part : Sculpt.of("altar_crystal")) collector.submitCustomGeometry(pose, RenderTypes.entityCutout(Sculpt.WHITE), (p, buffer) -> Sculpt.draw(p, buffer, part.quads(), false, null, null, state.lightCoords, OverlayTexture.NO_OVERLAY));
            pose.popPose();
        }
        this.lights(state, pose, collector, camera);
        if (!state.filled) return;
        pose.pushPose();
        pose.translate(0.5F, 1.42F + Mth.sin(time * 0.08F) * 0.05F, 0.5F);
        pose.rotate(Axis.YP.rotation(time * 0.035F));
        pose.scale(0.62F, 0.62F, 0.62F);
        state.relic.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    private void lights(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        // drawn around the corner of the block: the painter only needs to know where the camera is from there
        Vec3 eye = camera.pos.subtract(Vec3.atLowerCornerOf(state.blockPos));
        var right = camera.orientation.transform(new org.joml.Vector3f(1, 0, 0));
        var up = camera.orientation.transform(new org.joml.Vector3f(0, 1, 0));
        Painter p = new Painter(eye, new Vec3(right), new Vec3(up), 0);
        Vec3 top = new Vec3(0.5, 0.95, 0.5), axis = new Vec3(0, 1, 0), relic = new Vec3(0.5, 1.42, 0.5);
        float time = state.time, breath = 0.5F + 0.5F * Mth.sin(time * 0.06F);
        p.disc(Painter.Tex.SIGIL, top, axis, 0.46F, time * 0.015F, state.color, 0.75F + 0.25F * breath);
        p.disc(Painter.Tex.GLOW, top, axis, 0.6F, 0, state.color, 0.35F + 0.2F * breath);
        if (state.filled) {
            p.disc(Painter.Tex.SIGIL, top.add(0, 0.06 + 0.03 * breath, 0), axis, 0.3F, -time * 0.03F, state.color, 0.9F);
            p.glow(relic, 0.7F + 0.08F * breath, state.color, 0.4F);
            p.beam(top, relic.add(0, 0.5, 0), 0.32F, 0.1F, state.color, 0.45F, 0);
        }
        int sparks = 4 + state.level * 3;
        for (int i = 0; i < sparks; i++) {
            float s = (time * 0.012F + i * 0.618F) % 1, angle = i * 2.4F + time * 0.03F, far = 0.42F * (1 - s * 0.6F);
            p.sprite(Painter.Tex.SPARK, new Vec3(0.5 + Mth.cos(angle) * far, 0.98 + s * 0.95, 0.5 + Mth.sin(angle) * far), 0.05F, i, state.color, (1 - s) * 0.9F);
        }
        pose.pushPose();
        pose.translate(eye.x, eye.y, eye.z);
        p.submit(pose, collector);
        pose.popPose();
    }
}
