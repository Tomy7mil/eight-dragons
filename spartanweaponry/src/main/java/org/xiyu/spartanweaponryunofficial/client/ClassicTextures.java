package org.xiyu.spartanweaponryunofficial.client;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/** Optional resource pack with the weapon textures from before the 32x32 redesign. */
@EventBusSubscriber(modid = "spartan_weaponry_unofficial", value = Dist.CLIENT)
public final class ClassicTextures {
    private ClassicTextures() {
    }

    @SubscribeEvent
    public static void addPack(AddPackFindersEvent event) {
        event.addPackFinders(Identifier.fromNamespaceAndPath("spartan_weaponry_unofficial", "resourcepacks/classic_weapons"), PackType.CLIENT_RESOURCES,
                Component.translatable("resourcePack.spartan_weaponry_unofficial.classic_weapons"), PackSource.BUILT_IN, false, Pack.Position.TOP);
    }
}
