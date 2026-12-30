package org.xiyu.spartanweaponryunofficial.item.crafting;

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PotionIngredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.xiyu.spartanweaponryunofficial.api.OilEffects;
import org.xiyu.spartanweaponryunofficial.api.oil.OilEffect;
import org.xiyu.spartanweaponryunofficial.init.ModItems;
import org.xiyu.spartanweaponryunofficial.init.ModRecipeSerializers;
import org.xiyu.spartanweaponryunofficial.util.OilHelper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 26.4: brewing is recipe based (RecipeType.BREWING) and NeoForge's IBrewingRecipe is gone. This is a special brewing recipe
 * (loaded from data/spartan_weaponry_unofficial/recipe/oil_brewing.json) whose matching and output still come from the
 * dynamic, config dependent list of oil mixes.
 */
public class OilBrewingRecipe extends BrewingRecipe {
    public static final MapCodec<OilBrewingRecipe> MAP_CODEC = MapCodec.unit(OilBrewingRecipe::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, OilBrewingRecipe> STREAM_CODEC = StreamCodec.of((buf, recipe) -> {}, buf -> new OilBrewingRecipe());

    private static final List<OilMix> VALID_MIXES = new ArrayList<>();

    /**
     * Reagents of the built-in oil mixes. The brewing stand only accepts items of the recipes' reagent ingredients, which are
     * collected when recipes load (before the oil mixes are (re)loaded on tag update), so they are always included.
     */
    private static final List<Item> DEFAULT_REAGENTS = List.of(Items.GLISTERING_MELON_SLICE, Items.GOLDEN_APPLE, Items.MAGMA_CREAM, Items.FIRE_CHARGE,
            Items.PACKED_ICE, Items.BLUE_ICE, Items.FERMENTED_SPIDER_EYE, Items.GLOWSTONE_DUST, Items.SPONGE, Items.PRISMARINE_CRYSTALS,
            Items.GLOW_INK_SAC, Items.WITHER_ROSE, Items.WITHER_SKELETON_SKULL, Items.BONE);

    public OilBrewingRecipe() {
        super(PotionIngredient.of(ModItems.WEAPON_OIL.get()), PotionIngredient.of(Items.GLISTERING_MELON_SLICE), new ItemStackTemplate(ModItems.WEAPON_OIL.get()));
    }

    @Override
    public @NotNull PotionIngredient getReagent() {
        Set<Holder<Item>> items = new LinkedHashSet<>();
        DEFAULT_REAGENTS.forEach(item -> items.add(item.builtInRegistryHolder()));
        for (OilMix mix : VALID_MIXES)
            mix.brewingIngredient.items().forEach(items::add);
        return new PotionIngredient(Ingredient.of(items.stream().map(Holder::value)), Optional.empty());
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
        return ModRecipeSerializers.OIL_BREWING.get();
    }

    public boolean isInput(ItemStack input) {
        return input.is(ModItems.WEAPON_OIL.get());
    }

    public boolean isIngredient(@NotNull ItemStack ingredient) {
        for (OilMix mix : VALID_MIXES) {
            if (mix.brewingIngredient.test(ingredient))
                return true;
        }
        return false;
    }

    public @NotNull ItemStack getOutput(@NotNull ItemStack input, @NotNull ItemStack ingredient) {
        if (this.isInput(input) && this.isIngredient(ingredient)) {
            OilEffect effect = OilHelper.getOilFromStack(input);
            for (OilMix mix : VALID_MIXES) {
                if (mix.from == effect && mix.brewingIngredient.test(ingredient))
                    return OilHelper.makeOilStack(mix.to);
            }
        }

        return ItemStack.EMPTY;
    }

    public static int getBrewingSteps(OilEffect effect) {
        OilEffect currentEffect = effect;    // The effect to check
        int steps = 0;
        do {
            int currentSteps = steps;
            for (OilMix mix : VALID_MIXES) {
                if (currentEffect == mix.to) {
                    steps++;
                    currentEffect = mix.from;
                    break;
                }
            }
            // A little contingency plan in case that an oil recipe isn't derived from the base oil recipe or has no recipe. This will display as 'Steps: ???' in JEI
            if (currentSteps == steps)
                return Integer.MAX_VALUE;
        } while (currentEffect != OilEffects.NONE.get());
        return steps;
    }

    public static void clearMixes() {
        VALID_MIXES.clear();
    }

    public static void addBaseOilMix(Ingredient ingredientIn, OilEffect oilEffectOut) {
        VALID_MIXES.add(new OilMix(OilEffects.NONE.get(), ingredientIn, oilEffectOut));
    }

    public static void addOilMix(OilEffect oilEffectIn, Ingredient ingredientIn, OilEffect oilEffectOut) {
        VALID_MIXES.add(new OilMix(oilEffectIn, ingredientIn, oilEffectOut));
    }

    public static List<OilMix> getValidMixes() {
        return ImmutableList.copyOf(VALID_MIXES);
    }

    public static class OilMix {
        public final OilEffect from, to;
        public final Ingredient brewingIngredient;

        public OilMix(OilEffect oilEffectIn, Ingredient ingredientIn, OilEffect oilEffectOut) {
            this.from = oilEffectIn;
            this.brewingIngredient = ingredientIn;
            this.to = oilEffectOut;
        }
    }
}
