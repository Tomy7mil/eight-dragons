package dragonheroes.client.body;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragonheroes.DragonHeroes;
import dragonheroes.Look;
import dragonheroes.Mix;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What one shape of a lineage adds to the body: joints made of small cubes, carved by tools/hero_art into assets/dragon_heroes/parts/&lt;race&gt;_&lt;shape&gt;.json.
 * Everything that is drawn is worked out once, when the file is read.
 */
final class Anatomy {
    private static final int FULL_BRIGHT = 0xF000F0, STRIDE = 11;
    /** the coordinates of the files are eighths of a pixel */
    private static final float UNIT = 1 / 8F / 16F;

    enum Bone {
        HEAD, BODY, RIGHT_ARM, LEFT_ARM, RIGHT_LEG, LEFT_LEG;

        final String part = this.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** How a joint moves; those with a chain follow each other. */
    enum Kind {
        STATIC, TAIL(true), CLOTH(true), HANG(true), EAR, FIN, WING, FLAME, FLOAT, SWAY;

        final boolean chain;

        Kind() {
            this(false);
        }

        Kind(boolean chain) {
            this.chain = chain;
        }
    }

    /** Corners ready to be drawn: x y z u v of four of them for each face. */
    record Mesh(float[] corners, byte[] faces, boolean[] glows) {
        /** @param solid closed all around: what looks away from the camera is left out, which is half of everything */
        void draw(Matrix4f m, VertexConsumer buffer, int light, int overlay, int color, int shine, boolean solid) {
            float[] n = new float[18];
            Vector3f v = new Vector3f();
            for (Direction d : Direction.values()) {
                m.transformDirection(v.set(d.getStepX(), d.getStepY(), d.getStepZ())).normalize();
                int k = d.get3DDataValue() * 3;
                n[k] = v.x;
                n[k + 1] = v.y;
                n[k + 2] = v.z;
            }
            float ax = m.m00(), ay = m.m01(), az = m.m02(), bx = m.m10(), by = m.m11(), bz = m.m12(), cx = m.m20(), cy = m.m21(), cz = m.m22(), dx = m.m30(), dy = m.m31(), dz = m.m32();
            float[] c = this.corners;
            // the camera is at the origin; pictures in screens are far bigger and are seen from no point at all
            boolean seen = solid && ax * ax + ay * ay + az * az < 16;
            Vector3f eye = seen ? new Matrix4f(m).invertAffine().getTranslation(v) : v;
            for (int q = 0, i = 0; q < this.faces.length; q++) {
                int face = this.faces[q];
                if (seen) {
                    float past = face < 2 ? eye.y - c[i + 1] : face < 4 ? eye.z - c[i + 2] : eye.x - c[i];
                    if ((face & 1) == 0 ? past > 0 : past < 0) {
                        i += 20;
                        continue;
                    }
                }
                int k = face * 3, lit = this.glows[q] ? FULL_BRIGHT : light, tint = this.glows[q] ? shine : color;
                for (int e = i + 20; i < e; i += 5) {
                    float x = c[i], y = c[i + 1], z = c[i + 2];
                    buffer.addVertex(ax * x + bx * y + cx * z + dx, ay * x + by * y + cy * z + dy, az * x + bz * y + cz * z + dz, tint, c[i + 3], c[i + 4], overlay, lit, n[k], n[k + 1], n[k + 2]);
                }
            }
        }
    }

    /**
     * @param parent joint that it hangs from, or -1 for the bone itself
     * @param side   1 on the left, -1 on the right, 0 in the middle
     * @param rot    degrees at rest
     * @param push   pixels that it moves away when armour covers the bone
     * @param grow   times that it gets bigger around the bone then, or null
     */
    record Joint(Bone bone, Kind kind, int parent, int side, float[] pivot, float[] rot, int i, int n, float wag, float amp, float swing, float lag, float speed, float curl, float phase, String by, boolean front, boolean hide,
                 float @Nullable [] push, float @Nullable [] grow, float @Nullable [] fold, float @Nullable [] open, float @Nullable [] beat, @Nullable Mesh solid, @Nullable Mesh clear) {
    }

    private static final Map<String, Anatomy> LOADED = new HashMap<>();

    final Joint[] joints;
    /** what each joint, with all that hangs from it, says of the lineage */
    final Mix.Trait[] traits;
    final boolean clear;

