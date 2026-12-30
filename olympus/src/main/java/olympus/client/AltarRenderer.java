package olympus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.block.AltarBlockEntity;
import olympus.client.Painter.Tex;
import olympus.item.TomeItem;
import org.joml.Vector3f;

/** The fire of the altar, and the song that rises over it, turns faster and faster and ends in light. */
final class AltarRenderer implements BlockEntityRenderer<AltarBlockEntity, AltarRenderer.State> {
    static final class State extends BlockEntityRenderState {
        boolean north;
        final ItemStackRenderState tome = new ItemStackRenderState();
        Theme theme;
        float time, ritual;
    }

    private static final Vec3 UP = new Vec3(0, 1, 0);
    private final ItemModelResolver items;

    AltarRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AltarBlockEntity altar, State state, float partial, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(altar, state, partial, camera, breaking);
        state.time = altar.age + partial;
        state.theme = altar.tome().getItem() instanceof TomeItem tome ? tome.kind.theme : null;
        state.north = altar.tome().getItem() instanceof TomeItem song && song.kind != null && song.kind.north();
        state.ritual = state.theme == null ? 0 : altar.ritual + partial;
        this.items.updateForTopItem(state.tome, altar.tome(), ItemDisplayContext.FIXED, altar.getLevel(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        // painted around the corner of the block: the painter only has to know where the eye is from there
        Vec3 eye = camera.pos.subtract(Vec3.atLowerCornerOf(state.blockPos));
        Painter p = new Painter(eye, new Vec3(camera.orientation.transform(new Vector3f(1, 0, 0))), new Vec3(camera.orientation.transform(new Vector3f(0, 1, 0))), 0);
        float time = state.time, t = state.ritual / AltarBlockEntity.LENGTH;
        int color = state.theme == null ? 0xFFB23C : state.theme.color, core = state.theme == null ? 0xFFF4C8 : state.theme.core;
        Vec3 top = new Vec3(0.5, 1.04, 0.5);
        Painter.Tex seal = state.north ? Tex.NORTH_SIGIL : Tex.SIGIL;
        float power = state.theme == null ? 0.55F : 0.8F + 0.7F * t;
        for (int i = 0; i < 9; i++) {
            float s = (time * 0.035F + i * 0.618F) % 1, a = i * 2.4F + time * 0.02F, far = 0.2F * (1 - s) * power;
            p.sprite(Tex.FLAME, top.add(Mth.cos(a) * far, 0.05 + s * 0.55 * power, Mth.sin(a) * far), (0.24F - 0.17F * s) * power, Mth.sin(time * 0.1F + i) * 0.4F, Painter.mix(core, color, s * 1.3F), Math.min(1, s * 6) * (1 - s));
        }
        p.sprite(Tex.GLOW, top.add(0, 0.2, 0), 0.8F * power, 0, color, 0.3F + 0.05F * Mth.sin(time * 0.3F));
        p.disc(seal, top.add(0, 0.012, 0), UP, 0.46F + 0.9F * Math.min(1, t * 4), time * 0.01F + t * t * 6, color, state.theme == null ? 0.35F : 0.9F);
        if (state.theme != null) {
            float rise = Fx.easeOut(Math.min(1, t * 3)), end = Math.max(0, (t - 0.86F) / 0.14F);
            Vec3 book = top.add(0, 0.35 + rise * 1.1 + Mth.sin(time * 0.08F) * 0.04, 0);
            for (int i = 0; i < 3; i++) p.disc(seal, book.add(0, (i - 1) * 0.34, 0), UP, (0.5F + 0.22F * (i % 2)) * rise * (1 - end), (i % 2 == 0 ? 1 : -1) * (time * 0.04F + t * t * 9), i == 1 ? core : color, 0.8F);
            p.beam(top, book.add(0, 4 * t, 0), 0.4F, 0.1F, color, 0.7F, 0);
            p.sprite(Tex.GLOW, book, 0.9F + 0.5F * t + end * 2.5F, 0, color, 0.5F + 0.4F * end);
            for (int i = 0; i < 26; i++) {
                float s = (time * (0.012F + 0.02F * t) + i * 0.618F) % 1, a = i * 2.4F - time * 0.05F - s * 5, far = (1 - s) * (1.7F + 0.8F * t);
                p.sprite(Tex.GLOW, book.add(Mth.cos(a) * far, (s - 1) * 1.1 + Mth.sin(i * 4F) * 0.7 * (1 - s), Mth.sin(a) * far), 0.07F + 0.07F * s, 0, i % 3 == 0 ? core : color, Math.min(1, s * 4) * 0.9F);
            }
            if (end > 0) p.sprite(Tex.GLOW, book, end * 1.4F, 0, core, end);
            pose.pushPose();
            pose.translate(book.x, book.y, book.z);
            pose.rotate(Axis.YP.rotation(time * 0.03F + t * t * t * 26));
            float size = (0.75F + 0.15F * rise) * (1 - end * 0.8F);
            pose.scale(size, size, size);
            state.tome.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(eye.x, eye.y, eye.z);
        p.submit(pose, collector);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(AltarBlockEntity altar) {
        return new AABB(altar.getBlockPos()).inflate(2).expandTowards(0, 5, 0);
    }
}
