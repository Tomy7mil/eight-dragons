package org.xiyu.spartanweaponryunofficial.data;

import net.minecraft.advancements.Advancement;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.crafting.Recipe;
import org.xiyu.spartanweaponryunofficial.ModSpartanWeaponry;

/**
 * 26.4: recipes (and their unlock advancements) are datapack registry entries bootstrapped during
 * {@link net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent} via
 * {@code DatapackRegistryGatherer#recipe(ModRecipeProvider::new)}.
 * TODO (pre-existing since the 26.1 port): restore full custom recipe generation; the recipes currently ship
 * as the previously generated JSON files in src/generated.
 */
public class ModRecipeProvider extends RecipeProvider {
    public ModRecipeProvider(BootstrapContext<Recipe<?>> recipeOutput, BootstrapContext<Advancement> advancementOutput) {
        super(recipeOutput, advancementOutput, ModSpartanWeaponry.ID);
    }

    @Override
    protected void buildRecipes() {
        // Intentionally left blank (pre-existing since the 26.1 port).
    }
}