    private Anatomy(List<Joint> joints) {
        this.joints = joints.toArray(Joint[]::new);
        this.traits = new Mix.Trait[this.joints.length];
        for (int k = 0; k < this.traits.length; k++) {
            Joint j = this.joints[k];
            this.traits[k] = j.parent >= 0 ? this.traits[j.parent] : switch (j.bone) {
                case HEAD -> j.kind == Kind.EAR || j.kind == Kind.FIN ? Mix.Trait.EARS : Mix.Trait.HEAD;
                case BODY -> j.kind == Kind.TAIL ? Mix.Trait.TAIL : j.kind == Kind.WING ? Mix.Trait.WINGS : Mix.Trait.BODY;
                default -> Mix.Trait.ARMS;
            };
        }
        this.clear = joints.stream().anyMatch(j -> j.clear != null);
    }

    static void forget() {
        LOADED.clear();
    }

    static String name(Look look) {
        return look.race().id() + "_" + look.shape();
    }

    static Anatomy of(Look look) {
        return LOADED.computeIfAbsent(name(look), Anatomy::load);
    }

    private static Anatomy load(String name) {
        List<Joint> joints = new ArrayList<>();
        var resource = Minecraft.getInstance().getResourceManager().getResource(DragonHeroes.id("parts/" + name + ".json"));
        if (resource.isEmpty()) return new Anatomy(joints);
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject file = JsonParser.parseReader(reader).getAsJsonObject();
            float[] size = floats(file, "size");
            for (JsonElement element : file.getAsJsonArray("joints")) {
                JsonObject j = element.getAsJsonObject();
                int[] quads = new int[j.getAsJsonArray("quads").size()];
                for (int i = 0; i < quads.length; i++) quads[i] = j.getAsJsonArray("quads").get(i).getAsInt();
                float[] pivot = floats(j, "pivot");
                joints.add(new Joint(Bone.valueOf(j.get("bone").getAsString()), Kind.valueOf(j.get("kind").getAsString()), (int) number(j, "parent", -1), (int) number(j, "side", 0), pivot, floats(j, "rot"),
                        (int) number(j, "i", 0), (int) number(j, "n", 1), number(j, "wag", 6), number(j, "amp", 1), number(j, "swing", 1), number(j, "lag", 0), number(j, "speed", 1), number(j, "curl", 0), number(j, "phase", 0),
                        j.has("by") ? j.get("by").getAsString() : "", j.has("front"), j.has("hide"), floats(j, "push"), floats(j, "grow"), floats(j, "fold"), floats(j, "open"), floats(j, "beat"),
                        mesh(quads, size, false), mesh(quads, size, true)));
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().error("Broken parts of the lineage {}", name, e);
        }
        return new Anatomy(joints);
    }

    private static float number(JsonObject json, String key, float other) {
        return json.has(key) ? json.get(key).getAsFloat() : other;
    }

    private static float @Nullable [] floats(JsonObject json, String key) {
        if (!json.has(key)) return null;
        JsonArray array = json.getAsJsonArray(key);
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) out[i] = array.get(i).getAsFloat();
        return out;
    }

    /** @param quads face, x, y, z, width, height, u, v, their extent, 1 if it glows + 2 if one can see through it */
    @Nullable
    private static Mesh mesh(int[] quads, float[] size, boolean clear) {
        int count = 0;
        for (int i = 0; i < quads.length; i += STRIDE) if ((quads[i + 10] & 2) != 0 == clear) count++;
        if (count == 0) return null;
        float[] corners = new float[count * 20];
        byte[] faces = new byte[count];
        boolean[] glows = new boolean[count];
        int q = 0, c = 0;
        for (int i = 0; i < quads.length; i += STRIDE) {
            if ((quads[i + 10] & 2) != 0 != clear) continue;
            Direction face = Direction.from3DDataValue(quads[i]);
            float x = quads[i + 1] * UNIT, y = quads[i + 2] * UNIT, z = quads[i + 3] * UNIT, w = quads[i + 4] * UNIT, h = quads[i + 5] * UNIT;
            // a bit inside, so that the neighbours in the picture never show
            float in = 0.03F, u0 = quads[i + 6] + Math.signum(quads[i + 8]) * in, u1 = quads[i + 6] + quads[i + 8] - Math.signum(quads[i + 8]) * in, v0 = quads[i + 7] + in, v1 = quads[i + 7] + quads[i + 9] - in;
            faces[q] = (byte) quads[i];
            glows[q++] = (quads[i + 10] & 1) != 0;
            for (int k = 0; k < 4; k++) {
                boolean a = k == 1 || k == 2, b = k >= 2;
                corners[c++] = face.getAxis() == Direction.Axis.X || !a ? x : x + w;
                corners[c++] = face.getAxis() == Direction.Axis.Y || !b ? y : y + h;
                corners[c++] = face.getAxis() == Direction.Axis.X && a ? z + w : face.getAxis() == Direction.Axis.Y && b ? z + h : z;
                corners[c++] = (a ? u1 : u0) / size[0];
                corners[c++] = (b ? v1 : v0) / size[1];
            }
        }
        return new Mesh(corners, faces, glows);
    }
}
