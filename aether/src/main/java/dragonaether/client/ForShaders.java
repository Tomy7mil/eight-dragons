package dragonaether.client;

import com.mojang.logging.LogUtils;
import dragonaether.DragonAether;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector3d;
import org.joml.Vector3fc;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * A shader pack does not ask how light a world is of itself: it goes by the light of the sky, and under a vault there is none. So the white land became a black cave.
 * While a pack is at work, and only on the screen, the Aether has an even light of the sky, as in the shade on a clear day. Nobody grows, burns or is born by it.
 */
public final class ForShaders {
    /** as much as under a tree at noon */
    private static final int DAY = 12;
    /** the white sea shines by itself, and a pack makes much of what shines */
    private static final int SEA = 0xFF8FA6BC;
    private static final DataLayer EVEN = new DataLayer(DAY);
    private static volatile boolean on;
    private static MethodHandle asked;

    /** the same light everywhere */
    public static final LayerLightEventListener SKY = new LayerLightEventListener() {
        @Override
        public DataLayer getDataLayerData(SectionPos pos) {
            return EVEN;
        }

        @Override
        public int getLightValue(BlockPos pos) {
            return DAY;
        }

        @Override
        public void checkBlock(BlockPos pos) {
        }

        @Override
        public boolean hasLightWork() {
            return false;
        }

        @Override
        public int runLightUpdates() {
            return 0;
        }

        @Override
        public void updateSectionStatus(SectionPos pos, boolean empty) {
        }

        @Override
        public void setLightEnabled(ChunkPos pos, boolean enable) {
        }

        @Override
        public void propagateLightSources(ChunkPos pos) {
        }
    };

    private ForShaders() {
    }

    static void init() {
        if (!ModList.get().isLoaded("iris")) return;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object iris = api.getMethod("getInstance").invoke(null);
            asked = MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(iris);
            NeoForge.EVENT_BUS.addListener(ClientTickEvent.Pre.class, _ -> look());
        } catch (ReflectiveOperationException | LinkageError e) {
            LogUtils.getLogger().warn("This build of Iris cannot be asked: with a shader pack the Aether will be dark", e);
        }
    }

    private static void look() {
        try {
            boolean now = (boolean) asked.invokeExact();
            if (now == on) return;
            on = now;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.level.dimension() == DragonAether.AETHER) mc.levelExtractor.allChanged();
        } catch (Throwable e) {
            on = false;
        }
    }

    public static boolean on() {
        return on;
    }

    static int sea() {
        return on ? SEA : -1;
    }

    /** What a pack takes for the colour of the sky here: that of the haze of each land, clear and a little bluer, for in a world without hours the packs see an evening and redden it. */
    public static Vector3d sky() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != DragonAether.AETHER) return null;
        Vector3fc haze = mc.gameRenderer.mainCamera().attributeProbe().getValue(EnvironmentAttributes.FOG_COLOR, 1);
        double most = Math.max(0.05, Math.max(haze.x(), Math.max(haze.y(), haze.z())));
        return new Vector3d(haze.x() / most * 0.8, haze.y() / most * 0.86, haze.z() / most);
    }

    public static DataLayer even() {
        return EVEN;
    }
}
