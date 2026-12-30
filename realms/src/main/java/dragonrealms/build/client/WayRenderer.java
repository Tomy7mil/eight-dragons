package dragonrealms.build.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dragonrealms.DragonRealms;
import dragonrealms.build.WayBlock;
import dragonrealms.build.WayEntity;
import dragonrealms.build.Ways;
import dragonrealms.realm.Realm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Writes on the signs and paints their pictures; the wood is part of the blocks. */
public final class WayRenderer implements BlockEntityRenderer<WayEntity, WayRenderer.State> {
    private static final int INK = 0xFF2E1D12, RED = 0xFF7E1616, GOLD = 0xFF7A4A08;
    private static final Identifier ARM = DragonRealms.id("textures/block/way/arm.png");
    /** length and breadth of an arm, and from one to the next */
    private static final float LONG = 1.9F, HIGH = 0.4F, STEP = 0.44F;

    enum What {NOTHING, NOTICE, CITY, POST, TRADE, TAVERN, PLATE}

    /** @param row from the top */
    record Arm(String icon, Component text, float turn, int row) {
    }

    public static final class State extends BlockEntityRenderState {
        What what = What.NOTHING;
        float yaw;
        String icon = "";
        List<Component> lines = List.of();
        List<Arm> arms = List.of();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WayEntity way, State state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(way, state, partial, camera, breaking);
        var block = way.getBlockState();
        state.yaw = block.getValue(WayBlock.FACING).toYRot();
        state.arms = List.of();
        state.lines = List.of();
        state.icon = way.text();
        state.what = block.is(Ways.NOTICE_BOARD) ? What.NOTICE : block.is(Ways.CITY_BOARD) ? What.CITY : block.is(Ways.SIGNPOST) ? What.POST : block.is(Ways.TRADE_SIGN) ? What.TRADE : block.is(Ways.TAVERN_SIGN) ? What.TAVERN : What.PLATE;
        switch (state.what) {
            case NOTICE -> state.lines = List.of(Component.translatable("way.dragon_realms.notice"));
            case CITY -> {
                Realm realm = way.realm();
                if (realm == null) return;
                state.icon = "temple_" + realm.faith().id();
                String of = realm.kind() == dragonrealms.realm.Kind.KINGDOM ? "kingdom" : realm.kind().id() + "_" + (realm.kind() == dragonrealms.realm.Kind.CITY ? realm.faith().id() : realm.race().id());
                List<Component> lines = new ArrayList<>(List.of(Component.literal(realm.name()), Component.translatable("structure.dragon_realms." + of)));
                for (int i = 1; Language.getInstance().has("way.dragon_realms." + way.text() + "." + i); i++) lines.add(Component.translatable("way.dragon_realms." + way.text() + "." + i));
                state.lines = lines;
            }
            case POST -> state.arms = arms(way);
            case TRADE -> state.lines = List.of(name("building", way.text()));
            case TAVERN -> state.lines = List.of(name("building", "tavern"), Component.translatable("way.dragon_realms.beds"));
            case PLATE -> {
                List<Component> lines = new ArrayList<>();
                state.icon = way.text().equals("private") ? "private" : "closed";
                if (way.text().startsWith("sale:") || way.text().startsWith("home:")) {
                    String[] parts = way.text().split(":", 3);
                    state.icon = "bed";
                    state.lines = parts[0].equals("sale") ? List.of(Component.translatable("way.dragon_realms.sale")) : List.of(Component.translatable("way.dragon_realms.home"), Component.literal(parts.length > 2 ? parts[2] : ""));
                    return;
                }
                for (String line : Component.translatable("way.dragon_realms." + way.text()).getString().split("\\|")) lines.add(Component.literal(line));
                state.lines = lines;
            }
            default -> {
            }
        }
    }

    private static Component name(String group, String id) {
        String key = group + ".dragon_realms." + (id.startsWith("temple_") ? "temple" : id);
        return Component.translatable(Language.getInstance().has(key) ? key : "building.dragon_realms." + (id.startsWith("temple_") ? "temple" : id));
    }

