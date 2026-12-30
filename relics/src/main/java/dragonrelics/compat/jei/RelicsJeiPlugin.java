package dragonrelics.compat.jei;

import dragonrelics.DragonRelics;
import dragonrelics.ModContent;
import dragonrelics.Relic;
import dragonrelics.Tier;
import dragonrelics.altar.AltarMenu;
import dragonrelics.client.AltarScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** What the relic altar does, and where each relic is found. */
@JeiPlugin
public class RelicsJeiPlugin implements IModPlugin {
    static final IRecipeType<AltarRecipe> ALTAR = IRecipeType.create(DragonRelics.ID, "relic_altar", AltarRecipe.class);

    /** @param level the one it has; 0 for breaking it */
    public record AltarRecipe(Tier tier, int level) {
        List<ItemStack> relics(int level) {
            return Relic.ALL.stream().filter(r -> r.tier == this.tier).map(r -> {
                ItemStack stack = new ItemStack(ModContent.item(r));
                stack.set(ModContent.LEVEL, level);
                return stack;
            }).toList();
        }
    }

    @Override
    public Identifier getPluginUid() {
        return DragonRelics.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new AltarCategory(registration.getJeiHelpers().getGuiHelper().createDrawableItemLike(ModContent.ALTAR.get())));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(ALTAR, ModContent.ALTAR.get());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<AltarRecipe> recipes = new ArrayList<>();
        for (Tier tier : Tier.values()) for (int level = 0; level < Relic.MAX_LEVEL; level++) recipes.add(new AltarRecipe(tier, level));
        registration.addRecipes(ALTAR, recipes);
        for (Relic relic : Relic.ALL)
            registration.addIngredientInfo(ModContent.item(relic), Component.translatable("jei." + DragonRelics.ID + ".about", relic.tier.title(), relic.description(1)), Component.translatable("jei." + DragonRelics.ID + ".found." + relic.tier.id()),
                    Component.translatable("jei." + DragonRelics.ID + ".hint." + relic.id));
        registration.addIngredientInfo(ModContent.DUST.get(), Component.translatable("jei." + DragonRelics.ID + ".dust"));
        registration.addIngredientInfo(ModContent.ALTAR.get(), Component.translatable("jei." + DragonRelics.ID + ".altar"), Component.translatable("jei." + DragonRelics.ID + ".temper"));
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(AltarScreen.class, 36, 72, 32, 12, ALTAR);
    }

    static int dust(AltarRecipe recipe) {
        return recipe.tier.upgradeCost(recipe.level);
    }

    static net.minecraft.tags.TagKey<net.minecraft.world.item.Item> offering(AltarRecipe recipe) {
        return AltarMenu.offering(recipe.level + 1);
    }
}
