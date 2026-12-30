package com.iafenvoy.iceandfire.render.misc;

import com.iafenvoy.iceandfire.IceAndFire;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;

/**
 * Boxes of light that are seen through the rock: ores, chests, dragons. The game has something for that, but with a shader pack Iris keeps the depth of the world where the game would forget it,
 * and everything behind a wall stays behind it. Then they are drawn here, in a way that asks nobody how far away they are.
 */
@EventBusSubscriber(modid = IceAndFire.MOD_ID, value = Dist.CLIENT)
public final class Through {
    // the last word makes it light of its own for the shader pack: lit like a body, it would be black under the ground
    private static final EntityRenderPipelineVariant VARIANT = new EntityRenderPipelineVariant("dragon_through", new ColorTargetState(BlendFunction.TRANSLUCENT), new DepthStencilState(CompareOp.ALWAYS_PASS, false),
            EntityRenderPipelineVariant.Lighting.NONE, true, false, false, false, false, true, false, false, true);
    private static final RenderType TYPE = RenderType.create("dragon_through", RenderSetup.builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(VARIANT, stage)))
            .withTexture("Sampler0", Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "textures/misc/plain.png")).sortOnUpload().createRenderSetup());
    private static final int LIGHT = 0xF000F0;
    private static final int[][] EDGES = {{0, 1}, {1, 3}, {3, 2}, {2, 0}, {4, 5}, {5, 7}, {7, 6}, {6, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}}, FACES = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
    private static final List<Box> BOXES = new ArrayList<>();
    private static MethodHandle asked;
    private static boolean silent = !ModList.get().isLoaded("iris");

    private record Box(AABB box, int line, int fill) {
    }

    private Through() {
    }

    /** To be told in every tick of the client for as long as it is seen. */
    public static void box(AABB box, int line, int fill) {
        if (shaders()) {
            // the pack makes light brighter: without this gold, iron and coal would all have white edges; and what is thin is lost in the sun
            BOXES.add(new Box(box, ARGB.scaleRGB(line, 0.68F), ARGB.color(Math.max(ARGB.alpha(fill), 0x2C), ARGB.scaleRGB(fill, 0.85F))));
            return;
        }
        try (var ignored = Minecraft.getInstance().collectPerTickGizmos()) {
            Gizmos.cuboid(box, GizmoStyle.strokeAndFill(line, 2, fill)).setAlwaysOnTop();
        }
    }

    /** Whether a shader pack is at work now. */
    public static boolean shaders() {
        if (silent) return false;
        try {
            if (asked == null) {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                asked = MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(api.getMethod("getInstance").invoke(null));
            }
            return (boolean) asked.invokeExact();
        } catch (Throwable e) {
            silent = true;
            return false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTick(ClientTickEvent.Pre event) {
        BOXES.clear();
    }

    @SubscribeEvent
    public static void onDraw(SubmitCustomGeometryEvent event) {
        if (BOXES.isEmpty()) return;
        Vec3 eye = event.getLevelRenderState().cameraRenderState.pos;
        List<Box> now = List.copyOf(BOXES);
        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), TYPE, (pose, buffer) -> {
            for (Box b : now) draw(pose, buffer, b, eye);
        });
    }

    private static void draw(PoseStack.Pose pose, VertexConsumer buffer, Box b, Vec3 eye) {
        Vec3[] at = new Vec3[8];
        for (int i = 0; i < 8; i++) at[i] = new Vec3((i & 1) == 0 ? b.box.minX : b.box.maxX, (i & 2) == 0 ? b.box.minY : b.box.maxY, (i & 4) == 0 ? b.box.minZ : b.box.maxZ).subtract(eye);
        for (int[] f : FACES) for (int i : f) corner(pose, buffer, at[i], b.fill);
        for (int[] e : EDGES) {
            Vec3 from = at[e[0]], to = at[e[1]], way = to.subtract(from).normalize();
            Vec3 one = side(way, from), two = side(way, to);
            corner(pose, buffer, from.add(one), b.line);
            corner(pose, buffer, to.add(two), b.line);
            corner(pose, buffer, to.subtract(two), b.line);
            corner(pose, buffer, from.subtract(one), b.line);
        }
    }

    /** Half the width of a line there: always about as thick on the screen, near or far. */
    private static Vec3 side(Vec3 way, Vec3 at) {
        Vec3 side = way.cross(at);
        double n = side.length();
        return n < 1e-5 ? Vec3.ZERO : side.scale(Math.max(0.006, at.length() * 0.0022) / n);
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer buffer, Vec3 p, int color) {
        buffer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(color).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LIGHT).setNormal(pose, 0, 1, 0);
    }
}
