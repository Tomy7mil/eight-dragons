package org.xiyu.spartanweaponryunofficial.item.crafting;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.PotionIngredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.xiyu.spartanweaponryunofficial.init.ModItems;
import org.xiyu.spartanweaponryunofficial.init.ModRecipeSerializers;
import org.jetbrains.annotations.NotNull;
import org.xiyu.spartanweaponryunofficial.util.Config;
import org.xiyu.spartanweaponryunofficial.util.OilHelper;

/**
 * 26.4: special brewing recipe (data/spartan_weaponry_unofficial/recipe/potion_to_oil_brewing.json) replacing the old IBrewingRecipe.
 */
public class PotionToOilBrewingRecipe extends BrewingRecipe {
    public static final MapCodec<PotionToOilBrewingRecipe> MAP_CODEC = MapCodec.unit(PotionToOilBrewingRecipe::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, PotionToOilBrewingRecipe> STREAM_CODEC = StreamCodec.of((buf, recipe) -> {}, buf -> new PotionToOilBrewingRecipe());

    public PotionToOilBrewingRecipe() {
        super(PotionIngredient.of(Items.POTION), PotionIngredient.of(Items.SLIME_BALL), new ItemStackTemplate(ModItems.WEAPON_OIL.get()));
    }

    @Override
    public boolean matches(@NotNull BrewingInput brewingInput, @NotNull Level level) {
        return this.matches(brewingInput);
    }

    @Override
    public boolean matches(@NotNull BrewingInput brewingInput) {
        return !this.getOutput(brewingInput.input(), brewingInput.reagent()).isEmpty();
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull BrewingInput input) {
        return this.getOutput(input.input(), input.reagent());
    }

    @Override
    public @NotNull RecipeSerializer<BrewingRecipe> getSerializer() {
        return ModRecipeSerializers.POTION_TO_OIL_BREWING.get();
    }

    public boolean isInput(ItemStack input) {
        Potion inputPotion = input.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
                .potion().map(Holder::value).orElse(null);
        return inputPotion != null && !Config.INSTANCE.disableOilRecipes.get() && input.is(Items.POTION) && OilHelper.isValidPotion(inputPotion);
    }

    public boolean isIngredient(@NotNull ItemStack ingredient) {
        return !Config.INSTANCE.disableOilRecipes.get() && ingredient.is(Items.SLIME_BALL);
    }

    public @NotNull ItemStack getOutput(@NotNull ItemStack input, @NotNull ItemStack ingredient) {
        if (this.isInput(input) && this.isIngredient(ingredient)) {
            Potion inputPotion = input.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
                    .potion().map(Holder::value).orElse(null);
            if (inputPotion != null)
                return OilHelper.makePotionOilStack(inputPotion);
        }

        return ItemStack.EMPTY;
    }
}