    /** two arms share a height if they do not point to the same side */
    private static List<Arm> arms(WayEntity way) {
        List<Arm> arms = new ArrayList<>();
        for (var arm : way.arms()) {
            int row = 0;
            while (true) {
                int now = row;
                if (arms.stream().noneMatch(a -> a.row == now && Math.abs(Mth.wrapDegrees(a.turn - arm.turn())) < 80)) break;
                row++;
            }
            if (row >= 6) continue;
            if (arm.to().startsWith("realm:")) {
                String[] parts = arm.to().split(":", 3);
                arms.add(new Arm("palace", Component.translatable("way.dragon_realms.realm", parts[2], parts[1]), arm.turn(), row));
            } else arms.add(new Arm(arm.to().startsWith("road_") ? "road" : arm.to(), name("way", arm.to()), arm.turn(), row));
        }
        return arms;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.what == What.NOTHING) return;
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        if (state.what == What.POST) {
            for (Arm arm : state.arms) this.arm(arm, pose, collector, light);
            pose.popPose();
            return;
        }
        // from now on the front looks to the south
        pose.rotate(Axis.YP.rotationDegrees(-state.yaw));
        switch (state.what) {
            case NOTICE -> {
                pose.translate(0, 0, 1.6F / 16 + 0.13);
                this.text(pose, collector, state.lines.getFirst(), 0, 1.62F, 1.9F, 0.011F, 0xFFF0DCB0, light);
            }
            case CITY -> {
                pose.translate(0, 0, 1 / 16F + 0.006);
                if (state.lines.isEmpty()) break;
                this.icon(pose, collector, state.icon, -0.95F, 1.37F, 0.23F, light);
                this.icon(pose, collector, state.icon, 0.95F, 1.37F, 0.23F, light);
                this.text(pose, collector, state.lines.get(0), 0, 1.40F, 1.38F, 0.0235F, INK, light);
                this.text(pose, collector, state.lines.get(1), 0, 1.17F, 1.38F, 0.0135F, GOLD, light);
                float y = 0.965F;
                for (int i = 2; i < state.lines.size(); i++, y -= 0.17F) this.text(pose, collector, state.lines.get(i), 0, y, 2.1F, 0.0135F, i == 2 ? RED : INK, light);
            }
            case TRADE -> {
                for (int side = -1; side <= 1; side += 2) {
                    pose.pushPose();
                    pose.translate(side * (0.75 / 16 + 0.006), 0, 11.5F / 16 - 0.5);
                    pose.rotate(Axis.YP.rotationDegrees(side * 90));
                    this.icon(pose, collector, state.icon, 0, 8.1F / 16, 0.245F, light);
                    this.text(pose, collector, state.lines.getFirst(), 0, 2.4F / 16, 1.08F, 0.0195F, INK, light);
                    pose.popPose();
                }
            }
            case TAVERN -> {
                int bright = net.minecraft.util.LightCoordsUtil.FULL_BRIGHT;
                for (int side = -1; side <= 1; side += 2) {
                    pose.pushPose();
                    pose.translate(side * (1 / 16F + 0.006), 0, 0.5);
                    pose.rotate(Axis.YP.rotationDegrees(side * 90));
                    this.icon(pose, collector, "tavern", -0.37F, 0.24F, 0.36F, bright);
                    this.icon(pose, collector, "bed", 0.37F, 0.22F, 0.36F, bright);
                    this.text(pose, collector, state.lines.get(0), 0, -0.32F, 1.4F, 0.034F, INK, bright);
                    this.text(pose, collector, state.lines.get(1), 0, -0.66F, 1.4F, 0.017F, RED, bright);
                    pose.popPose();
                }
            }
            case PLATE -> {
                pose.translate(0, 0, 1 / 16F - 0.5 + 0.006);
                this.icon(pose, collector, state.icon, -0.3F, 0.5F, 0.15F, light);
                float y = 0.5F + (state.lines.size() - 1) * 0.065F;
                for (Component line : state.lines) {
                    this.text(pose, collector, line, 0.13F, y, 0.58F, 0.0125F, RED, light);
                    y -= 0.13F;
                }
            }
            default -> {
            }
        }
        pose.popPose();
    }

    /** @param x of its middle @param y of its middle @param wide at most @param size of a pixel at most */
    private void text(PoseStack pose, SubmitNodeCollector collector, Component text, float x, float y, float wide, float size, int color, int light) {
        Font font = Minecraft.getInstance().font;
        var line = text.getVisualOrderText();
        float s = Math.min(size, wide / Math.max(1, font.width(line)));
        pose.pushPose();
        pose.translate(x, y + s * 3.8F, 0.004);
        pose.scale(s, -s, s);
        collector.submitText(pose, -font.width(line) / 2F, 0, line, false, Font.DisplayMode.POLYGON_OFFSET, light, color, 0, 0);
        pose.popPose();
    }

    /** @param r half of its breadth */
    private void icon(PoseStack pose, SubmitNodeCollector collector, String icon, float x, float y, float r, int light) {
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(DragonRealms.id("textures/block/way/icon/" + icon + ".png")), (p, buffer) -> quad(p, buffer, x - r, y - r, x + r, y + r, 0, 0, 0, 1, 1, light, 1));
    }

    private static void quad(PoseStack.Pose p, VertexConsumer buffer, float x0, float y0, float x1, float y1, float z, float u0, float v0, float u1, float v1, int light, int face) {
        float[][] corners = {{x0, y0, u0, v1}, {x1, y0, u1, v1}, {x1, y1, u1, v0}, {x0, y1, u0, v0}};
        for (int i = 0; i < 4; i++) {
            float[] c = corners[face > 0 ? i : 3 - i];
            buffer.addVertex(p, c[0], c[1], z).setColor(-1).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, face);
        }
    }

    private void arm(Arm arm, PoseStack pose, SubmitNodeCollector collector, int light) {
        float y = 0.74F - arm.row * STEP, thick = 0.035F, u = 48 / 64F, v = 11 / 16F, from = 0.05F;
        pose.pushPose();
        pose.translate(0, y, 0);
        pose.rotate(Axis.YP.rotationDegrees(-(arm.turn + 90)));
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(ARM), (p, buffer) -> {
            float h = HIGH / 2;
            quad(p, buffer, from, -h, from + LONG, h, thick, 0, 0, u, v, light, 1);
            quad(p, buffer, from, -h, from + LONG, h, -thick, 0, 0, u, v, light, -1);
            // the edges above and below, and those of the tip
            float body = LONG * 42 / 48F;
            float[][] rim = {{from, h, from + body, h}, {from + body, h, from + LONG, 0}, {from + LONG, 0, from + body, -h}, {from + body, -h, from, -h}};
            for (float[] r : rim) {
                float nx = r[3] - r[1], ny = r[0] - r[2], n = Mth.sqrt(nx * nx + ny * ny);
                float[][] c = {{r[0], r[1], -thick, 0, 13}, {r[0], r[1], thick, 0, 15}, {r[2], r[3], thick, 60, 15}, {r[2], r[3], -thick, 60, 13}};
                for (float[] q : c) buffer.addVertex(p, q[0], q[1], q[2]).setColor(-1).setUv(q[3] / 64, q[4] / 16).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, -nx / n, -ny / n, 0);
            }
        });
        for (int side = 0; side < 2; side++) {
            pose.pushPose();
            // the other side is read from the tip to the post
            if (side == 1) pose.rotate(Axis.YP.rotationDegrees(180));
            pose.translate(0, 0, thick + 0.004);
            float s = side == 0 ? 1 : -1;
            this.icon(pose, collector, arm.icon, s * (from + 0.27F), 0, 0.155F, light);
            this.text(pose, collector, arm.text, s * (from + 0.47F + 0.58F), 0, 1.16F, 0.0215F, INK, light);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(WayEntity way) {
        return new AABB(way.getBlockPos()).inflate(2);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
