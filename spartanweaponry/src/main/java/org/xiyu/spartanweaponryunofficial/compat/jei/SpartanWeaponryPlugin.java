package org.xiyu.spartanweaponryunofficial.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.vanilla.IJeiBrewingRecipe;
import mezz.jei.api.recipe.vanilla.IVanillaRecipeFactory;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.NotNull;
import org.xiyu.spartanweaponryunofficial.ModSpartanWeaponry;
import org.xiyu.spartanweaponryunofficial.api.OilEffects;
import org.xiyu.spartanweaponryunofficial.init.ModItems;
import org.xiyu.spartanweaponryunofficial.item.crafting.OilBrewingRecipe;
import org.xiyu.spartanweaponryunofficial.util.Config;
import org.xiyu.spartanweaponryunofficial.util.OilHelper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Shows the recipes that are not plain data: weapon oils and tipped arrows and bolts. */
@JeiPlugin
public class SpartanWeaponryPlugin implements IModPlugin {
    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ModSpartanWeaponry.ID, path);
    }

    private static Map<Item, Item> tippedProjectiles() {
        Map<Item, Item> map = new LinkedHashMap<>();
        map.put(ModItems.TIPPED_WOODEN_ARROW.get(), ModItems.WOODEN_ARROW.get());
        map.put(ModItems.TIPPED_COPPER_ARROW.get(), ModItems.COPPER_ARROW.get());
        map.put(ModItems.TIPPED_IRON_ARROW.get(), ModItems.IRON_ARROW.get());
        map.put(ModItems.TIPPED_DIAMOND_ARROW.get(), ModItems.DIAMOND_ARROW.get());
        map.put(ModItems.TIPPED_NETHERITE_ARROW.get(), ModItems.NETHERITE_ARROW.get());
        map.put(ModItems.TIPPED_BOLT.get(), ModItems.BOLT.get());
        map.put(ModItems.TIPPED_COPPER_BOLT.get(), ModItems.COPPER_BOLT.get());
        map.put(ModItems.TIPPED_DIAMOND_BOLT.get(), ModItems.DIAMOND_BOLT.get());
        map.put(ModItems.TIPPED_NETHERITE_BOLT.get(), ModItems.NETHERITE_BOLT.get());
        return map;
    }

    @Override
    public @NotNull Identifier getPluginUid() {
        return id("jei");
    }

    @Override
    public void registerItemSubtypes(@NotNull ISubtypeRegistration registration) {
        tippedProjectiles().keySet().forEach(item -> registration.registerFromDataComponentTypes(item, DataComponents.POTION_CONTENTS));
        registration.registerSubtypeInterpreter(ModItems.WEAPON_OIL.get(), (stack, context) -> {
            Potion potion = OilHelper.getPotionFromStack(stack);
            return potion != null ? potion : OilHelper.getOilFromStack(stack);
        });
    }

    @Override
    public void registerRecipes(@NotNull IRecipeRegistration registration) {
        IVanillaRecipeFactory factory = registration.getVanillaRecipeFactory();

        List<IJeiBrewingRecipe> oils = new ArrayList<>();
        for (OilBrewingRecipe.OilMix mix : OilBrewingRecipe.getValidMixes())
            oils.add(factory.createBrewingRecipe(mix.brewingIngredient.items().map(ItemStack::new).toList(), OilHelper.makeOilStack(mix.from), OilHelper.makeOilStack(mix.to), id("oil/" + oils.size())));
        if (!Config.INSTANCE.disableOilRecipes.get())
            BuiltInRegistries.POTION.listElements().filter(potion -> OilHelper.isValidPotion(potion.value())).forEach(potion ->
                    oils.add(factory.createBrewingRecipe(List.of(new ItemStack(Items.SLIME_BALL)), PotionContents.createItemStack(Items.POTION, potion), OilHelper.makePotionOilStack(potion.value()), id("oil/" + oils.size()))));
        registration.addRecipes(RecipeTypes.BREWING, oils);

        List<RecipeHolder<CraftingRecipe>> tipped = new ArrayList<>();
        tippedProjectiles().forEach((result, projectile) -> BuiltInRegistries.POTION.listElements().filter(potion -> !potion.value().getEffects().isEmpty()).forEach(potion -> {
            CraftingRecipe recipe = factory.createShapedRecipeBuilder(CraftingBookCategory.EQUIPMENT, stack(result, 8, potion))
                    .group("spartan_weaponry_unofficial.tipped_projectile")
                    .define('a', Ingredient.of(projectile))
                    .define('p', Ingredient.of(Items.LINGERING_POTION), stack(Items.LINGERING_POTION, 1, potion))
                    .pattern("aaa").pattern("apa").pattern("aaa").build();
            tipped.add(new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, id("jei/tipped/" + tipped.size())), recipe));
        }));
        registration.addRecipes(RecipeTypes.CRAFTING, tipped);

        List<ItemStack> allOils = new ArrayList<>();
        OilEffects.REGISTRY.getEntries().stream().map(DeferredHolder::get).filter(oil -> oil != OilEffects.POTION.get()).forEach(oil -> allOils.add(OilHelper.makeOilStack(oil)));
        BuiltInRegistries.POTION.stream().filter(OilHelper::isValidPotion).forEach(potion -> allOils.add(OilHelper.makePotionOilStack(potion)));
        registration.addItemStackInfo(allOils, Component.translatable("jei." + ModSpartanWeaponry.ID + ".weapon_oil"));
    }

    /** The two special brewing recipes only stand for the ones listed above. */
    @Override
    public void onRuntimeAvailable(@NotNull IJeiRuntime runtime) {
        Set<Identifier> special = Set.of(id("oil_brewing"), id("potion_to_oil_brewing"));
        runtime.getRecipeManager().hideRecipes(RecipeTypes.BREWING, runtime.getRecipeManager().createRecipeLookup(RecipeTypes.BREWING).get().filter(recipe -> special.contains(recipe.getUid())).toList());
    }

    private static SlotDisplay stack(Item item, int count, Holder<Potion> potion) {
        ItemStack stack = PotionContents.createItemStack(item, potion);
        return new SlotDisplay.ItemStackSlotDisplay(new ItemStackTemplate(item, count, stack.getComponentsPatch()));
    }
}
