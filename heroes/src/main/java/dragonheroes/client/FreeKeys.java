package dragonheroes.client;

import dragonheroes.DragonHeroes;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.settings.KeyModifier;

import java.util.HashSet;
import java.util.Set;

/**
 * Iris comes with R for loading the shaders anew and K for switching them off, the keys of the breath of a dragon and of the Path: whoever held R to breathe loaded the shaders again and again and saw no breath.
 * As long as nobody has chosen other keys for them, they are moved to Alt and the same key. The breath, the ability of the trade and the Path are worth more than those two.
 */
@EventBusSubscriber(modid = DragonHeroes.ID, value = Dist.CLIENT)
public final class FreeKeys {
    private static boolean done;

    private FreeKeys() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Pre event) {
        if (done) return;
        done = true;
        if (!ModList.get().isLoaded("iris")) return;
        KeyMapping[] all = Minecraft.getInstance().options.keyMappings;
        Set<Object> ours = new HashSet<>();
        for (KeyMapping key : all) if (key.getCategory() == com.iafenvoy.iceandfire.registry.IafKeyMappings.CATEGORY && !key.isUnbound()) ours.add(key.getKey());
        boolean moved = false;
        for (KeyMapping key : all) {
            if (!key.getName().startsWith("iris.keybind.") || key.isUnbound() || key.getKeyModifier() != KeyModifier.NONE || !ours.contains(key.getKey())) continue;
            key.setKeyModifierAndCode(KeyModifier.ALT, key.getKey());
            moved = true;
        }
        if (!moved) return;
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }
}
