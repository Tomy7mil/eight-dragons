package com.iafenvoy.iceandfire.render.misc;

import com.iafenvoy.iceandfire.IceAndFire;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** The picture trembles when something very heavy hits the ground nearby. As much as the setting for distortion effects allows. */
@EventBusSubscriber(modid = IceAndFire.MOD_ID, value = Dist.CLIENT)
public final class Tremor {
    private static float force, old;
    private static int time;

    public static void at(Vec3 place, float strength, float reach) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        float near = 1 - (float) client.player.position().distanceTo(place) / reach;
        if (near > 0) force = Math.max(force, Math.min(strength * near, 2.2F));
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        old = force;
        time++;
        force = Minecraft.getInstance().level == null || force < 0.02F ? 0 : force * 0.84F;
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        float partial = (float) event.getPartialTick(), now = (old + (force - old) * partial) * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        if (now < 0.01F) return;
        float t = time + partial;
        event.setPitch(event.getPitch() + (float) Math.sin(t * 2.4F) * now);
        event.setYaw(event.getYaw() + (float) Math.sin(t * 1.9F + 1) * now * 0.6F);
        event.setRoll(event.getRoll() + (float) Math.sin(t * 2.8F + 2) * now * 0.9F);
    }

    private Tremor() {
    }
}
