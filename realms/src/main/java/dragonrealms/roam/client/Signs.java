package dragonrealms.roam.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import dragonheroes.client.Marks;
import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import dragonrealms.roam.RoamNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Soft signs in the world over what one can lend a hand with: a medal over it, and the edges of the blocks lit from inside. Only from close, and only for those who go along. */
@EventBusSubscriber(modid = DragonRealms.ID, value = Dist.CLIENT)
public final class Signs {
    /** What an order is about: it shines for a moment. */
    private record Flash(RoamNet.Mark mark, long until) {
    }

    private static final List<Flash> FLASHES = new ArrayList<>();
    /** Light on the sides of a block, hidden behind what stands before it. With stages of its own for the improved transparency, as the marks of the heroes. */
    private static final EntityRenderPipelineVariant VARIANT = new EntityRenderPipelineVariant("dragon_realms_sign", new ColorTargetState(BlendFunction.TRANSLUCENT), new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false),
            EntityRenderPipelineVariant.Lighting.NONE, true, false, false, false, false, true, false, false, false);
    private static final RenderType FRAME = RenderType.create("dragon_realms_sign", RenderSetup.builder(stage -> RenderPipelines.entity(new RenderPipelines.EntityParameters(VARIANT, stage))).withTexture("Sampler0", RoamClient.sign("frame")).sortOnUpload().createRenderSetup());

    private Signs() {
    }

    /** Light on the ground or on a wall, hidden behind what stands before it; white at the edge of its picture. */
    public static RenderType glow() {
        return FRAME;
    }

    /** For two seconds or so: this is what they have been told to do. */
    public static void flash(RoamNet.Sort sort, int entity, BlockPos at) {
        flash(sort, entity, at, 50);
    }

    /** Somebody points at it. The last one of a kind is the one that counts. */
    public static void flash(RoamNet.Sort sort, int entity, BlockPos at, int ticks) {
        if (Minecraft.getInstance().level == null) return;
        FLASHES.removeIf(f -> f.mark.sort() == sort && f.mark.entity() == entity && (sort == RoamNet.Sort.LEADER || f.mark.at().equals(at)));
        FLASHES.add(new Flash(new RoamNet.Mark(sort, entity, at), Minecraft.getInstance().level.getGameTime() + ticks));
    }

    private static int color(RoamNet.Sort sort) {
        return switch (sort) {
            case ORE -> 0x8AD0F0;
            case HERB -> 0xA8F098;
            case FIRE -> 0xFFB868;
            case BED -> 0xA8B8F8;
            case ENEMY, HURT, DANGER -> 0xFF8870;
            case CHEST -> 0xD8B0FF;
            default -> 0xFFD890;
        };
    }

    @SubscribeEvent
    static void onGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.gui.hud.isHidden()) return;
        long now = mc.level.getGameTime();
        FLASHES.removeIf(f -> f.until < now || f.until > now + 1200);
        var camera = event.getLevelRenderState().cameraRenderState;
        PoseStack pose = event.getPoseStack();
        SubmitNodeCollector collector = event.getSubmitNodeCollector();
        float partial = mc.isPaused() ? 1 : mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), time = mc.player.tickCount + partial;
        for (Flash f : FLASHES) draw(mc, f.mark, pose, collector, camera.pos, camera.orientation, partial, time, 60, Math.min(1, (f.until - now) / 12F), true);
        if (!View.MARKS.get() || RoamClient.near().marks().isEmpty()) return;
        // one medal over everything that belongs together: over the lowest block of a tree or a vein
        Set<BlockPos> blocks = new HashSet<>();
        BlockPos medal = null;
        RoamNet.Sort sort = null;
        for (RoamNet.Mark m : RoamClient.near().marks()) {
            boolean block = m.entity() < 0 && (m.sort() == RoamNet.Sort.WOOD || m.sort() == RoamNet.Sort.ORE || m.sort() == RoamNet.Sort.HERB);
            if (!block) {
                draw(mc, m, pose, collector, camera.pos, camera.orientation, partial, time, m.sort() == RoamNet.Sort.LEADER ? 200 : 34, 1, false);
                continue;
            }
            // gone already, although nobody has said so yet
            if (mc.level.getBlockState(m.at()).isAir()) continue;
            blocks.add(m.at());
            sort = m.sort();
            if (m.sort() == RoamNet.Sort.HERB) medal(mc, m.sort(), Vec3.atCenterOf(m.at()).add(0, 0.42, 0), pose, collector, camera.pos, camera.orientation, time, 26, 1, 0.75F);
            else if (medal == null || m.at().getY() < medal.getY() || m.at().getY() == medal.getY() && m.at().distToCenterSqr(mc.player.position()) < medal.distToCenterSqr(mc.player.position())) medal = m.at();
        }
        if (sort == null) return;
        float breath = 0.55F + 0.2F * Mth.sin(time * 0.09F);
        for (BlockPos at : blocks) {
            double far = Math.sqrt(at.distToCenterSqr(camera.pos));
            float seen = (float) Math.clamp((30 - far) / 10, 0, 1) * breath;
            if (seen > 0.03F && sort != RoamNet.Sort.HERB) frame(at, blocks, pose, collector, camera.pos, Math.round(seen * 255) << 24 | color(sort));
        }
        if (medal != null) {
            // beside the trunk, on the side of who looks at it, at the height of the eyes
            Vec3 middle = Vec3.atCenterOf(medal), way = camera.pos.subtract(middle).horizontal();
            Vec3 at = middle.add(way.lengthSqr() < 0.6 ? Vec3.ZERO : way.normalize().scale(0.85)).add(0, sort == RoamNet.Sort.WOOD ? 1.1 : 0, 0);
            medal(mc, sort, at, pose, collector, camera.pos, camera.orientation, time, 34, 1, 1);
        }
    }

    private static void draw(Minecraft mc, RoamNet.Mark m, PoseStack pose, SubmitNodeCollector collector, Vec3 eye, org.joml.Quaternionf facing, float partial, float time, double range, float much, boolean flash) {
        Vec3 at;
        float size = 1;
        if (m.entity() >= 0) {
            Entity e = mc.level.getEntity(m.entity());
            if (e == null || !e.isAlive()) return;
            // over what is written there
            at = e.getPosition(partial).add(0, e.getBbHeight() + (e instanceof dragonrealms.people.Seen ? 0.85 : 0.6), 0);
            if (m.sort() == RoamNet.Sort.ENEMY) size = 0.85F;
        } else {
            at = Vec3.atBottomCenterOf(m.at()).add(0, switch (m.sort()) {
                case FIRE -> 1.5;
                case BED -> 0.75;
                default -> 1.7;
            }, 0);
            if (flash && m.sort() == RoamNet.Sort.LEADER) {
                // the flag of a race: seen from far away
                ring(Vec3.atBottomCenterOf(m.at()).add(0, 0.06, 0).subtract(eye), pose, collector, time, much);
                size = 1.5F;
                at = at.add(0, 0.6, 0);
            } else if (flash && m.sort() != RoamNet.Sort.GUARD) {
                frame(m.at(), Set.of(m.at()), pose, collector, eye, Math.round(much * 200) << 24 | color(m.sort()));
                at = at.add(0, -0.2, 0);
            } else if (m.sort() == RoamNet.Sort.SPOT || m.sort() == RoamNet.Sort.GUARD && !flash || m.sort() == RoamNet.Sort.DOOR) ring(Vec3.atBottomCenterOf(m.at()).add(0, 0.06, 0).subtract(eye), pose, collector, time, much);
        }
        // out of the tent, towards who looks for it
        if (m.sort() == RoamNet.Sort.BED) {
            Vec3 way = eye.subtract(at).horizontal();
            if (way.lengthSqr() > 1) at = at.add(way.normalize().scale(0.8));
        }
        medal(mc, m.sort(), at, pose, collector, eye, facing, time, range, much, size);
    }

    private static void medal(Minecraft mc, RoamNet.Sort sort, Vec3 at, PoseStack pose, SubmitNodeCollector collector, Vec3 eye, org.joml.Quaternionf facing, float time, double range, float much, float size) {
        Vec3 to = at.add(0, Mth.sin(time * 0.08F + (float) at.x) * 0.05, 0).subtract(eye);
        double far = to.length();
        float seen = (float) Math.clamp((range - far) / (range * 0.25), 0, 1) * much;
        // right before the nose nobody needs it, and it would be in the way
        seen *= (float) Math.clamp((far - 1.6) / 1.2, 0, 1);
        if (seen < 0.04F) return;
        float s = 0.2F * size * (float) Math.max(1, far / 11);
        Marks.sprite(pose, collector, facing, Ui.HALO, to, s * 2, Math.round(seen * 90) << 24 | color(sort));
        Marks.sprite(pose, collector, facing, RoamClient.sign(sort == RoamNet.Sort.DOOR ? "ore" : sort.id()), to, s, Math.round(seen * 225) << 24 | 0xFFFFFF);
    }

    /** The sides of a block that show: between two of the same kind there is none. */
    private static void frame(BlockPos at, Set<BlockPos> all, PoseStack pose, SubmitNodeCollector collector, Vec3 eye, int color) {
        pose.pushPose();
        pose.translate(at.getX() + 0.5 - eye.x, at.getY() + 0.5 - eye.y, at.getZ() + 0.5 - eye.z);
        collector.submitCustomGeometry(pose, FRAME, (p, buffer) -> {
            for (Direction d : Direction.values()) if (!all.contains(at.relative(d))) {
                Vector3f n = d.step(), u = Math.abs(n.y()) > 0.5F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), v = new Vector3f(n).cross(u);
                float o = 0.506F;
                corner(buffer, p, n, u, v, o, -1, -1, 0, 0, color);
                corner(buffer, p, n, u, v, o, 1, -1, 1, 0, color);
                corner(buffer, p, n, u, v, o, 1, 1, 1, 1, color);
                corner(buffer, p, n, u, v, o, -1, 1, 0, 1, color);
            }
        });
        pose.popPose();
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, Vector3f n, Vector3f u, Vector3f v, float o, int a, int b, float tu, float tv, int color) {
        buffer.addVertex(pose, (n.x() + u.x() * a + v.x() * b) * o, (n.y() + u.y() * a + v.y() * b) * o, (n.z() + u.z() * a + v.z() * b) * o).setColor(color).setUv(tu, tv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 1, 0);
    }

    /** A ring of light on the ground: stand here. */
    private static void ring(Vec3 to, PoseStack pose, SubmitNodeCollector collector, float time, float much) {
        double far = to.length();
        float seen = (float) Math.clamp((34 - far) / 10, 0, 1) * much, r = 1.1F + 0.08F * Mth.sin(time * 0.1F);
        if (seen < 0.04F) return;
        pose.pushPose();
        pose.translate(to.x, to.y, to.z);
        pose.rotate(new org.joml.Quaternionf().rotateX(-Mth.HALF_PI));
        Marks.sprite(pose, collector, new org.joml.Quaternionf().rotateZ(time * 0.01F), Ui.CIRCLE, Vec3.ZERO, r, Math.round(seen * 190) << 24 | 0xFFD890);
        pose.popPose();
    }
}
