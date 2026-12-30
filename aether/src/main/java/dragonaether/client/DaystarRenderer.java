package dragonaether.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragonaether.block.DaystarBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The beam of a daystar, in the colour of what it gives. */
final class DaystarRenderer implements BlockEntityRenderer<DaystarBlockEntity, DaystarRenderer.State> {
    static final class State extends BlockEntityRenderState {
        boolean lit;
        int colour;
        float time, wide;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DaystarBlockEntity star, State state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay cracks) {
        BlockEntityRenderer.super.extractRenderState(star, state, partial, camera, cracks);
        state.lit = star.height() > 0;
        state.colour = 0xFF000000 | star.gift().colour;
        state.time = star.getLevel() == null ? 0 : Math.floorMod(star.getLevel().getGameTime(), 40) + partial;
        state.wide = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isScoping() ? 1 : Math.max(1, (float) camera.subtract(Vec3.atCenterOf(state.blockPos)).horizontalDistance() / 96);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.lit) BeaconRenderer.submitBeaconBeam(pose, collector, BeaconRenderer.BEAM_LOCATION, 1, state.time, 0, BeaconRenderer.MAX_RENDER_Y, state.colour, 0.2F * state.wide, 0.25F * state.wide);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
    }

    @Override
    public boolean shouldRender(DaystarBlockEntity star, Vec3 camera) {
        return Vec3.atCenterOf(star.getBlockPos()).multiply(1, 0, 1).closerThan(camera.multiply(1, 0, 1), this.getViewDistance());
    }
}
