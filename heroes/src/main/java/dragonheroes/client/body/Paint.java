package dragonheroes.client.body;

import com.mojang.blaze3d.platform.NativeImage;
import dragonheroes.DragonHeroes;
import dragonheroes.Look;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The picture of a look, painted with its two colours the first time it is seen. textures/body/&lt;race&gt;_&lt;shape&gt;.png holds the brightness (or the
 * colour, where it does not change) in the upper half and below how much of the main colour, of the accent and how solid it is.
 */
final class Paint {
    private static final int MOST = 320;
    /** @param name of the shape @param main and accent: colours */
    private record Key(String name, int main, int accent) {
    }

    private static final Map<Key, Picture> PAINTED = new LinkedHashMap<>(32, 0.75F, true);

    private record Picture(Identifier id, TextureResources resources) {
        void close() {
            Minecraft.getInstance().getTextureManager().release(this.id);
            this.resources.close();
        }
    }

    private Paint() {
    }

    static void forget() {
        PAINTED.values().forEach(Picture::close);
        PAINTED.clear();
    }

    /** @param main the colour that takes the place of its own, for chimeras: both parts of them have the same one */
    static Identifier of(Look look, int main) {
        Key key = new Key(Anatomy.name(look), main, look.accentColor());
        Picture picture = PAINTED.get(key);
        if (picture == null) {
            // one that nobody has worn for long makes room
            if (PAINTED.size() >= MOST) {
                var oldest = PAINTED.entrySet().iterator();
                oldest.next().getValue().close();
                oldest.remove();
            }
            PAINTED.put(key, picture = paint(key));
        }
        return picture.id;
    }

    private static Picture paint(Key key) {
        String name = key.name;
        Identifier id = DragonHeroes.id("painted/" + name + "_" + Integer.toHexString(key.main) + "_" + Integer.toHexString(key.accent));
        NativeImage out;
        try (InputStream stream = Minecraft.getInstance().getResourceManager().getResourceOrThrow(DragonHeroes.id("textures/body/" + name + ".png")).open(); NativeImage in = NativeImage.read(stream)) {
            int w = in.getWidth(), h = in.getHeight() / 2, main = key.main, accent = key.accent;
            int[][] shades = new int[256 * 17][];
            out = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int color = in.getPixel(x, y), what = in.getPixel(x, y + h), a = what >> 16 & 255, b = what >> 8 & 255, alpha = what & 255;
                if (a + b > 3) {
                    int share = Math.round(16F * b / (a + b)), v = color >> 16 & 255, tone = share << 8 | v;
                    if (shades[tone] == null) shades[tone] = new int[]{shade(main, accent, share / 16F, v / 255F)};
                    color = shades[tone][0];
                }
                out.setPixel(x, y, alpha << 24 | color & 0xFFFFFF);
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().error("Broken picture of the lineage {}", name, e);
            out = new NativeImage(1, 1, true);
        }
        try (NativeImage image = out) {
            TextureResources resources = TextureResources.from2dImage(id::toString, image);
            Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
            return new Picture(id, resources);
        }
    }

    /** From deep shade over the colour itself (0.5) to its highlight; tools/hero_art/parts_lib.py does the same. */
    private static int shade(int main, int accent, float share, float v) {
        float[] deep = {0.24F, 0.20F, 0.30F, 0.022F, 0.012F, 0.045F}, bright = {1, 0.97F, 0.9F};
        float[] mixed = new float[3];
        for (int k = 0; k < 3; k++) mixed[k] = ((main >> 16 - k * 8 & 255) * (1 - share) + (accent >> 16 - k * 8 & 255) * share) / 255;
        // colours that lie between two others would be dull
        float grey = (mixed[0] + mixed[1] + mixed[2]) / 3, vivid = 1 + 1.8F * share * (1 - share);
        int out = 0;
        for (int k = 0; k < 3; k++) {
            int shift = 16 - k * 8;
            float c = Math.clamp(grey + (mixed[k] - grey) * vivid, 0, 1), dark = c * deep[k] + deep[k + 3], light = c + (bright[k] - c) * 0.62F;
            float r = v < 0.5F ? dark + (c - dark) * (float) Math.pow(v * 2, 0.85) : c + (light - c) * (v * 2 - 1);
            out |= Math.clamp(Math.round(r * 255), 0, 255) << shift;
        }
        return out;
    }
}
