package dragonrealms.accord.client;

import dragonrealms.DragonRealms;
import dragonrealms.accord.Chart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/** Opens the chart of the realms when it comes. */
@Mod(value = DragonRealms.ID, dist = Dist.CLIENT)
public final class ChartClient {
    @Nullable
    private static Screen back;
    /** who wants the next one only for its places */
    @Nullable
    private static Consumer<Chart> only;

    public ChartClient() {
        Chart.onMore = chart -> {
            if (Minecraft.getInstance().gui.screen() instanceof ChartScreen open) open.hear(chart);
            else if (Minecraft.getInstance().gui.screen() instanceof dragonrealms.map.client.MapScreen open) open.places(chart);
        };
        Chart.onChart = chart -> {
            Minecraft mc = Minecraft.getInstance();
            if (only != null) {
                only.accept(chart);
                only = null;
                return;
            }
            if (mc.gui.screen() instanceof ChartScreen open) open.hear(chart);
            else if (mc.gui.screen() == back) mc.gui.setScreen(new ChartScreen(chart, back));
        };
    }

    /** Asks for the places without opening anything. */
    public static void ask(Consumer<Chart> then) {
        only = then;
        ClientPacketDistributor.sendToServer(new Chart.Ask());
    }

    /** @param from the screen that one gets back to, or null for the world */
    public static void open(@Nullable Screen from) {
        back = from;
        only = null;
        ClientPacketDistributor.sendToServer(new Chart.Ask());
    }
}
