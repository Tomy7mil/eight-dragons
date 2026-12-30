package com.iafenvoy.iceandfire.render.entity.feature;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.render.dragon.LivingDragon;
import com.iafenvoy.iceandfire.render.entity.LegacyEntityFeature;
import com.iafenvoy.iceandfire.render.entity.LegacyMobRenderer;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.iafenvoy.iceandfire.render.entity.LegacyMobRenderer.ModelPose;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public class DragonEyesFeatureRenderer<T extends DragonBaseEntity> implements LegacyEntityFeature<T> {
    private final TabulaModel<T> model;

    public DragonEyesFeatureRenderer(LegacyMobRenderer<T, TabulaModel<T>> renderer) {
        this.model = renderer.getLegacyModel();
    }

    @Override
    public void submit(T entity, float partialTick, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera, int light, int outlineColor) {
        float sight = LivingDragon.of(entity).sight();
        if (sight > 0.02F) {
            // and all of it is bright while a breath is drawn
            float breath = LivingDragon.of(entity).motion.brightness(partialTick), pulse = Math.max(0.65F + 0.35F * Mth.sin((entity.tickCount + partialTick) * 0.06F), breath) * sight;
            this.submit(entity.getDragonColor().getTextureProvider().getGlowTexture(entity.getDragonStage()), ARGB.gray(pulse), matrices, collector, light);
        }
        if (entity.shouldRenderEyes())
            this.submit(entity.getDragonColor().getTextureProvider().getEyesTexture(entity.getDragonStage()), ARGB.gray(sight), matrices, collector, light);
    }

    private void submit(@Nullable Identifier texture, int color, PoseStack matrices, SubmitNodeCollector collector, int light) {
        if (texture == null) return;
        ModelPose.submit(collector, matrices, RenderTypes.eyes(texture), this.model, (pose, buffer) -> {
            PoseStack modelStack = new PoseStack();
            modelStack.last().set(pose);
            this.model.renderToBuffer(modelStack, buffer, light, OverlayTexture.NO_OVERLAY, color);
        });
    }
}
