package dragonheroes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import dragonheroes.Content;
import dragonheroes.DragonHeroes;
import dragonheroes.Payloads;
import dragonheroes.Runes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** In the world: the runes left where one died, and those that fly from the fallen to who felled them. */
@EventBusSubscriber(modid = DragonHeroes.ID, value = Dist.CLIENT)
public final class Marks {
    private static final int LIGHT = 0xF000F0, FLIGHT = 22;

    private static final class Wisp {
        final Vec3 from, aside;
        int age;
        final int wait;

        Wisp(Vec3 from, Vec3 aside, int wait) {
            this.from = from;
            this.aside = aside;
            this.wait = wait;
        }
    }

    /** Light, seen from both sides and also behind walls. Made with its own stages for the improved transparency of the game: the types for texts that go through walls do not have them, and crash there. */
    private static final EntityRenderPipelineVariant VARIANT = new EntityRenderPipelineVariant("dragon_heroes_mark", new ColorTargetState(BlendFunction.TRANSLUCENT), new DepthStencilState(CompareOp.ALWAYS_PASS, false),
            EntityRenderPipelineVariant.Lighting.NONE, true, false, false, false, false, true, false, false, false);
    private static final Map<Identifier, RenderType> TYPES = new HashMap<>();

    private static RenderType type(Identifier texture) {
        return TYPES.computeIfAbsent(texture, t -> RenderType.create("dragon_heroes_mark", RenderSetup.builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(VARIANT, stage)))
                .withTexture("Sampler0", t).sortOnUpload().createRenderSetup()));
    }

    private static final List<Wisp> WISPS = new ArrayList<>();

    private Marks() {
    }

    static void clear() {
        WISPS.clear();
    }

    static void fly(Payloads.Gained gained) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var dice = mc.level.getRandom();
        int n = Math.clamp(2 + (int) (Math.log(Math.max(1, gained.runes())) * 1.4), 2, 14);
        for (int i = 0; i < n && WISPS.size() < 80; i++)
            WISPS.add(new Wisp(new Vec3(gained.x(), gained.y(), gained.z()), new Vec3(dice.nextGaussian(), dice.nextFloat() * 1.4 + 0.3, dice.nextGaussian()).scale(0.9), 6 + dice.nextInt(8)));
    }

    static void tick() {
        WISPS.forEach(w -> w.age++);
        WISPS.removeIf(w -> w.age > w.wait + FLIGHT);
    }

    @SubscribeEvent
    public static void onGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        var camera = event.getLevelRenderState().cameraRenderState;
        PoseStack pose = event.getPoseStack();
        SubmitNodeCollector collector = event.getSubmitNodeCollector();
        float partial = mc.isPaused() ? 1 : mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), time = mc.player.tickCount + partial;
        for (Wisp wisp : WISPS) {
            float t = Math.clamp((wisp.age + partial - wisp.wait) / FLIGHT, 0F, 1F), out = Math.min(1, (wisp.age + partial) / wisp.wait);
            Vec3 start = wisp.from.add(wisp.aside.scale(1 - (1 - out) * (1 - out))), to = mc.player.getPosition(partial).add(0, mc.player.getBbHeight() * 0.55, 0);
            Vec3 at = start.lerp(to, t * t * (3 - 2 * t)).add(0, Math.sin(t * Math.PI) * 0.5, 0);
            float size = 0.16F * (1 - 0.5F * t) * Math.min(1, out * 2);
            sprite(pose, collector, camera.orientation, Ui.HALO, at.subtract(camera.pos), size * 2.4F, 0x90FFB838);
            sprite(pose, collector, camera.orientation, Ui.HALO, at.subtract(camera.pos), size, 0xFFFFF4C8);
        }
        Runes.Mark mark = mc.player.getData(Content.MARK);
        if (!mark.in(mc.level)) return;
        Vec3 at = Vec3.atBottomCenterOf(mark.pos()).add(0, 0.9 + Mth.sin(time * 0.08F) * 0.08, 0).subtract(camera.pos);
        float far = (float) at.length(), size = 0.42F * Math.max(1, far / 14);
        // so far away that it would not be drawn: closer, in the same direction
        if (far > 90) {
            at = at.scale(90 / far);
            size *= 90 / far;
        }
        float breath = 0.85F + 0.15F * Mth.sin(time * 0.12F);
        sprite(pose, collector, camera.orientation, Ui.HALO, at, size * 2.6F * breath, 0x80FFA828);
        sprite(pose, collector, camera.orientation, Ui.RUNE, at, size, 0xFFFFFFFF);
        if (far < 40) for (int i = 0; i < 7; i++) {
            float s = (time * 0.012F + i / 7F) % 1, a = i * 2.4F + time * 0.03F;
            sprite(pose, collector, camera.orientation, Ui.HALO, at.add(Math.cos(a) * 0.45, -0.8 + s * 2.2, Math.sin(a) * 0.45), 0.09F * (1 - s), Math.round(255 * (1 - s)) << 24 | 0xFFD878);
        }
    }

    /** A picture that looks at who looks, through walls. */
    public static void sprite(PoseStack pose, SubmitNodeCollector collector, Quaternionf facing, Identifier texture, Vec3 at, float size, int color) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.rotate(facing);
        collector.submitCustomGeometry(pose, type(texture), (p, buffer) -> {
            corner(buffer, p, -size, -size, 0, 1, color);
            corner(buffer, p, size, -size, 1, 1, color);
            corner(buffer, p, size, size, 1, 0, color);
            corner(buffer, p, -size, size, 0, 0, color);
        });
        pose.popPose();
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v, int color) {
        buffer.addVertex(pose, x, y, 0).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIGHT).setNormal(pose, 0, 1, 0);
    }
}
