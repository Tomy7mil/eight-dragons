package org.xiyu.spartanweaponryunofficial.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.xiyu.spartanweaponryunofficial.ModSpartanWeaponry;

@EventBusSubscriber(modid = ModSpartanWeaponry.ID, value = Dist.CLIENT)
public class KeyBinds {
    public static final KeyMapping.Category MOD_CATEGORY = new KeyMapping.Category(Identifier.fromNamespaceAndPath(ModSpartanWeaponry.ID, "category"));
    public static KeyMapping KEY_ACCESS_QUIVER = new KeyMapping("key." + ModSpartanWeaponry.ID + ".access_quiver", InputConstants.Type.KEYBOARD, InputConstants.KEY_I, MOD_CATEGORY);

    @SubscribeEvent
    public static void registerKeyBinds(RegisterKeyMappingsEvent ev) {
        ev.registerCategory(MOD_CATEGORY);
        ev.register(KeyBinds.KEY_ACCESS_QUIVER);
    }
}
