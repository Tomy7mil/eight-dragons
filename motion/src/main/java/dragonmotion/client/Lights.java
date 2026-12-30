package dragonmotion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dragonmotion.Settings;
import dragonmotion.anim.Ease;
import dragonmotion.anim.Rig;
import dragonmotion.anim.WeaponKind;
import dragonmotion.combat.Kinds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Torches and lanterns as real things in the fist instead of a flat picture. A lantern hangs from its chain and swings. */
public final class Lights {
    /** @param hangs a lantern @param color of its fire, 0 without one */
    public record Held(BlockModelRenderState model, boolean hangs, int light, int color) {
    }

    private static RenderType flame, halo;
    private static final BlockDisplayContext CONTEXT = BlockDisplayContext.create();

    private Lights() {
    }

    static void look(Bodies.Frame frame, Avatar avatar, AvatarRenderState state) {
        if (!Settings.HELD_LIGHTS.get()) return;
        for (int side = 0; side < 2; side++) {
            if (!(side == 0 ? state.rightHandItemState : state.leftHandItemState).isEmpty()) frame.held[side] = of(avatar.getItemHeldByArm(side == 0 ? HumanoidArm.RIGHT : HumanoidArm.LEFT));
        }
    }

    /** What has to be drawn for a torch or a lantern, or null for anything else. For any mod that draws people. */
    @Nullable
    public static Held of(ItemStack stack) {
        WeaponKind kind = Kinds.of(stack);
        if (kind != WeaponKind.TORCH && kind != WeaponKind.LANTERN || !Settings.HELD_LIGHTS.get()) return null;
        BlockState block = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
        if (block.hasProperty(LanternBlock.HANGING)) block = block.setValue(LanternBlock.HANGING, true);
        BlockModelRenderState model = new BlockModelRenderState();
        Minecraft.getInstance().getBlockModelResolver().update(model, block, CONTEXT);
        return new Held(model, kind == WeaponKind.LANTERN, block.getLightEmission(), color(block));
    }

    /** The stack stands in the space of the model. */
    static boolean draw(Bodies.Frame frame, AvatarRenderState state, HumanoidArm arm, PoseStack stack, SubmitNodeCollector collector, int light) {
        int side = arm == HumanoidArm.RIGHT ? 0 : 1;
        Held held = frame.held[side];
        if (held == null) return false;
        draw(held, frame.rig(state.yRot, state.xRot), side, frame.eyes, state.xRot, frame.motion.lantern[side == 0 != frame.motion.ctx.leftHanded ? 0 : 1], frame.motion.now(), stack, collector, light, state.outlineColor);
        return true;
    }

    /**
     * @param side  0 the right hand
     * @param swing angles of a lantern: forward at 0, to the side at 2
     */
    public static void draw(Held held, Rig rig, int side, boolean eyes, float look, float[] swing, float time, PoseStack stack, SubmitNodeCollector collector, int light, int outline) {
        stack.pushPose();
        if (held.hangs) {
            Vector3f fist = rig.grip(side, new Vector3f(0, 0, eyes ? Rig.LANTERN_AHEAD : 0));
            stack.translate(fist.x / 16, fist.y / 16, fist.z / 16);
            // straight down, whatever the arm does
            if (eyes) stack.rotate(new Quaternionf().rotationX(-look * Ease.RAD));
            else stack.rotate(rig.root.getNormalizedRotation(new Quaternionf()).invert());
            stack.rotate(new Quaternionf().rotationXYZ(swing[0], 0, swing[2]));
            stack.rotateDegrees(Axis.ZP, 180);
            float size = eyes ? 0.74F : 0.92F;
            stack.scale(size, size, size);
            stack.translate(-0.5F, -0.97F, -0.5F);
        } else {
            stack.mulPose(Bodies.pixels(rig.gripMatrix(side, new Matrix4f())));
            stack.rotateDegrees(Axis.XP, -90);
            stack.scale(0.95F, 0.95F, 0.95F);
            stack.translate(-0.5F, -0.2F, -0.5F);
        }
        held.model.submit(stack, collector, LightCoordsUtil.lightCoordsWithEmission(light, held.light), OverlayTexture.NO_OVERLAY, outline);
        if (held.color != 0 && Settings.FLAMES.get()) fire(held, stack, collector, time + side * 5);
        stack.popPose();
    }

    private static int color(BlockState block) {
        if (block.getLightEmission() == 0) return 0;
        String name = BuiltInRegistries.BLOCK.getKey(block.getBlock()).getPath();
        return name.contains("soul") ? 0x46C8E6 : name.contains("copper") ? 0x6CE07A : name.contains("redstone") ? 0xFF3018 : 0xFFA23C;
    }

    /** A living flame on a torch and a halo around both, in the space of the block. */
    private static void fire(Held held, PoseStack stack, SubmitNodeCollector collector, float time) {
        if (flame == null) {
            flame = Trails.create("flame", false);
            halo = Trails.create("halo", true);
        }
        float flicker = 0.85F + 0.09F * Ease.wander(time * 0.35F, 3) + 0.06F * Ease.sin(time * 0.21F);
        Vector3f middle = new Vector3f(0.5F, held.hangs ? 0.29F : 0.66F, 0.5F);
        collector.submitCustomGeometry(stack, halo, (pose, buffer) -> {
            // faces the eye
            Matrix4f m = new Matrix4f(pose.pose());
            Vector3f at = m.transformPosition(new Vector3f(middle));
            float r = (held.hangs ? 0.62F : 0.5F) * m.getScale(new Vector3f()).x * flicker;
            quad(buffer, new Matrix4f().translation(at), r, r, r, 0, 1, Trails.argb(held.color, 0.55F * flicker));
        });
        if (held.hangs || held.color == 0xFF3018) return;
        int picture = Math.floorMod((int) (time * 0.55F), 8);
        collector.submitCustomGeometry(stack, flame, (pose, buffer) -> {
            for (int turn = 0; turn < 2; turn++)
                quad(buffer, new Matrix4f(pose.pose()).translate(0.5F, 0.61F, 0.5F).rotateY((turn + 0.5F) * Ease.TAU / 4), 0.17F, 0, 0.36F, picture / 8F, (picture + 1) / 8F, Trails.argb(held.color, 0.9F));
        });
    }

    private static void quad(VertexConsumer buffer, Matrix4f m, float half, float down, float up, float top, float bottom, int color) {
        Trails.vertex(buffer, m, new Vector3f(-half, -down, 0), 0, bottom, color);
        Trails.vertex(buffer, m, new Vector3f(half, -down, 0), 1, bottom, color);
        Trails.vertex(buffer, m, new Vector3f(half, up, 0), 1, top, color);
        Trails.vertex(buffer, m, new Vector3f(-half, up, 0), 0, top, color);
    }
}
