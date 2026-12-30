package dragonrealms.people.client;

import dragonrealms.DragonRealms;
import dragonrealms.people.Citizen;
import dragonrealms.people.Glance;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/** What the one is doing at whom the player looks, or with whom they speak: asked for as long as they look, and forgotten as soon as they look away. */
@EventBusSubscriber(modid = DragonRealms.ID, value = Dist.CLIENT)
final class Looks {
    /** ticks between two questions */
    private static final int EVERY = 15;
    private static int who = -1, next, age;
    @Nullable
    private static Component line;

    static {
        Glance.onTells = tells -> {
            if (tells.who() != who) return;
            if (line == null) age = 0;
            line = tells.line().orElse(null);
        };
    }

    private Looks() {
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Entity at = mc.gui.screen() instanceof TalkScreen talk ? talk.who : mc.gui.screen() == null && mc.level != null ? mc.crosshairPickEntity : null;
        if (!(at instanceof LivingEntity one) || !(at instanceof Citizen || at instanceof dragonrealms.bond.Child) || !one.isAlive()) {
            who = -1;
            line = null;
            return;
        }
        if (one.getId() != who) {
            who = one.getId();
            line = null;
            next = 0;
        }
        age++;
        if (--next > 0) return;
        next = EVERY;
        ClientPacketDistributor.sendToServer(new Glance.Asks(who));
    }

    /** What that one is doing, or null if nobody knows or asks. */
    @Nullable
    static Component of(LivingEntity one) {
        return one.getId() == who ? line : null;
    }

    /** It comes up softly: 0 to 1. */
    static float seen(float partial) {
        return Math.clamp((age + partial) / 6, 0, 1);
    }
}
