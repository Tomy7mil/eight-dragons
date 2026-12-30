package dragonelements.client;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.render.entity.DragonBaseEntityRenderer;
import com.iafenvoy.iceandfire.render.entity.LegacyEntityFeature;
import com.iafenvoy.iceandfire.render.entity.LegacyEntityRenderState;
import com.iafenvoy.iceandfire.render.entity.LegacyMobRenderer.ModelPose;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.mojang.blaze3d.vertex.PoseStack;
import dragonelements.arcane.ArcaneDragonEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.function.Supplier;

/** The arcane dragon: runes that light up while it uses magic, the beam of its breath and the circles of its ward. */
public final class ArcaneDragonRenderer extends DragonBaseEntityRenderer<FireDragonEntity> {
    public ArcaneDragonRenderer(EntityRendererProvider.Context context, Supplier<TabulaModel<FireDragonEntity>> model) {
        super(context, model);
    }

    @Override
    protected void onModelAvailable() {
        super.onModelAvailable();
        this.addLayer(new Runes(this.getLegacyModel()));
    }

    @Override
    public boolean shouldRender(FireDragonEntity dragon, Frustum culler, double x, double y, double z, float partial) {
        return super.shouldRender(dragon, culler, x, y, z, partial) || dragon instanceof ArcaneDragonEntity arcane && arcane.beamEnd(partial) instanceof Vec3 end && culler.isVisible(new AABB(dragon.getHeadPosition(), end));
    }

