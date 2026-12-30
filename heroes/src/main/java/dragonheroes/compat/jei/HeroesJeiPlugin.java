package dragonheroes.compat.jei;

import dragonheroes.Content;
import dragonheroes.DragonHeroes;
import dragonheroes.client.InventoryPanel;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

/** What runes are for, and where the mirror is found. */
@JeiPlugin
public class HeroesJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return DragonHeroes.id("jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Content.RUNES.forEach(rune -> registration.addIngredientInfo(rune, Component.translatable("jei." + DragonHeroes.ID + ".runes")));
        registration.addIngredientInfo(Content.MIRROR, Component.translatable("jei." + DragonHeroes.ID + ".mirror"));
    }

    /** The panel next to the inventory is not a place for bookmarks. */
    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(InventoryScreen.class, new Panel<>());
        registration.addGuiContainerHandler(CreativeModeInventoryScreen.class, new Panel<>());
        registration.addGenericGuiContainerHandler(AbstractContainerScreen.class, new Bar<>());
    }

    /** The bar of the great screens. */
    private static final class Bar<T extends AbstractContainerScreen<?>> implements IGuiContainerHandler<T> {
        @Override
        public List<Rect2i> getGuiExtraAreas(T screen) {
            return dragonheroes.client.Hub.area(screen);
        }
    }

    private static final class Panel<T extends AbstractContainerScreen<?>> implements IGuiContainerHandler<T> {
        @Override
        public List<Rect2i> getGuiExtraAreas(T screen) {
            return InventoryPanel.area(screen);
        }
    }
}
