package dragonrealms.map.client;

import com.mojang.blaze3d.platform.NativeImage;
import dragonrealms.DragonRealms;
import dragonrealms.map.MapNet;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What this player knows of the worlds. */
@Mod(value = DragonRealms.ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = DragonRealms.ID, value = Dist.CLIENT)
public final class MapData {
    /** One world. */
    public static final class Known {
        final Sheets sheets = new Sheets();
        private final Map<Long, Integer> have = new HashMap<>(), asked = new HashMap<>();
        MapNet.@Nullable Overview now;
        /** another one with every sheet that comes */
        int stamp = 1;
    }

    private static final Map<String, Known> WORLDS = new HashMap<>();
    static List<MapNet.Mate> mates = List.of();
    @Nullable
    private static Glyphs glyphs;

    public MapData() {
        MapNet.onOverview = o -> {
            Known known = of(o.world());
            known.now = o;
            if (Minecraft.getInstance().gui.screen() instanceof MapScreen open) open.hear(o);
        };
        MapNet.onPart = part -> {
            byte[] all = part.land();
            if (all == null) return;
            Known known = of(part.world());
            long[] seen = new long[16];
            int land = all.length - 128;
            for (int i = 0; i < 16; i++) for (int b = 0; b < 8; b++) seen[i] |= (all[land + i * 8 + b] & 255L) << b * 8;
            known.sheets.put(ChunkPos.getX(part.part()), ChunkPos.getZ(part.part()), all, seen);
            known.have.put(part.part(), part.edition());
            known.asked.remove(part.part());
            known.stamp++;
        };
        MapNet.onFolk = folk -> mates = folk.all();
    }

    public static Known of(String world) {
        return WORLDS.computeIfAbsent(world, _ -> new Known());
    }

    public static String here() {
        return Minecraft.getInstance().level.dimension().identifier().toString();
    }

    /** Asks for what is new. Once a second while somebody looks. */
    public static void look(String world) {
        Known known = of(world);
        ClientPacketDistributor.sendToServer(new MapNet.Look(world, known.now == null ? 0 : known.now.edition(), known.now == null ? 0 : known.now.pins()));
    }

    /** Asks for the sheets around a point that are not here yet or have changed, the closest first. */
    public static void want(String world, double x, double z, double far, int now) {
        Known known = of(world);
        if (known.now == null) return;
        known.asked.values().removeIf(at -> now - at > 100);
        if (known.asked.size() > 24) return;
        List<Long> wanted = new ArrayList<>();
        for (int i = 0; i < known.now.parts().size(); i++) {
            long part = known.now.parts().get(i);
            if (known.have.getOrDefault(part, -1).equals(known.now.editions().get(i)) || known.asked.containsKey(part) || away(part, x, z) > far) continue;
            wanted.add(part);
        }
        wanted.sort(Comparator.comparingDouble(p -> away(p, x, z)));
        for (int i = 0; i < wanted.size() && i < 24; i += 12) {
            List<Long> some = List.copyOf(wanted.subList(i, Math.min(wanted.size(), i + 12)));
            for (long p : some) known.asked.put(p, now);
            ClientPacketDistributor.sendToServer(new MapNet.Want(world, some));
        }
    }

    private static double away(long part, double x, double z) {
        return Math.hypot(ChunkPos.getX(part) * 512 + 256 - x, ChunkPos.getZ(part) * 512 + 256 - z);
    }

    /** The little drawings, read once. */
    static Glyphs glyphs() {
        if (glyphs == null) {
            var files = Minecraft.getInstance().getResourceManager();
            try (InputStream in = files.open(DragonRealms.id("textures/gui/map/glyphs.png")); InputStream names = files.open(DragonRealms.id("textures/gui/map/glyphs.txt")); NativeImage image = NativeImage.read(in)) {
                int w = image.getWidth(), h = image.getHeight();
                int[] pixels = new int[w * h];
                for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) pixels[y * w + x] = image.getPixel(x, y);
                glyphs = new Glyphs(pixels, w, new String(names.readAllBytes(), StandardCharsets.UTF_8).lines().toList());
            } catch (IOException e) {
                org.slf4j.LoggerFactory.getLogger("Dragon Realms").error("The drawings of the map are missing", e);
                glyphs = new Glyphs(new int[0], 0, List.of());
            }
        }
        return glyphs;
    }

    /** The land of a world. @param clear places that no tree may cover, as in {@link WorldPainter#paint} */
    public static Canvas.Painting land(String world, List<float[]> clear) {
        WorldPainter painter = new WorldPainter(of(world).sheets, glyphs());
        List<float[]> all = List.copyOf(clear);
        return (x0, z0, w, h, scale) -> painter.paint(x0, z0, w, h, scale, all);
    }

    public static int stamp(String world) {
        return of(world).stamp;
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        WORLDS.clear();
        mates = List.of();
    }
}
