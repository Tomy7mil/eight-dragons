package com.iafenvoy.iceandfire.render.entity;

import com.iafenvoy.iceandfire.entity.LightningDragonEntity;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.iafenvoy.iceandfire.particle.breath.BreathStreams;
import com.iafenvoy.iceandfire.render.dragon.LivingDragon;
import com.iafenvoy.iceandfire.render.misc.Shine;
import com.iafenvoy.iceandfire.render.misc.StormArcs;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

public class LightningDragonEntityRenderer extends DragonBaseEntityRenderer<LightningDragonEntity> {
    private final Map<LightningDragonEntity, StormArcs> storms = new WeakHashMap<>();

    public LightningDragonEntityRenderer(EntityRendererProvider.Context context, TabulaModel<LightningDragonEntity> modelSupplier) {
        super(context, modelSupplier);
    }

    public LightningDragonEntityRenderer(EntityRendererProvider.Context context, Supplier<TabulaModel<LightningDragonEntity>> modelSupplier) {
        super(context, modelSupplier);
    }

    @Override
    public boolean shouldRender(@NotNull LightningDragonEntity livingEntityIn, @NotNull Frustum camera, double camX, double camY, double camZ, float partialTicks) {
        if (super.shouldRender(livingEntityIn, camera, camX, camY, camZ, partialTicks)) return true;
        else {
            if (livingEntityIn.hasLightningTarget()) {
                Vec3 head = livingEntityIn.getHeadPosition();
                Vec3 target = new Vec3(livingEntityIn.getLightningTargetX(), livingEntityIn.getLightningTargetY(), livingEntityIn.getLightningTargetZ());
                return camera.isVisible(new AABB(head.x, head.y, head.z, target.x, target.y, target.z));
            }
            return false;
        }
    }

    @Override
    public void submit(LegacyEntityRenderState<LightningDragonEntity> state, @NotNull PoseStack stack, @NotNull SubmitNodeCollector collector, @NotNull CameraRenderState camera) {
        super.submit(state, stack, collector, camera);
        LightningDragonEntity dragon = state.entity;
        if (dragon.isModelDead()) return;
        LivingDragon living = LivingDragon.of(dragon);
        StormArcs arcs = this.storms.computeIfAbsent(dragon, d -> new StormArcs());
        if (arcs.advance(dragon.tickCount)) this.storm(dragon, living, arcs);
        float gather = living.motion.gathers();
        if (arcs.isEmpty() && gather <= 0) return;
        // everything is measured from where the dragon stands on the screen
        Vec3 here = new Vec3(state.x, state.y, state.z);
        stack.pushPose();
        stack.translate(-here.x, -here.y, -here.z);
        arcs.submit(stack, collector, camera.pos, state.partialTick);
        float size = living.size(), flicker = 0.8F + 0.2F * (float) Math.sin(state.ageInTicks * 2.3F);
        boolean strikes = dragon.hasLightningTarget() && dragon.isBreathingFire();
        if (strikes || gather > 0.3F) glow(stack, collector, living, living.mouth(), camera.pos, size * (strikes ? 0.75F : 0.5F * gather), flicker);
        if (strikes) glow(stack, collector, living, target(dragon), camera.pos, 1.2F + size * 0.75F, flicker);
        stack.popPose();
    }

    private static void glow(PoseStack stack, SubmitNodeCollector collector, LivingDragon living, Vec3 at, Vec3 eye, float radius, float light) {
        collector.submitCustomGeometry(stack, RenderTypes.lightning(), (pose, buffer) -> {
            BreathStreams.glow(pose, buffer, living, at, eye, radius, 0.45F, 0.35F, 1, 0.55F * light);
            Shine.ball(pose, buffer, at, eye, radius * 0.4F, 0.8F, 0.85F, 1, 0.9F * light);
        });
    }

    private static Vec3 target(LightningDragonEntity dragon) {
        return new Vec3(dragon.getLightningTargetX(), dragon.getLightningTargetY(), dragon.getLightningTargetZ());
    }

    private void storm(LightningDragonEntity dragon, LivingDragon living, StormArcs arcs) {
        float size = living.size(), width = 0.045F + 0.03F * size;
        Vec3 mouth = living.mouth();
        // while it draws breath the light already jumps around its head
        float charge = living.motion.gathers();
        if (charge > 0.35F) for (int i = 0; i < 2; i++)
            arcs.around(mouth.subtract(living.ahead().scale(size * 0.3)), size * (0.3 + 0.25 * charge), width * 0.35F * charge, 3);
        if (!dragon.hasLightningTarget() || !dragon.isBreathingFire()) return;
        Vec3 target = target(dragon);
        arcs.strike(mouth, target, width, 5, 3);
        arcs.strike(mouth, target.add(dragon.getRandom().nextGaussian() * 1.4, dragon.getRandom().nextGaussian() * 0.7, dragon.getRandom().nextGaussian() * 1.4), width * 0.45F, 7, 2);
        arcs.creep(target, 1.5 + size * 0.7, width * 0.4F, 6);
        BreathStreams.strike(target, size);
    }
}
