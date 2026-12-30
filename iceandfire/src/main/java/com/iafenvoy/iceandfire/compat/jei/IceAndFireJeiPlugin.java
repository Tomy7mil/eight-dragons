package com.iafenvoy.iceandfire.compat.jei;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.recipe.DragonForgeRecipe;
import com.iafenvoy.iceandfire.recipe.DragonForgeRecipeCache;
import com.iafenvoy.iceandfire.registry.IafRegistries;
import com.iafenvoy.iceandfire.screen.gui.bestiary.BestiaryScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

//By jdkdigital
@JeiPlugin
public class IceAndFireJeiPlugin implements IModPlugin {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, IceAndFire.MOD_ID);
    private static final Map<String, IRecipeType<DragonForgeRecipe>> FORGES = new LinkedHashMap<>();

    /** Every element with a dragon forge, those of add-on mods too. */
    private static void forEachForge(BiConsumer<String, Block> action) {
        for (DragonType type : IafRegistries.DRAGON_TYPE)
            BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, "dragonforge_" + type.name() + "_core_disabled")).ifPresent(core -> action.accept(type.name(), core));
    }

    private static IRecipeType<DragonForgeRecipe> forge(String element) {
        return FORGES.computeIfAbsent(element, e -> IRecipeType.create(IceAndFire.MOD_ID, e + "dragonforge", DragonForgeRecipe.class));
    }

    @Override
    public @NotNull Identifier getPluginUid() {
        return ID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        forEachForge((element, core) -> registration.addRecipeCategories(new DragonForgeRecipeCategory(guiHelper, forge(element), element, guiHelper.createDrawableItemLike(core))));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        forEachForge((element, core) -> registration.addCraftingStation(forge(element), core));
    }

    @Override
    public void registerRecipes(@NotNull IRecipeRegistration registration) {
        List<DragonForgeRecipe> recipes = DragonForgeRecipeCache.get();
        if (recipes.isEmpty()) IceAndFire.LOGGER.warn("Skipping Dragon Forge JEI recipes because NeoForge has not synced iceandfire:dragonforge yet");
        forEachForge((element, core) -> registration.addRecipes(forge(element), recipes.stream().filter(r -> r.getDragonType().equals(element)).toList()));

        // where things that nobody crafts come from
        for (Item item : BuiltInRegistries.ITEM) {
            String key = item.getDescriptionId() + ".jei_desc";
            if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(IceAndFire.MOD_ID) && Language.getInstance().has(key)) registration.addIngredientInfo(item, Component.translatable(key));
        }
        for (DragonColor color : IafRegistries.DRAGON_COLOR) {
            String key = "jei." + IceAndFire.MOD_ID + ".egg.";
            registration.addIngredientInfo(color.getEggItem(), Component.translatable(key + color.getType().name()).append(" ").append(Component.translatable(key + "bond")));
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiScreenHandler(BestiaryScreen.class, screen -> new IGuiProperties() {
            @Override
            public @NotNull Class<? extends Screen> screenClass() {
                return BestiaryScreen.class;
            }

            @Override
            public int guiLeft() {
                return 0;
            }

            @Override
            public int guiTop() {
                return 0;
            }

            @Override
            public int guiXSize() {
                return screen.width;
            }

            @Override
            public int guiYSize() {
                return screen.height;
            }

            @Override
            public int screenWidth() {
                return screen.width;
            }

            @Override
            public int screenHeight() {
                return screen.height;
            }
        });
    }
}
