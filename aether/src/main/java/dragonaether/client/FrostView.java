package dragonaether.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragonaether.DragonAether;
import dragonaether.effect.Frost;
import dragonaether.mob.IceBlaze;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;

/** How burning with frost looks: white flames around a body, as the game draws those of fire, and rime at the edge of one's own eyes. When it is over, both are gone. */
public final class FrostView {
    private static final ContextKey<Boolean> KEY = new ContextKey<>(DragonAether.id("frost"));
    private static final Identifier RIM = Identifier.withDefaultNamespace("textures/misc/powder_snow_outline.png");
    private static final SpriteId[] FLAMES = {new SpriteId(TextureAtlas.LOCATION_BLOCKS, DragonAether.id("block/white_fire_0")), new SpriteId(TextureAtlas.LOCATION_BLOCKS, DragonAether.id("block/white_fire_1"))};
    private static float rim, rimO;

    private FrostView() {
    }

    static void init(IEventBus bus) {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, _ -> {
            var player = Minecraft.getInstance().player;
            rimO = rim;
            rim = player == null || !player.isAlive() ? 0 : Mth.approach(rim, Frost.on(player) ? 1 : 0, 0.12F);
        });
        bus.addListener(RegisterHudLayersEvent.class, event -> event.registerAbove(VanillaHudLayers.CAMERA_OVERLAYS, DragonAether.id("frost"), graphics -> {
            float much = Mth.lerp(graphics.deltaTracker().getGameTimeDeltaPartialTick(false), rimO, rim);
            if (much > 0.01F) graphics.blit(GuiPipeline.TEXTURED, RIM, 0, 0, 0, 0, graphics.guiWidth(), graphics.guiHeight(), graphics.guiWidth(), graphics.guiHeight(), ARGB.white(much));
        }));
    }

    /** When a creature is looked at to be drawn. */
    public static void see(Entity who, EntityRenderState state) {
        if (Frost.on(who) || who instanceof IceBlaze blaze && blaze.charged()) state.setRenderData(KEY, true);
    }

    /** Where the game would draw its flames. */
    public static void draw(EntityRenderState state, CameraRenderState camera, PoseStack pose, SubmitNodeCollector collector) {
        if (state.getRenderData(KEY) == null || state.isInvisible) return;
        var atlas = Minecraft.getInstance().getAtlasManager();
        TextureAtlasSprite[] fire = {atlas.get(FLAMES[0]), atlas.get(FLAMES[1])};
        float wide = state.boundingBoxWidth * 1.4F, high = state.boundingBoxHeight / wide;
        pose.pushPose();
        pose.scale(wide, wide, wide);
        pose.rotate(Mth.rotationAroundAxis(Mth.Y_AXIS, camera.orientation, new Quaternionf()));
        pose.translate(0, 0, 0.3F - (int) high * 0.02F);
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (at, buffer) -> {
            float h = high, r = 0.5F, y = 0, z = 0;
            for (int i = 0; h > 0; i++, h -= 0.45F, y += 0.45F, r *= 0.9F, z -= 0.03F) {
                TextureAtlasSprite s = fire[i % 2];
                boolean turned = i / 2 % 2 == 0;
                float u0 = turned ? s.getU1() : s.getU0(), u1 = turned ? s.getU0() : s.getU1();
                corner(at, buffer, -r, y, z, u1, s.getV1());
                corner(at, buffer, r, y, z, u0, s.getV1());
                corner(at, buffer, r, y + 1.4F, z, u0, s.getV0());
                corner(at, buffer, -r, y + 1.4F, z, u1, s.getV0());
            }
        });
        pose.popPose();
    }

    private static void corner(PoseStack.Pose at, VertexConsumer buffer, float x, float y, float z, float u, float v) {
        buffer.addVertex(at, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(at, 0, 1, 0);
    }
}
