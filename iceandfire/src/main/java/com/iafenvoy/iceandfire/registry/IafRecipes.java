package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.recipe.DragonForgeRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class IafRecipes {
    public static final DeferredRegister<RecipeType<?>> REGISTRY = DeferredRegister.create(Registries.RECIPE_TYPE, IceAndFire.MOD_ID);
    public static final DeferredHolder<RecipeType<?>, RecipeType<DragonForgeRecipe>> DRAGON_FORGE_TYPE = REGISTRY.register("dragonforge", () -> new RecipeType<>() {
        @Override
        public String toString() {
            return "dragonforge";
        }
    });

    // 26.4: dispenser behaviours are a data-driven item component; give the projectile items the vanilla default projectile behaviour.
    public static void registerDispenser(ModifyDefaultComponentsEvent event) {
        projectile(event, IafItems.STYMPHALIAN_ARROW.get());
        projectile(event, IafItems.AMPHITHERE_ARROW.get());
        projectile(event, IafItems.SEA_SERPENT_ARROW.get());
        projectile(event, IafItems.DRAGONBONE_ARROW.get());
        projectile(event, IafItems.HYDRA_ARROW.get());
        projectile(event, IafItems.HIPPOGRYPH_EGG.get());
        projectile(event, IafItems.ROTTEN_EGG.get());
        projectile(event, IafItems.DEATHWORM_EGG.get());
        projectile(event, IafItems.DEATHWORM_EGG_GIGANTIC.get());
    }

    private static void projectile(ModifyDefaultComponentsEvent event, ItemLike item) {
        event.modify(item, (components, context, i) -> components.set(DataComponents.DISPENSE_BEHAVIOR, context.getOrThrow(DispenseBehaviorIds.DEFAULT_PROJECTILE)));
    }

}
