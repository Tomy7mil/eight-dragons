package dragonaether.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonaether.DragonAether;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Pictures that are those of the game in other colours, made when the game loads from what the player has, also from a resource pack; with their animations. What a resource pack has drawn itself for one of ours is left to it.
 */
public record Dyed(Map<Identifier, Dyed.Picture> pictures) implements SpriteSource {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Identifier TABLES = DragonAether.id("dyes.json");

    /** @param of the picture that it is made from @param part x, y, width and height of the only part of it that is wanted, for a picture of the size that the game's own has: 64 wide */
    public record Picture(Identifier of, String dye, Optional<List<Integer>> part) {
        static final Codec<Picture> CODEC = RecordCodecBuilder.create(i -> i.group(Identifier.CODEC.fieldOf("of").forGetter(Picture::of), Codec.STRING.fieldOf("dye").forGetter(Picture::dye), Codec.INT.listOf(4, 4).optionalFieldOf("part").forGetter(Picture::part)).apply(i, Picture::new));
    }

    static final MapCodec<Dyed> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.unboundedMap(Identifier.CODEC, Picture.CODEC).fieldOf("pictures").forGetter(Dyed::pictures)).apply(i, Dyed::new));

    @Override
    public MapCodec<Dyed> codec() {
        return CODEC;
    }

    @Override
    public void run(ResourceManager resources, Output output) {
        Map<String, Dye> dyes = dyes(resources);
        this.pictures.forEach((id, picture) -> {
            if (resources.getResource(TEXTURE_ID_CONVERTER.idToFile(id)).isPresent()) return;
            Optional<Resource> of = resources.getResource(TEXTURE_ID_CONVERTER.idToFile(picture.of));
            Dye dye = dyes.get(picture.dye);
            if (of.isEmpty() || dye == null) {
                LOGGER.warn("No picture {} or no dye {} for {}", picture.of, picture.dye, id);
                return;
            }
            output.add(id, loader -> loader.loadSprite(id, of.get(), (at, frame, image, animation, more, texture) -> {
                if (picture.part.isEmpty()) {
                    paint(image, dye);
                    return new SpriteContents(at, frame, image, animation, more, texture);
                }
                List<Integer> p = picture.part.get();
                int k = Math.max(1, image.getWidth() / 64), w = p.get(2) * k, h = p.get(3) * k;
                NativeImage cut = new NativeImage(w, h, true);
                for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) cut.setPixel(x, y, dye.of(image.getPixel(p.get(0) * k + x, p.get(1) * k + y), x, y, w));
                image.close();
                return new SpriteContents(at, new FrameSize(w, h), cut, Optional.empty(), more, texture);
            }));
        });
    }

    private static void paint(NativeImage image, Dye dye) {
        int w = image.getWidth(), h = image.getHeight();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) image.setPixel(x, y, dye.of(image.getPixel(x, y), x, y, w));
    }

    private static JsonObject tables(ResourceManager resources) {
        try (Reader in = resources.openAsReader(TABLES)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("The colours of the Aether are missing", e);
        }
    }

    private static Map<String, Dye> dyes(ResourceManager resources) {
        Map<String, Dye> all = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : tables(resources).getAsJsonObject("dyes").entrySet()) all.put(e.getKey(), Dye.read(e.getValue().getAsJsonArray()));
        return all;
    }

    // ---- what is worn is no sprite

    /** Once, when the game has started: from then on the pictures of the worn armour are made again whenever the resources are loaded. */
    static void wear() {
        Minecraft mc = Minecraft.getInstance();
        for (Map.Entry<String, JsonElement> e : tables(mc.getResourceManager()).getAsJsonObject("worn").entrySet()) mc.getTextureManager().registerProvider(Identifier.parse(e.getKey()), new Worn(Identifier.parse(e.getValue().getAsJsonArray().get(0).getAsString()), e.getValue().getAsJsonArray().get(1).getAsString()));
    }

    private static final class Worn extends TextureProvider2d {
        private final Identifier of;
        private final String dye;

        Worn(Identifier of, String dye) {
            this.of = of;
            this.dye = dye;
        }

        @Override
        public TextureContents prepareState(ResourceManager resources, Identifier id) throws IOException {
            if (resources.getResource(id).isPresent()) return super.prepareState(resources, id);
            TextureContents contents = TextureContents.load(resources, this.of);
            Dye dye = dyes(resources).get(this.dye);
            if (dye != null) paint(contents.image(), dye);
            return contents;
        }
    }
}
