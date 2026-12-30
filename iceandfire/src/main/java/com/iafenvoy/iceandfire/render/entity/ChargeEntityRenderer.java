package com.iafenvoy.iceandfire.render.entity;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.particle.breath.BreathStreams;
import com.iafenvoy.iceandfire.render.misc.Shine;
import com.iafenvoy.iceandfire.render.misc.StormArcs;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

import java.util.Map;
import java.util.WeakHashMap;

/** The ball that a dragon spits: molten rock in flames, a block of ice in mist, or a knot of lightning. */
public class ChargeEntityRenderer<T extends Fireball> extends EntityRenderer<T, LegacyEntityRenderState<T>> {
    private final BreathStreams.Kind kind;
    private final Identifier heart, shell;
    private final Map<T, StormArcs> storms = new WeakHashMap<>();

    public ChargeEntityRenderer(EntityRendererProvider.Context context, BreathStreams.Kind kind) {
        super(context);
        this.kind = kind;
        String name = kind.name().toLowerCase(java.util.Locale.ROOT);
        this.heart = IceAndFire.id("textures/entity/charge/" + name + "_heart.png");
        this.shell = IceAndFire.id("textures/entity/charge/" + name + "_shell.png");
    }

    @Override
    public LegacyEntityRenderState<T> createRenderState() {
        return new LegacyEntityRenderState<>();
    }

    @Override
    public void extractRenderState(T entity, LegacyEntityRenderState<T> state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.entity = entity;
    }

    @Override
    public void submit(LegacyEntityRenderState<T> state, PoseStack stack, @NonNull SubmitNodeCollector collector, @NonNull CameraRenderState camera) {
        float age = state.ageInTicks, beat = (float) Math.sin(age * 0.7F) * 0.04F;
        stack.pushPose();
        stack.translate(0, 0.5F, 0);
        switch (this.kind) {
            case FIRE -> {
                ball(stack, collector, this.heart, 0.5F, 8, 12, age * 11, false, 0xFFFFFFFF, true);
                ball(stack, collector, this.shell, 0.64F + beat, 8, 12, -age * 17, false, 0xF0FFFFFF, true);
                ball(stack, collector, this.shell, 0.82F - beat, 8, 12, age * 13 + 70, false, 0x90FFC890, true);
            }
            case ICE -> {
                ball(stack, collector, this.heart, 0.58F, 3, 6, age * 9, true, 0xFFD8F0FF, true);
                ball(stack, collector, this.heart, 0.5F, 3, 5, -age * 7 + 40, true, 0xFFA8DCFF, true);
                ball(stack, collector, this.shell, 0.86F + beat, 8, 12, -age * 6, false, 0xA0FFFFFF, true);
            }
            case STORM -> {
                ball(stack, collector, this.heart, 0.34F + beat, 8, 12, age * 23, false, 0xFFFFFFFF, true);
                ball(stack, collector, this.shell, 0.52F - beat, 8, 12, -age * 31, false, 0xE0FFFFFF, true);
                ball(stack, collector, this.shell, 0.76F + beat, 8, 12, age * 19 + 50, false, 0x80C8C0FF, true);
            }
        }
        stack.popPose();
        Vec3 heart = new Vec3(0, 0.5, 0), eye = camera.pos.subtract(state.x, state.y, state.z);
        float shine = 0.85F + beat * 3;
        collector.submitCustomGeometry(stack, RenderTypes.lightning(), (pose, buffer) -> {
            switch (this.kind) {
                case FIRE -> Shine.ball(pose, buffer, heart, eye, 2.6F, 1, 0.42F, 0.08F, 0.7F * shine);
                case ICE -> Shine.ball(pose, buffer, heart, eye, 2.2F, 0.25F, 0.66F, 1, 0.55F * shine);
                case STORM -> Shine.ball(pose, buffer, heart, eye, 2.6F, 0.45F, 0.35F, 1, 0.7F * shine);
            }
        });
        if (this.kind == BreathStreams.Kind.STORM) {
            StormArcs arcs = this.storms.computeIfAbsent(state.entity, e -> new StormArcs());
            Vec3 here = new Vec3(state.x, state.y, state.z), middle = here.add(0, 0.5, 0);
            if (arcs.advance(state.entity.tickCount)) {
                for (int i = 0; i < 3; i++) arcs.around(middle, 0.85, 0.03F, 3);
                Vec3 back = state.entity.getDeltaMovement().scale(-1.6);
                arcs.strike(middle, middle.add(back), 0.03F, 4, 1);
                for (int i = 0; i < 3; i++) BreathStreams.trail(this.kind, middle.add(back.scale(i * 0.2)), 3);
            }
            stack.pushPose();
            stack.translate(-here.x, -here.y, -here.z);
            arcs.submit(stack, collector, camera.pos, state.partialTick);
            stack.popPose();
        }
        super.submit(state, stack, collector, camera);
    }

    /** Rings from pole to pole; with facets every piece has one light, like cut ice. */
    private static void ball(PoseStack stack, SubmitNodeCollector collector, Identifier texture, float radius, int rings, int sides, float turn, boolean facets, int color, boolean shines) {
        stack.pushPose();
        stack.rotate(Axis.YP.rotationDegrees(turn));
        stack.rotate(Axis.XP.rotationDegrees(turn * 0.6F));
        collector.submitCustomGeometry(stack, shines ? RenderTypes.entityTranslucentEmissive(texture) : RenderTypes.entityTranslucentCull(texture), (pose, buffer) -> {
            for (int ring = 0; ring < rings; ring++)
                for (int side = 0; side < sides; side++) {
                    float r = ring + 0.5F, s = side + 0.5F;
                    corner(buffer, pose, radius, ring, side, rings, sides, facets ? r : ring, facets ? s : side, color);
                    corner(buffer, pose, radius, ring + 1, side, rings, sides, facets ? r : ring + 1, facets ? s : side, color);
                    corner(buffer, pose, radius, ring + 1, side + 1, rings, sides, facets ? r : ring + 1, facets ? s : side + 1, color);
                    corner(buffer, pose, radius, ring, side + 1, rings, sides, facets ? r : ring, facets ? s : side + 1, color);
                }
        });
        stack.popPose();
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float radius, int ring, int side, int rings, int sides, float lightRing, float lightSide, int color) {
        double up = Math.PI * ring / rings, around = Math.PI * 2 * side / sides, up2 = Math.PI * lightRing / rings, around2 = Math.PI * 2 * lightSide / sides;
        buffer.addVertex(pose, (float) (Math.sin(up) * Math.cos(around)) * radius, (float) Math.cos(up) * radius, (float) (Math.sin(up) * Math.sin(around)) * radius)
                .setColor(color).setUv(2F * side / sides, (float) ring / rings).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0)
                .setNormal(pose, (float) (Math.sin(up2) * Math.cos(around2)), (float) Math.cos(up2), (float) (Math.sin(up2) * Math.sin(around2)));
    }
}
