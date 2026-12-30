package olympus.rig;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import olympus.Olympus;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bones, boxes and moves of a creature, made by tools/olympus_art. The server reads it too, to know how long every move takes.
 * The rigs of another mod are called "its_id:name", once it has said with {@link #home} where they are.
 */
public final class Rig {
    /** @param offset from the parent bone, in the coordinates of the game's models; @param boxes u v x y z w h d and how much it grows on each axis */
    public record Bone(String name, int parent, float[] offset, float[] turn, List<float[]> boxes) {
    }

    /** keys: time, x, y, z; ease: s smooth, i slow start, o slow end, l straight, h hold, c curve */
    private record Channel(int bone, int kind, float[][] keys, char[] ease) {
    }

    public static final class Move {
        public final String name;
        public final float length;
        public final boolean loop, hold;
        private final Channel[] channels;
        private final boolean[] moved;

        private Move(String name, float length, boolean loop, boolean hold, Channel[] channels, int bones) {
            this.name = name;
            this.length = length;
            this.loop = loop;
            this.hold = hold;
            this.channels = channels;
            this.moved = new boolean[bones];
            for (Channel c : channels) this.moved[c.bone] = true;
        }

        public boolean moves(int bone) {
            return this.moved[bone];
        }

        /** Adds the pose at a time to {@code out}, nine numbers for every bone: turn in degrees, place and growth. */
        public void sample(float time, float weight, float[] out) {
            if (this.loop) time = ((time % this.length) + this.length) % this.length;
            for (Channel c : this.channels) {
                int o = c.bone * 9 + c.kind * 3;
                float rest = c.kind == 2 ? 1 : 0;
                float[][] keys = c.keys;
                int n = keys.length, next = 0;
                while (next < n && keys[next][0] < time) next++;
                if (next == 0 || next == n) {
                    float[] k = keys[next == 0 ? 0 : n - 1];
                    for (int i = 0; i < 3; i++) out[o + i] += (k[i + 1] - rest) * weight;
                    continue;
                }
                float[] a = keys[next - 1], b = keys[next];
                float x = (time - a[0]) / Math.max(1.0E-4F, b[0] - a[0]);
                if (c.ease[next] == 'c') {
                    float[] p = next > 1 ? keys[next - 2] : this.loop ? keys[n - 2] : a, q = next + 1 < n ? keys[next + 1] : this.loop ? keys[1] : b;
                    for (int i = 1; i < 4; i++)
                        out[o + i - 1] += (0.5F * (2 * a[i] + (b[i] - p[i]) * x + (2 * p[i] - 5 * a[i] + 4 * b[i] - q[i]) * x * x + (3 * a[i] - p[i] - 3 * b[i] + q[i]) * x * x * x) - rest) * weight;
                    continue;
                }
                x = switch (c.ease[next]) {
                    case 's' -> x * x * (3 - 2 * x);
                    case 'i' -> x * x * x;
                    case 'o' -> 1 - (1 - x) * (1 - x) * (1 - x);
                    case 'h' -> 0;
                    default -> x;
                };
                for (int i = 0; i < 3; i++) out[o + i] += (a[i + 1] + (b[i + 1] - a[i + 1]) * x - rest) * weight;
            }
        }
    }

    private static final Map<String, Rig> ALL = new ConcurrentHashMap<>();
    private static final Map<String, Class<?>> HOMES = new ConcurrentHashMap<>(Map.of(Olympus.ID, Rig.class));

    public final String name;
    public final int width, height;
    public final float scale;
    public final boolean glows;
    /** seen in a mirror: a rig whose name ends with ~ is the other one with left and right exchanged */
    public final boolean mirrored;
    public final List<Bone> bones = new ArrayList<>();
    /** cloaks, beards and chains: bones that swing after the body, and how much. Empty for most */
    public final Map<Integer, Float> hanging = new HashMap<>();
    private final Map<String, Integer> index = new HashMap<>();
    private final Map<String, Move> moves = new HashMap<>();
    /** of the moves, always in the same order */
    public final List<String> names;

    private Rig(String name) {
        this.name = name;
        this.mirrored = name.endsWith("~");
        float turned = this.mirrored ? -1 : 1;
        Identifier file = this.asset("rigs/", ".json");
        JsonObject json;
        try (InputStream in = HOMES.get(file.getNamespace()).getResourceAsStream("/assets/" + file.getNamespace() + "/" + file.getPath())) {
            if (in == null) throw new IllegalStateException("No rig " + name);
            json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        this.width = json.getAsJsonArray("tex").get(0).getAsInt();
        this.height = json.getAsJsonArray("tex").get(1).getAsInt();
        this.scale = json.get("scale").getAsFloat();
        this.glows = json.get("glow").getAsBoolean();
        for (JsonElement e : json.getAsJsonArray("bones")) {
            JsonObject b = e.getAsJsonObject();
            List<float[]> boxes = new ArrayList<>();
            if (b.has("c")) for (JsonElement c : b.getAsJsonArray("c")) {
                float[] box = numbers(c.getAsJsonArray(), 0);
                if (this.mirrored) box[2] = -box[2] - box[5];
                boxes.add(box);
            }
            float[] offset = numbers(b.getAsJsonArray("o"), 0), turn = b.has("r") ? numbers(b.getAsJsonArray("r"), 0) : new float[3];
            offset[0] *= turned;
            turn[1] *= turned;
            turn[2] *= turned;
            this.index.put(b.get("n").getAsString(), this.bones.size());
            this.bones.add(new Bone(b.get("n").getAsString(), b.has("p") ? this.index.get(b.get("p").getAsString()) : -1, offset, turn, boxes));
        }
        for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("anims").entrySet()) {
            JsonObject a = e.getValue().getAsJsonObject();
            List<Channel> channels = new ArrayList<>();
            for (Map.Entry<String, JsonElement> bone : a.getAsJsonObject("bones").entrySet())
                for (Map.Entry<String, JsonElement> channel : bone.getValue().getAsJsonObject().entrySet()) {
                    JsonArray frames = channel.getValue().getAsJsonArray();
                    float[][] keys = new float[frames.size()][];
                    char[] ease = new char[keys.length];
                    int kind = "rps".indexOf(channel.getKey());
                    for (int i = 0; i < keys.length; i++) {
                        keys[i] = numbers(frames.get(i).getAsJsonArray(), 1);
                        if (kind == 0) {
                            keys[i][2] *= turned;
                            keys[i][3] *= turned;
                        } else if (kind == 1) keys[i][1] *= turned;
                        ease[i] = frames.get(i).getAsJsonArray().get(4).getAsString().charAt(0);
                    }
                    channels.add(new Channel(this.index.get(bone.getKey()), kind, keys, ease));
                }
            this.moves.put(e.getKey(), new Move(e.getKey(), a.get("len").getAsFloat(), a.has("loop"), a.has("hold"), channels.toArray(Channel[]::new), this.bones.size()));
        }
        if (json.has("hang")) for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("hang").entrySet()) this.hanging.put(this.index.get(e.getKey()), e.getValue().getAsFloat());
        this.names = this.moves.keySet().stream().sorted().toList();
    }

    private static float[] numbers(JsonArray array, int skipLast) {
        float[] out = new float[array.size() - skipLast];
        for (int i = 0; i < out.length; i++) out[i] = array.get(i).getAsFloat();
        return out;
    }

    /** @param anchor any class of the mod, since only it can read what is in its jar */
    public static void home(String namespace, Class<?> anchor) {
        HOMES.put(namespace, anchor);
    }

    public Identifier asset(String folder, String ending) {
        String file = this.mirrored ? this.name.substring(0, this.name.length() - 1) : this.name;
        int colon = file.indexOf(':');
        return Identifier.fromNamespaceAndPath(colon < 0 ? Olympus.ID : file.substring(0, colon), folder + file.substring(colon + 1) + ending);
    }

    public static Rig get(String name) {
        return ALL.computeIfAbsent(name, Rig::new);
    }

    public Move move(String name) {
        Move move = this.moves.get(name);
        if (move == null) throw new IllegalArgumentException("No move " + name + " in " + this.name);
        return move;
    }

    public boolean has(String move) {
        return this.moves.containsKey(move);
    }

    /** @return the number of a bone, or -1 */
    public int bone(String name) {
        return this.index.getOrDefault(name, -1);
    }
}
