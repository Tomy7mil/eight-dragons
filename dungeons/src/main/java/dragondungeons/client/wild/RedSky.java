package dragondungeons.client.wild;

import dragondungeons.DragonDungeons;
import dragondungeons.wild.RedMoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** How red the night is right now; it comes and goes slowly. */
@EventBusSubscriber(modid = DragonDungeons.ID, value = Dist.CLIENT)
public final class RedSky {
    private static float red;

    private RedSky() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        boolean up = RedMoon.seen && mc.level != null && mc.level.dimension() == Level.OVERWORLD;
        red = Math.clamp(red + (up ? 0.01F : -0.02F), 0, 1);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        RedMoon.seen = false;
        red = 0;
    }

    public static void paint(SkyRenderState state) {
        if (red <= 0) return;
        state.moonPhase = net.minecraft.world.level.MoonPhase.FULL_MOON;
        if (state.skyColor != null) state.skyColor = new Vector3f(state.skyColor).lerp(new Vector3f(0.17F, 0.015F, 0.02F), red * 0.85F);
    }

    public static Vector4f moon(Vector4f color) {
        return red <= 0 ? color : new Vector4f(color.x, color.y * (1 - 0.78F * red), color.z * (1 - 0.8F * red), color.w);
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.ComputeFogColor event) {
        if (red <= 0 || Minecraft.getInstance().level == null) return;
        float k = red * 0.75F;
        event.setRed(event.getRed() * (1 - k) + 0.20F * k);
        event.setGreen(event.getGreen() * (1 - k) + 0.02F * k);
        event.setBlue(event.getBlue() * (1 - k) + 0.025F * k);
    }
}
