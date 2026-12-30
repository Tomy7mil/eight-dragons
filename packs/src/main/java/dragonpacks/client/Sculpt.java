package dragonpacks.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragonpacks.DragonPacks;
import dragonpacks.Pack;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Model of a worn pack, carved out of tiny coloured cubes by tools/pack_art: assets/dragon_packs/sculpts/&lt;pack&gt;.json.
 * Only the outer faces are stored, already joined to big rectangles.
 */
final class Sculpt {
    static final Identifier WHITE = DragonPacks.id("textures/worn/white.png");
    /** the coordinates of the files are eighths of a pixel */
    private static final float UNIT = 1 / 8F / 16F;
    /** every face reaches a hair over its edges: where a big one meets two small ones, light would shine through the seam */
    private static final float SEAM = 0.0006F;
    private static final int STRIDE = 8, FULL_BRIGHT = 0xF000F0, GLOWS = 1, DYED = 2;

    /** How a part hangs together with the rest. STRAPS go around the body, all others hang from it. */
    enum Motion {
        STRAPS, PACK, SWING, JAW, FLOAT, SPIN
    }

    /** @param reach how far it swings; a halo is a soft light at a point: x, y, z, size, colour */
    record Part(Motion motion, Vector3f pivot, float reach, int[] quads, float @Nullable [] halo) {
    }

    private static final Map<String, List<Part>> LOADED = new HashMap<>();

    private Sculpt() {
    }

    /** All of them, when the resources come: nothing is read while somebody is drawn. */
    static void load(ResourceManager resources) {
        LOADED.clear();
        for (Pack pack : Pack.ALL) LOADED.put(pack.id(), read(resources, pack.id()));
    }

    static List<Part> of(String pack) {
        return LOADED.getOrDefault(pack, List.of());
    }

    private static List<Part> read(ResourceManager resources, String pack) {
        List<Part> parts = new ArrayList<>();
        try (Reader reader = resources.openAsReader(DragonPacks.id("sculpts/" + pack + ".json"))) {
            for (JsonElement element : JsonParser.parseReader(reader).getAsJsonArray()) {
                JsonObject json = element.getAsJsonObject();
                JsonArray quads = json.getAsJsonArray("quads");
                int[] numbers = new int[quads.size()];
                for (int i = 0; i < numbers.length; i++) numbers[i] = quads.get(i).getAsInt();
                parts.add(new Part(Motion.valueOf(json.get("motion").getAsString()), new Vector3f(floats(json.getAsJsonArray("pivot"))).div(16), json.has("reach") ? json.get("reach").getAsFloat() : 1, numbers, json.has("halo") ? floats(json.getAsJsonArray("halo")) : null));
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().error("The pack {} has no sculpt and will not be seen", pack, e);
        }
        return parts;
    }

    private static float[] floats(JsonArray array) {
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) out[i] = array.get(i).getAsFloat();
        return out;
    }

    /** Grey parts take the colour of the dye: what is light in them stays light. */
    private static int dye(int grey, int dye) {
        float v = (grey & 255) / 150F, white = Math.max(0, v - 1) * 0.55F;
        v = Math.min(v, 1.12F);
        int r = (int) (ARGB.red(dye) * v + 255 * white), g = (int) (ARGB.green(dye) * v + 255 * white), b = (int) (ARGB.blue(dye) * v + 255 * white);
        return 0xFF000000 | Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
    }

    /**
     * @param dye   colour of the parts that can be dyed
     * @param pulse how bright what glows is now
     * @param joint bends what is past it, in the space of the body
     */
    static void draw(PoseStack.Pose pose, VertexConsumer buffer, int[] quads, int dye, float pulse, @Nullable Joint joint, @Nullable Matrix4f limb, int light, int overlay) {
        Matrix4f toLimb = joint == null ? null : new Matrix4f(limb).invert().mul(pose.pose());
        // only scaled on the way to the body, so the height of the joint is the same for the whole part
        float at = joint == null ? 0 : (joint.at() - toLimb.m31()) / toLimb.m11();
        Vector3f p = new Vector3f(), n = new Vector3f();
        int lastFace = -1;
        for (int i = 0; i < quads.length; i += STRIDE) {
            Direction face = Direction.from3DDataValue(quads[i]);
            Direction.Axis axis = face.getAxis();
            float x = quads[i + 1] * UNIT, y = quads[i + 2] * UNIT, z = quads[i + 3] * UNIT, w = quads[i + 4] * UNIT, h = quads[i + 5] * UNIT;
            int flags = quads[i + 7], color = (flags & DYED) != 0 ? dye(quads[i + 6], dye) : 0xFF000000 | quads[i + 6], lit = (flags & GLOWS) != 0 ? FULL_BRIGHT : light;
            if ((flags & GLOWS) != 0 && pulse != 1) color = ARGB.scaleRGB(color, pulse);
            boolean flat = axis == Direction.Axis.Y, cut = joint != null && !flat && y < at - 1.0E-4F && y + h > at + 1.0E-4F;
            // over a chest that is no box a long strap has to give way in many places
            boolean soft = joint != null && joint.shape() != null && !flat;
            int above = !soft ? 1 : Math.clamp((int) Math.ceil((cut ? at - y : h) * 16 / 1.5F), 1, 10), pieces = !cut ? above : above + (!soft ? 1 : Math.clamp((int) Math.ceil((y + h - at) * 16 / 1.5F), 1, 10));
            for (int piece = 0; piece < pieces; piece++) {
                boolean past = piece >= above;
                float high = !cut ? h / pieces : past ? (y + h - at) / (pieces - above) : (at - y) / above, top = past ? at + (piece - above) * high : y + piece * high;
                if (joint != null || lastFace != quads[i]) {
                    n.set(face.getStepX(), face.getStepY(), face.getStepZ());
                    if (joint != null && top + (flat ? 0 : high / 2) > at) n.rotateX(joint.angle());
                    pose.transformNormal(n.x, n.y, n.z, n);
                    lastFace = quads[i];
                }
                for (int k = 0; k < 4; k++) {
                    float a = k == 1 || k == 2 ? w + SEAM : -SEAM, b = k >= 2 ? high + SEAM : -SEAM;
                    switch (axis) {
                        case X -> p.set(x, top + b, z + a);
                        case Y -> p.set(x + a, y, z + b);
                        case Z -> p.set(x + a, top + b, z);
                    }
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
