package dragonpacks.compat.jei;

import dragonpacks.DragonPacks;
import dragonpacks.ModContent;
import dragonpacks.Pack;
import dragonpacks.Upgrade;
import dragonpacks.client.PackScreen;
import dragonpacks.menu.PackMenu;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** What each pack is and where it comes from, and its bench: recipes go there with one click, out of the pack as well. */
@JeiPlugin
public class PacksJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return DragonPacks.id("jei");
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new IRecipeTransferInfo<PackMenu, RecipeHolder<CraftingRecipe>>() {
            @Override
            public Class<? extends PackMenu> getContainerClass() {
                return PackMenu.class;
            }

            @Override
            public Optional<MenuType<PackMenu>> getMenuType() {
                return Optional.of(ModContent.MENU.get());
            }

            @Override
            public IRecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
                return RecipeTypes.CRAFTING;
            }

            @Override
            public boolean canHandle(PackMenu menu, RecipeHolder<CraftingRecipe> recipe) {
                return menu.crafts();
            }

            @Override
            public List<Slot> getRecipeSlots(PackMenu menu, RecipeHolder<CraftingRecipe> recipe) {
                return menu.slots.subList(menu.bench + 1, menu.bench + 10);
            }

            @Override
            public List<Slot> getInventorySlots(PackMenu menu, RecipeHolder<CraftingRecipe> recipe) {
                List<Slot> all = new ArrayList<>(menu.slots.subList(menu.bench - 36, menu.bench));
                all.addAll(menu.slots.subList(0, menu.pack.slots()));
                return all;
            }
        });
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGenericGuiContainerHandler(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class, new IGuiContainerHandler<net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
                Rect2i bin = dragonpacks.client.TrashTab.place(screen);
                return bin == null ? List.of() : List.of(bin);
            }
        });
        registration.addGuiContainerHandler(PackScreen.class, new IGuiContainerHandler<PackScreen>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(PackScreen screen) {
                return screen.bench();
            }
        });
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (Pack pack : Pack.ALL) {
            Component about = Component.translatable("jei." + DragonPacks.ID + ".pack", pack.slots(), pack.upgrades());
            String hint = pack.special() ? pack.id() : pack.element() != null ? "dragon" : pack == Pack.SATCHEL ? "satchel" : "crafted";
            Component from = Component.translatable("jei." + DragonPacks.ID + "." + hint);
            if (pack.special()) registration.addIngredientInfo(ModContent.item(pack), about, Component.translatable("trait." + DragonPacks.ID + "." + pack.id() + ".desc"), from);
            else registration.addIngredientInfo(ModContent.item(pack), about, from);
        }
        for (Upgrade upgrade : Upgrade.values())
            registration.addIngredientInfo(ModContent.item(upgrade), Component.translatable("upgrade." + DragonPacks.ID + "." + upgrade.id()), Component.translatable("jei." + DragonPacks.ID + ".upgrade"));
    }
}
