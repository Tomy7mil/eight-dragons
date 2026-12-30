package dragonmotion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import dragonmotion.DragonMotion;
import dragonmotion.Settings;
import dragonmotion.anim.Ease;
import dragonmotion.anim.Move;
import dragonmotion.anim.Rig;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** What a blade leaves in the air: the strike itself is asked where the blade was a moment ago, so the ribbon always fits the movement. */
@EventBusSubscriber(modid = DragonMotion.ID, value = Dist.CLIENT)
public final class Trails extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final int STEPS = 18;
    private static final EntityRenderPipelineVariant LIGHT = variant("light", BlendFunction.LIGHTNING, true), PAINT = variant("paint", BlendFunction.TRANSLUCENT, false);
    private static RenderType arc, line;

    private final Rig rig = new Rig();

    private Trails(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType skin : event.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> player = event.getPlayerRenderer(skin);
            if (player != null) player.addLayer(new Trails(player));
            AvatarRenderer<ClientMannequin> mannequin = event.getMannequinRenderer(skin);
            if (mannequin != null) mannequin.addLayer(new Trails(mannequin));
        }
    }

    private static RenderType type(boolean thrust) {
        if (arc == null) {
            arc = create("trail_arc", false);
            line = create("trail_line", true);
        }
        return thrust ? line : arc;
    }

    private static EntityRenderPipelineVariant variant(String name, BlendFunction blend, boolean additive) {
        return new EntityRenderPipelineVariant("dragon_motion_" + name, new ColorTargetState(blend), new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false),
                EntityRenderPipelineVariant.Lighting.NONE, true, false, false, false, false, true, false, false, additive);
    }

    /** @param light added to what is behind instead of covering it */
    static RenderType create(String name, boolean light) {
        return RenderType.create("dragon_motion_" + name, RenderSetup.builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(light ? LIGHT : PAINT, stage)))
                .withTexture("Sampler0", DragonMotion.id("textures/effect/" + name + ".png")).sortOnUpload().createRenderSetup());
    }

    @Override
    public void submit(PoseStack stack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        Bodies.Frame frame = state.getRenderData(Bodies.FRAME);
        if (frame == null || !Settings.TRAILS.get()) return;
        Motion.Strike strike = frame.motion.strike;
        if (strike == null || strike.move().trail == Move.Trail.NONE || strike.reach() < 5) return;
        float t = frame.motion.ctx.moveTime, power = Settings.of(Settings.TRAIL), fade = 1 - Ease.smooth(1.9F, 2.45F, t);
        if (t < 1.02F || fade <= 0 || power <= 0) return;
        Rig now = frame.rig(state.yRot, state.xRot);
        int lead = strike.off() != frame.motion.ctx.leftHanded ? 1 : 0;
        // where the player leaned a moment ago does not matter: the ribbon is fixed to the ground below, not to the back
        stack.pushPose();
        if (!frame.eyes) stack.mulPose(Bodies.pixels(now.root).invert());
        for (int hand = 0; hand < (strike.move().bothHands ? 2 : 1); hand++) {
            int side = hand == 0 ? lead : 1 - lead, color = hand == 0 ? strike.color() : strike.otherColor();
            float reach = hand == 0 ? strike.reach() : strike.otherReach();
            if (reach < 5) continue;
            Vector3f[] tip = new Vector3f[STEPS + 1], base = new Vector3f[STEPS + 1];
            float[] at = new float[STEPS + 1];
            float end = Math.min(t, 2.12F), start = Math.max(1, end - 0.62F), keep = frame.motion.ctx.moveTime;
            boolean thrust = strike.move().trail == Move.Trail.LINE;
            this.rig.eyes = frame.eyes;
            this.rig.slim = now.slim;
            for (int i = 0; i <= STEPS; i++) {
                float s = Ease.lerp(i / (float) STEPS, start, end);
                frame.motion.ctx.moveTime = s;
                Bodies.solve(frame.motion, this.rig, state.yRot, state.xRot);
                tip[i] = this.point(side, reach, frame.eyes);
                base[i] = this.point(side, thrust ? reach * 0.1F : reach * (frame.eyes ? 0.15F : 0.2F), frame.eyes);
                at[i] = i / (float) STEPS;
            }
            frame.motion.ctx.moveTime = keep;
            if (thrust) this.streak(stack, collector, tip[STEPS], base[STEPS], tip[0], color, fade * power * Ease.smooth(1.05F, 1.4F, t));
            else ribbon(stack, collector, tip, base, color, fade * power);
        }
        stack.popPose();
    }

    private Vector3f point(int side, float along, boolean eyes) {
        Vector3f p = this.rig.grip(side, new Vector3f(0, 0, -along));
        if (!eyes) this.rig.root.transformPosition(p.sub(0, 24, 0)).add(0, 24, 0);
        return p.div(16);
    }

    private static void ribbon(PoseStack stack, SubmitNodeCollector collector, Vector3f[] tip, Vector3f[] base, int color, float power) {
        collector.submitCustomGeometry(stack, type(false), (pose, buffer) -> {
            Matrix4f m = new Matrix4f(pose.pose());
            for (int i = 0; i < STEPS; i++) {
                float u0 = i / (float) STEPS, u1 = (i + 1) / (float) STEPS;
                int c0 = argb(color, power * u0), c1 = argb(color, power * u1);
                vertex(buffer, m, tip[i], u0, 0, c0);
                vertex(buffer, m, tip[i + 1], u1, 0, c1);
                vertex(buffer, m, base[i + 1], u1, 1, c1);
                vertex(buffer, m, base[i], u0, 1, c0);
            }
        });
    }

    /** A thrust: two crossed blades of light along the way of the point. */
    private void streak(PoseStack stack, SubmitNodeCollector collector, Vector3f tip, Vector3f grip, Vector3f from, int color, float power) {
        Vector3f way = new Vector3f(tip).sub(grip);
        float length = way.length();
        if (length < 0.05F) return;
        way.div(length);
        Vector3f tail = new Vector3f(tip).sub(new Vector3f(way).mul(length * 1.15F)), head = new Vector3f(tip).add(new Vector3f(way).mul(0.35F));
        Vector3f a = new Vector3f(way).cross(0, 1, 0).normalize(0.17F), b = new Vector3f(way).cross(a).normalize(0.17F);
        int c = argb(color, power);
        collector.submitCustomGeometry(stack, type(true), (pose, buffer) -> {
            Matrix4f m = new Matrix4f(pose.pose());
            for (Vector3f s : new Vector3f[]{a, b}) {
                vertex(buffer, m, new Vector3f(tail).add(s), 0, 0, c);
                vertex(buffer, m, new Vector3f(head).add(s), 1, 0, c);
                vertex(buffer, m, new Vector3f(head).sub(s), 1, 1, c);
                vertex(buffer, m, new Vector3f(tail).sub(s), 0, 1, c);
            }
        });
    }

    static int argb(int rgb, float alpha) {
        return Math.clamp((int) (alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    static void vertex(com.mojang.blaze3d.vertex.VertexConsumer buffer, Matrix4f m, Vector3f p, float u, float v, int color) {
        buffer.addVertex(m, p.x, p.y, p.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
    }
}
