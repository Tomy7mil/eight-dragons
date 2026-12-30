package dragonrelics.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragonrelics.DragonRelics;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Model of a worn relic, carved out of tiny coloured cubes by tools/relic_art: assets/dragon_relics/sculpts/&lt;relic&gt;.json.
 * Only the outer faces are stored, already joined to big rectangles, for each bone of the body.
 */
final class Sculpt {
    static final Identifier WHITE = DragonRelics.id("textures/worn/white.png");
    /** the coordinates of the files are eighths of a pixel */
    private static final float UNIT = 1 / 8F / 16F;
    private static final int STRIDE = 8, FULL_BRIGHT = 0xF000F0;

    enum Bone {
        HEAD, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG
    }

    enum Motion {
        NONE, BOB, SPIN, FLAP
    }

    /** @param quads face, x, y, z, width, height, colour, glows? */
    record Part(Bone bone, Motion motion, Vector3f pivot, int[] quads) {
    }

    private static final Map<String, List<Part>> LOADED = new HashMap<>();

    private Sculpt() {
    }

    static void forget() {
        LOADED.clear();
    }

    static List<Part> of(String relic) {
        return LOADED.computeIfAbsent(relic, Sculpt::load);
    }

    /** Upper and lower end of what a relic has on a bone, in units of the model, or null. What turns or hovers does not count. */
    static float @Nullable [] reach(String relic, Bone bone) {
        float from = Float.MAX_VALUE, to = -Float.MAX_VALUE;
        for (Part part : of(relic)) {
            if (part.bone != bone || part.motion != Motion.NONE) continue;
            for (int i = 0; i < part.quads.length; i += STRIDE) {
                from = Math.min(from, part.quads[i + 2] / 8F);
                to = Math.max(to, (part.quads[i + 2] + (part.quads[i] < 2 ? 0 : part.quads[i + 5])) / 8F);
            }
        }
        return from > to ? null : new float[]{from, to};
    }

    /** How wide and deep a relic for the right arm is between two heights, from the middle of the arm. */
    static Under.Size size(String relic, float from, float to) {
        List<Float> wide = new ArrayList<>(), deep = new ArrayList<>();
        float middle = Snug.middle(Bone.RIGHT_ARM);
        for (Part part : of(relic)) {
            if (part.bone != Bone.RIGHT_ARM || part.motion != Motion.NONE) continue;
            int[] q = part.quads;
            for (int i = 0; i < q.length; i += STRIDE) {
                if (q[i] < 2) continue;
                boolean across = q[i] >= 4;
                float at = (across ? q[i + 1] : q[i + 3]) / 8F - (across ? middle : 0), top = Math.max(from, q[i + 2] / 8F), end = Math.min(to, (q[i + 2] + q[i + 5]) / 8F);
                // only what looks outwards
                if (end <= top || at * (q[i] % 2 == 0 ? -1 : 1) <= 0) continue;
                for (int n = Math.max(1, Math.round((end - top) * q[i + 4] / 8F * 4)); n > 0; n--) (across ? wide : deep).add(Math.abs(at));
            }
        }
        return new Under.Size(Under.most(wide), Under.most(deep));
    }

    private static List<Part> load(String relic) {
        List<Part> parts = new ArrayList<>();
        var resource = Minecraft.getInstance().getResourceManager().getResource(DragonRelics.id("sculpts/" + relic + ".json"));
        if (resource.isEmpty()) return parts;
        try (Reader reader = resource.get().openAsReader()) {
            for (JsonElement element : JsonParser.parseReader(reader).getAsJsonArray()) {
                JsonObject json = element.getAsJsonObject();
                JsonArray data = json.getAsJsonArray("quads"), pivot = json.getAsJsonArray("pivot");
                int[] quads = new int[data.size()];
                for (int i = 0; i < quads.length; i++) quads[i] = data.get(i).getAsInt();
                parts.add(new Part(Bone.valueOf(json.get("bone").getAsString()), json.has("motion") ? Motion.valueOf(json.get("motion").getAsString()) : Motion.NONE,
                        pivot == null ? new Vector3f() : new Vector3f(pivot.get(0).getAsFloat(), pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat()).div(16), quads));
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().error("Broken sculpt of the relic {}", relic, e);
        }
        return parts;
    }

    /**
     * @param mirror for the other arm
     * @param joint  bends what is past it, in the space of the limb
     */
    static void draw(PoseStack.Pose pose, VertexConsumer buffer, int[] quads, boolean mirror, @Nullable Joint joint, @Nullable Matrix4f limb, int light, int overlay) {
        draw(pose, buffer, quads, mirror, null, joint, limb, light, overlay);
    }

    /** @param snug lays every corner on what is worn under it, or null */
    static void draw(PoseStack.Pose pose, VertexConsumer buffer, int[] quads, boolean mirror, @Nullable Snug snug, @Nullable Joint joint, @Nullable Matrix4f limb, int light, int overlay) {
        Matrix4f toLimb = joint == null ? null : new Matrix4f(limb).invert().mul(pose.pose());
        // only turned around the vertical and scaled on the way to the limb, so the height of the joint is the same for the whole part
        float at = joint == null ? 0 : (joint.at() - toLimb.m31()) / toLimb.m11();
        if (joint != null && snug != null) at = snug.before(at * 16) / 16;
        Vector3f p = new Vector3f(), n = new Vector3f();
        for (int i = 0; i < quads.length; i += STRIDE) {
            Direction face = Direction.from3DDataValue(quads[i]);
            float x = quads[i + 1] * UNIT, y = quads[i + 2] * UNIT, z = quads[i + 3] * UNIT, w = quads[i + 4] * UNIT, h = quads[i + 5] * UNIT;
            int color = 0xFF000000 | quads[i + 6], lit = quads[i + 7] != 0 ? FULL_BRIGHT : light;
            boolean flat = face.getAxis() == Direction.Axis.Y, cut = joint != null && !flat && y < at - 1.0E-4F && y + h > at + 1.0E-4F;
            for (int piece = 0; piece < (cut ? 2 : 1); piece++) {
                float top = piece == 1 ? at : y, high = !cut ? h : piece == 0 ? at - y : y + h - at;
                n.set(face.getStepX() * (mirror ? -1 : 1), face.getStepY(), face.getStepZ());
                if (joint != null && top + (flat ? 0 : high / 2) > at) n.rotateX(joint.angle());
                pose.transformNormal(n.x, n.y, n.z, n);
                for (int k = 0; k < 4; k++) {
                    float a = k == 1 || k == 2 ? w : 0, b = k >= 2 ? high : 0;
                    float px = face.getAxis() == Direction.Axis.X ? x : x + a;
                    p.set(mirror ? -px : px, flat ? y : top + b, switch (face.getAxis()) {
                        case X -> z + a;
                        case Y -> z + b;
                        case Z -> z;
                    });
                    if (snug != null) snug.lay(p);
                    if (joint == null) pose.pose().transformPosition(p);
                    else {
                        joint.bend(toLimb.transformPosition(p));
                        limb.transformPosition(p);
                    }
                    buffer.addVertex(p.x, p.y, p.z).setColor(color).setUv(0.5F, 0.5F).setOverlay(overlay).setLight(lit).setNormal(n.x, n.y, n.z);
                }
            }
        }
    }
}