    @Override
    public void submit(LegacyEntityRenderState<FireDragonEntity> state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poses, collector, camera);
        if (!(state.entity instanceof ArcaneDragonEntity dragon)) return;
        Vec3 origin = new Vec3(state.x, state.y, state.z), eye = camera.pos.subtract(origin);
        String color = dragon.getDragonColor().getName();
        float time = state.ageInTicks, size = 0.35F + 0.17F * dragon.getDragonStage();
        if (dragon.beamEnd(state.partialTick) instanceof Vec3 end) this.beam(poses, collector, color, eye, dragon.getMouthPosition().subtract(origin), end.subtract(origin), size * dragon.beamPower(), time);
        if (dragon.ward() > 0 && !dragon.isModelDead()) {
            float in = Math.min(1, Math.min((ArcaneDragonEntity.WARD_TIME - dragon.ward() + state.partialTick) / 12F, dragon.ward() / 12F));
            double wide = dragon.getBbWidth() * 0.9 + 1.2, high = dragon.getBbHeight();
            collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(Light.texture("arcane_circle_" + color)), (pose, buffer) -> {
                Light.disc(buffer, pose, eye, new Vec3(0, 0.08, 0), Light.UP, wide * 1.3 * in, time * 0.03, Light.white(0.85F * in));
                Light.disc(buffer, pose, eye, new Vec3(0, high * (0.55 + 0.25 * Math.sin(time * 0.06)), 0), new Vec3(Math.sin(time * 0.03) * 0.3, 1, Math.cos(time * 0.03) * 0.3), wide * in, -time * 0.05, Light.white(0.6F * in));
                Light.disc(buffer, pose, eye, new Vec3(0, high * (0.5 - 0.25 * Math.sin(time * 0.06)), 0), new Vec3(Math.cos(time * 0.04) * 0.4, 1, Math.sin(time * 0.04) * 0.4), wide * 1.1 * in, time * 0.04, Light.white(0.6F * in));
            });
        }
    }

    private void beam(PoseStack poses, SubmitNodeCollector collector, String color, Vec3 eye, Vec3 mouth, Vec3 end, float size, float time) {
        Vec3 way = end.subtract(mouth);
        double length = way.length();
        if (length < 0.3) return;
        Vec3 to = way.scale(1 / length);
        double throb = 1 + 0.09 * Math.sin(time * 1.7);
        // it starts a bit in front of the mouth, so that it does not come out of the neck when the head turns
        Vec3 from = mouth.add(to.scale(Math.min(length * 0.3, size * 0.6)));
        float run = time * 0.35F, along = (float) (length / (size * 5));
        int deep = tint(color);
        // white light on a bright day is seen by nobody, and least of all with a shader pack: the beam is deep in colour, and only its heart is white
        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(Light.texture("arcane_beam_" + color)), (pose, buffer) -> {
            Light.ribbon(buffer, pose, eye, from, end, size * 1.9 * throb, size * 2.6 * throb, run * 0.6F, run * 0.6F + along * 0.55F, Light.shade(deep, 0.45F, 0.6F));
            Light.ribbon(buffer, pose, eye, from, end, size * 1.05 * throb, size * 1.5 * throb, -run, along - run, Light.shade(deep, 1, 1));
            Light.ribbon(buffer, pose, eye, from, end, size * 0.34 * throb, size * 0.48 * throb, -run * 1.6F, along * 1.4F - run * 1.6F, Light.white(1));
        });
        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(Light.texture("arcane_circle_" + color)), (pose, buffer) -> {
            Light.disc(buffer, pose, eye, from, to, size * 1.5, time * 0.09, Light.shade(deep, 1, 0.95F));
            Light.disc(buffer, pose, eye, from.add(to.scale(size * 0.9)), to, size * 1, -time * 0.14, Light.white(0.85F));
            // circles that run along it and grow: whoever rides sees them around the head that hides the beam
            double gap = size * 7;
            for (double at = time * 1.1 % gap; at < length; at += gap) {
                double way1 = at / length, edge = Math.min(1, Math.min(at / gap, (length - at) / gap) * 2);
                Light.disc(buffer, pose, eye, from.add(to.scale(at)), to, size * (1.7 + 2.3 * way1), time * 0.12 + at, Light.shade(deep, 1, (float) (0.9 * edge)));
            }
        });
        collector.submitCustomGeometry(poses, RenderTypes.entityTranslucentEmissive(Light.texture("arcane_glow_" + color)), (pose, buffer) -> {
            Light.disc(buffer, pose, eye, end, eye.subtract(end), size * 3.6 * throb, time * 0.2, Light.shade(deep, 1, 0.95F));
            Light.disc(buffer, pose, eye, end, eye.subtract(end), size * 1.7 * throb, -time * 0.2, Light.white(0.95F));
            // softer near the eye: whoever rides it has to see where the beam goes
            Light.disc(buffer, pose, eye, from, eye.subtract(from), size * 1.5 * throb, -time * 0.2, Light.shade(deep, 1, (float) Math.min(0.7, eye.distanceTo(from) * 0.10)));
        });
    }

    /** the full colour of the light of each kind */
    private static int tint(String color) {
        return switch (color) {
            case "nebula" -> 0xFF5C8E;
            case "astral" -> 0x18CDEB;
            case "starlight" -> 0x7D66FF;
            default -> 0xAA3CFF;
        };
    }

    private static final class Runes implements LegacyEntityFeature<FireDragonEntity> {
        private final TabulaModel<FireDragonEntity> model;

        private Runes(TabulaModel<FireDragonEntity> model) {
            this.model = model;
        }

        @Override
        public void submit(FireDragonEntity owner, float partial, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera, int light, int outline) {
            if (!(owner instanceof ArcaneDragonEntity dragon) || dragon.isModelDead() || dragon.runes(partial) < 0.02F) return;
            float shine = dragon.runes(partial);
            shine *= 0.82F + 0.18F * (float) Math.sin((dragon.tickCount + partial) * 0.35F);
            Identifier texture = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, String.format(Locale.ROOT, "textures/entity/arcanedragon/%s_%d_runes.png", dragon.getDragonColor().getName(), dragon.getDragonStage()));
            int color = ARGB.gray(shine);
            ModelPose.submit(collector, poses, RenderTypes.eyes(texture), this.model, (pose, buffer) -> {
                PoseStack stack = new PoseStack();
                stack.last().set(pose);
                this.model.renderToBuffer(stack, buffer, light, OverlayTexture.NO_OVERLAY, color);
            });
        }
    }
}
