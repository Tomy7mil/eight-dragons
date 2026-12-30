package dragonrealms.people.client;

import com.mojang.blaze3d.platform.NativeImage;
import dragonrealms.DragonRealms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Puts the layers of a {@link Recipe} together into one picture the first time that somebody is seen; tools/realm_art/people_lib.py makes them. */
final class Skins {
    static final int W = 128, H = 256, MOST = 260;

    /** @param parts what of the model has anything painted on it */
    record Skin(Identifier id, Set<Part> parts, TextureResources resources) {
        private void close() {
            Minecraft.getInstance().getTextureManager().release(this.id);
            this.resources.close();
        }
    }

    /** What not everybody has: places in the picture, in pixels of the model, which are two of the picture. */
    enum Part {
        MANE(36, 64, 20, 12), PONY(36, 76, 10, 10), BUN(46, 76, 14, 7), BEARD(0, 78, 16, 8), BRIM(0, 88, 48, 13), CROWN(0, 101, 32, 12), CONE1(32, 101, 24, 9), CONE2(32, 110, 16, 7), CONE3(48, 110, 8, 5), POUCH(0, 114, 12, 6),
        SKIRT(0, 64, 24, 14), CAPE(24, 64, 12, 18), LIDS(16, 114, 16, 2), MOUTH(16, 117, 8, 2);

        final int u, v, w, h;
        final String id = this.name().toLowerCase(java.util.Locale.ROOT);

        Part(int u, int v, int w, int h) {
            this.u = u;
            this.v = v;
            this.w = w;
            this.h = h;
        }
    }

    /** Only the pixels that have something: where, and slot with colour. */
    private record Layer(int[] at, int[] what) {
        static final Layer NONE = new Layer(new int[0], new int[0]);
    }

    private static final Map<String, Layer> LAYERS = new HashMap<>();
    private static final Map<Recipe, Skin> PAINTED = new LinkedHashMap<>(64, 0.75F, true);
    private static int count;

    private Skins() {
    }

    static void forget() {
        PAINTED.values().forEach(Skin::close);
        PAINTED.clear();
        LAYERS.clear();
    }

    static Skin of(Recipe recipe) {
        Skin skin = PAINTED.get(recipe);
        if (skin == null) {
            // who has not been seen for long makes room
            if (PAINTED.size() >= MOST) {
                var oldest = PAINTED.entrySet().iterator();
                oldest.next().getValue().close();
                oldest.remove();
            }
            PAINTED.put(recipe, skin = paint(recipe));
        }
        return skin;
    }

    private static Layer load(String name) {
        try (InputStream stream = Minecraft.getInstance().getResourceManager().getResourceOrThrow(DragonRealms.id("textures/people/" + name + ".png")).open(); NativeImage in = NativeImage.read(stream)) {
            int[] at = new int[W * H], what = new int[W * H];
            int n = 0;
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                int color = in.getPixel(x, y);
                if (color >>> 24 == 0) continue;
                at[n] = y * W + x;
                what[n++] = (in.getPixel(x, y + H) >> 16 & 15) << 24 | color & 0xFFFFFF;
            }
            return new Layer(Arrays.copyOf(at, n), Arrays.copyOf(what, n));
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().error("Missing clothes: {}", name, e);
            return Layer.NONE;
        }
    }

    private static Skin paint(Recipe recipe) {
        int[] out = new int[W * H];
        int[][] shades = new int[9][];
        for (String name : recipe.layers()) {
            Layer layer = LAYERS.computeIfAbsent(name, Skins::load);
            for (int i = 0; i < layer.at.length; i++) {
                int what = layer.what[i], slot = what >>> 24;
                if (slot != 0) {
                    if (shades[slot] == null) shades[slot] = shades(recipe.colors().get(slot));
                    what = shades[slot][what & 255];
                }
                out[layer.at[i]] = 0xFF000000 | what;
            }
        }
        Set<Part> parts = EnumSet.noneOf(Part.class);
        for (Part part : Part.values()) {
            boolean any = false;
            for (int y = part.v * 2; y < (part.v + part.h) * 2 && !any; y++) for (int x = part.u * 2; x < (part.u + part.w) * 2 && !any; x++) any = out[y * W + x] != 0;
            if (any) parts.add(part);
        }
        Identifier id = DragonRealms.id("painted/person_" + count++);
        try (NativeImage image = new NativeImage(W, H, false)) {
            for (int i = 0; i < out.length; i++) image.setPixel(i % W, i / W, out[i]);
            TextureResources resources = TextureResources.from2dImage(id::toString, image);
            Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
            return new Skin(id, parts, resources);
        }
    }

    /** From deep shade over the colour itself (half of the way) to its highlight, as in people_lib.shade. */
    private static int[] shades(int color) {
        float[] deep = {0.24F, 0.20F, 0.30F, 0.022F, 0.012F, 0.045F}, bright = {1, 0.97F, 0.9F};
        int[] all = new int[256];
        for (int i = 0; i < 256; i++) {
            float v = i / 255F;
            for (int k = 0; k < 3; k++) {
                float c = (color >> 16 - k * 8 & 255) / 255F, dark = c * deep[k] + deep[k + 3], light = c + (bright[k] - c) * 0.62F;
                float r = v < 0.5F ? dark + (c - dark) * (float) Math.pow(v * 2, 0.85) : c + (light - c) * (v * 2 - 1);
                all[i] |= Math.clamp(Math.round(r * 255), 0, 255) << 16 - k * 8;
            }
        }
        return all;
    }
}
