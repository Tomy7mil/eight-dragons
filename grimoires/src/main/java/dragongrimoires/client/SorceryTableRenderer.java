package dragongrimoires.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dragongrimoires.School;
import dragongrimoires.client.Painter.Tex;
import dragongrimoires.table.SorceryTableBlock;
import dragongrimoires.table.SorceryTableBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** An open book floats over the table, inside a circle of runes that turns. */
final class SorceryTableRenderer implements BlockEntityRenderer<SorceryTableBlockEntity, SorceryTableRenderer.State> {
    static final class State extends BlockEntityRenderState {
        float age, near;
        Vec3 facing = Vec3.ZERO;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SorceryTableBlockEntity table, State state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(table, state, partial, camera, breaking);
        state.age = table.getLevel() == null ? 0 : table.getLevel().getGameTime() % 72000 + partial;
        state.near = (float) Math.clamp(1.5 - camera.distanceTo(Vec3.atCenterOf(table.getBlockPos())) / 6, 0.0, 1.0);
        state.facing = Vec3.atLowerCornerOf(table.getBlockState().getValue(SorceryTableBlock.FACING).getUnitVec3i());
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Vec3 corner = Vec3.atLowerCornerOf(state.blockPos);
        Vector3f right = camera.orientation.transform(new Vector3f(1, 0, 0)), up = camera.orientation.transform(new Vector3f(0, 1, 0));
        Painter p = new Painter(camera.pos, new Vec3(right), new Vec3(up), 0);
        float age = state.age, open = 0.35F + 0.65F * state.near;
        Vec3 middle = corner.add(0.5, 0, 0.5), top = middle.add(0, 0.84, 0), y = new Vec3(0, 1, 0);
        Fx.drawSigil(p, Tex.SIGIL_ARCANE, School.ARCANE, top, y, 0.62F, age * 0.5F, 0.55F + 0.35F * state.near);
        ClientMagic.drawOpenBook(p, middle.add(0, 1.22 + Mth.sin(age * 0.07F) * 0.05, 0), state.facing, School.ARCANE, age * 0.45F, open);
        for (int i = 0; i < 7; i++) {      // one light for every element
            double a = age * 0.03 + i * Mth.TWO_PI / 7;
            Vec3 at = middle.add(Math.cos(a) * 0.62, 1.2 + Math.sin(age * 0.06 + i * 1.7) * 0.14, Math.sin(a) * 0.62);
            School school = School.values()[i];
            p.sprite(Tex.GLOW, at, 0.13F, 0, school.color, 0.9F * open);
            p.sprite(Tex.GLOW, at, 0.05F, 0, school.core, open);
        }
        pose.pushPose();
        pose.translate(camera.pos.x - corner.x, camera.pos.y - corner.y, camera.pos.z - corner.z);
        p.submit(pose, collector);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}
