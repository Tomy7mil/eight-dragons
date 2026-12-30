package com.iafenvoy.iceandfire.registry;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import com.mojang.blaze3d.platform.InputConstants;

@EventBusSubscriber(Dist.CLIENT)
public final class IafKeyMappings {
    /** shared by all the mods of this family, so that their keys are found in one place */
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Identifier.fromNamespaceAndPath("iceandfire", "category"));
    public static final KeyMapping DRAGON_BREATH = new KeyMapping("key.dragon_fireAttack", InputConstants.KEY_R, CATEGORY);
    public static final KeyMapping DRAGON_STRIKE = new KeyMapping("key.dragon_strike", InputConstants.KEY_G, CATEGORY);
    public static final KeyMapping DRAGON_DOWN = new KeyMapping("key.dragon_down", InputConstants.KEY_X, CATEGORY);
    public static final KeyMapping DRAGON_CHANGE_VIEW = new KeyMapping("key.dragon_change_view", InputConstants.KEY_F7, CATEGORY);

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(DRAGON_BREATH);
        event.register(DRAGON_STRIKE);
        event.register(DRAGON_DOWN);
        event.register(DRAGON_CHANGE_VIEW);
    }
}
