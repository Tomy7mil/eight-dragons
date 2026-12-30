package com.iafenvoy.iceandfire.registry.client;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.registry.IafMenus;
import com.iafenvoy.iceandfire.screen.gui.*;
import com.iafenvoy.iceandfire.screen.gui.bestiary.BestiaryScreen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/**
 * Client-only menu screen bindings. Since 26.4 screens are registered into the
 * ClientRegistries.MENU_SCREEN client registry (RegisterMenuScreensEvent is gone).
 */
public final class IafMenuScreens {
    public static final DependentDeferredRegister.MenuScreen REGISTRY = DependentDeferredRegister.createMenuScreens(IceAndFire.MOD_ID);

    static {
        REGISTRY.registerScreen(IafMenus.IAF_LECTERN_SCREEN, LecternScreen::new);
        REGISTRY.registerScreen(IafMenus.PODIUM_SCREEN, PodiumScreen::new);
        REGISTRY.registerScreen(IafMenus.DRAGON_SCREEN, DragonScreen::new);
        REGISTRY.registerScreen(IafMenus.HIPPOGRYPH_SCREEN, HippogryphScreen::new);
        REGISTRY.registerScreen(IafMenus.HIPPOCAMPUS_SCREEN, HippocampusScreen::new);
        REGISTRY.registerScreen(IafMenus.DRAGON_FORGE_SCREEN, DragonForgeScreen::new);
        REGISTRY.registerScreen(IafMenus.BESTIARY_SCREEN, BestiaryScreen::new);
    }

    public static void register(IEventBus bus) {
        REGISTRY.register(bus);
    }
}
