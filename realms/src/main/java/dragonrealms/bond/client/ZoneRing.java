package dragonrealms.bond.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragonrealms.DragonRealms;
import dragonrealms.roam.client.Signs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.jspecify.annotations.Nullable;

/** A thin line on the ground around the area that somebody keeps, for some seconds. */
@EventBusSubscriber(modid = DragonRealms.ID, value = Dist.CLIENT)
final class ZoneRing {
    @Nullable
    private static BlockPos middle;
    private static int wide;
    private static long until;
    /** how high the ground lies at every step around, or NaN where there is none */
    private static float[] ground = new float[0];

    private ZoneRing() {
    }

    static void show(BlockPos at, int radius, int ticks) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        long now = level.getGameTime();
        if (!at.equals(middle) || radius != wide || now > until) {
            middle = at.immutable();
            wide = radius;
            int n = Math.max(96, radius * 14);
            ground = new float[n];
            for (int i = 0; i < n; i++) {
                double a = i * Mth.TWO_PI / n;
                ground[i] = floor(level, at.getX() + 0.5 + Math.cos(a) * radius, at.getY(), at.getZ() + 0.5 + Math.sin(a) * radius);
            }
            until = now;
        }
        until = Math.max(until, now + ticks);
    }

    private static float floor(Level level, double x, int y, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        // the ground that is closest to the height of the middle
        for (int d = 0; d < 14; d++) for (int s : d == 0 ? new int[]{0} : new int[]{-d, d}) {
            p.set(Mth.floor(x), y + s, Mth.floor(z));
            if (!level.isLoaded(p)) return Float.NaN;
            var shape = level.getBlockState(p.below()).getCollisionShape(level, p.below());
            boolean water = !level.getFluidState(p.below()).isEmpty();
            if (shape.isEmpty() && !water || !level.getBlockState(p).getCollisionShape(level, p).isEmpty()) continue;
            return (float) (p.getY() - 1 + (water && shape.isEmpty() ? 0.9 : shape.max(net.minecraft.core.Direction.Axis.Y)));
        }
        return Float.NaN;
    }

    @SubscribeEvent
    static void onGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (middle == null || mc.level == null || mc.gui.hud.isHidden()) return;
        long now = mc.level.getGameTime();
        if (now > until || until > now + 400) {
            middle = null;
            return;
        }
        Vec3 eye = event.getLevelRenderState().cameraRenderState.pos;
        float seen = Math.min(1, (until - now) / 14F), breath = 0.82F + 0.1F * Mth.sin(now % 6283 * 0.12F);
        int alpha = Math.round(seen * breath * 215) << 24, pale = Math.round(seen * breath * 40) << 24;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(middle.getX() + 0.5 - eye.x, -eye.y, middle.getZ() + 0.5 - eye.z);
        event.getSubmitNodeCollector().submitCustomGeometry(pose, Signs.glow(), (p, buffer) -> {
            int n = ground.length;
            // so thin that it does not hide anything, and still a line from afar
            for (int i = 0; i < n; i++) {
                float h = ground[i], k = ground[(i + 1) % n];
                if (Float.isNaN(h) || Float.isNaN(k) || Math.abs(h - k) > 3) continue;
                double a = i * Mth.TWO_PI / n, b = (i + 1) * Mth.TWO_PI / n;
                float x0 = (float) Math.cos(a), z0 = (float) Math.sin(a), x1 = (float) Math.cos(b), z1 = (float) Math.sin(b), y0 = h + 0.03F, y1 = k + 0.03F;
                double far = Math.hypot(middle.getX() + 0.5 + x0 * wide - eye.x, Math.hypot(h - eye.y, middle.getZ() + 0.5 + z0 * wide - eye.z));
                float half = 0.035F + (float) far * 0.0028F;
                strip(buffer, p, x0, z0, x1, z1, y0, y1, wide - half, wide + half, alpha | 0xFFDC98);
                // and a breath of light at both sides of it
                strip(buffer, p, x0, z0, x1, z1, y0, y1, wide - half * 4, wide + half * 4, pale | 0xFFC870);
            }
        });
        pose.popPose();
    }

    private static void strip(VertexConsumer buffer, PoseStack.Pose p, float x0, float z0, float x1, float z1, float y0, float y1, float in, float out, int color) {
        corner(buffer, p, x0 * in, y0, z0 * in, color);
        corner(buffer, p, x1 * in, y1, z1 * in, color);
        corner(buffer, p, x1 * out, y1, z1 * out, color);
        corner(buffer, p, x0 * out, y0, z0 * out, color);
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose p, float x, float y, float z, int color) {
        buffer.addVertex(p, x, y, z).setColor(color).setUv(0.004F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0, 1, 0);
    }
}
