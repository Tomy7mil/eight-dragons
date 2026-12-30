package org.xiyu.spartanweaponryunofficial.init;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.xiyu.spartanweaponryunofficial.ModSpartanWeaponry;
import org.xiyu.spartanweaponryunofficial.api.crafting.condition.TypeDisabledCondition;
import org.xiyu.spartanweaponryunofficial.item.crafting.*;

public class ModRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> REGISTRY = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ModSpartanWeaponry.ID);
    public static final DeferredRegister<MapCodec<? extends ICondition>> CONDITION_SERIALIZERS = DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, ModSpartanWeaponry.ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<TippedProjectileBaseRecipe>> TIPPED_PROJECTILE_BASE = REGISTRY.register("tipped_projectile", () -> new RecipeSerializer<>(TippedProjectileBaseRecipe.CODEC, TippedProjectileBaseRecipe.STREAM_CODEC));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<QuiverUpgradeRecipe>> QUIVER_UPGRADE_SMITHING = REGISTRY.register("quiver_upgrade_smithing", () -> new RecipeSerializer<>(QuiverUpgradeRecipe.CODEC, QuiverUpgradeRecipe.STREAM_CODEC));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ApplyOilRecipe>> APPLY_OIL = REGISTRY.register("apply_oil", () -> new RecipeSerializer<>(ApplyOilRecipe.CODEC, ApplyOilRecipe.STREAM_CODEC));

    // 26.4: brewing is recipe based; oils are brewed by these two special brewing recipes
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BrewingRecipe>> OIL_BREWING = REGISTRY.register("oil_brewing", () -> brewingSerializer(OilBrewingRecipe.MAP_CODEC, OilBrewingRecipe.STREAM_CODEC));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BrewingRecipe>> POTION_TO_OIL_BREWING = REGISTRY.register("potion_to_oil_brewing", () -> brewingSerializer(PotionToOilBrewingRecipe.MAP_CODEC, PotionToOilBrewingRecipe.STREAM_CODEC));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<TagSmeltingRecipe>> TAGGED_SMELTING = REGISTRY.register("tag_smelting", () -> TagCookingRecipeSerializer.create(TagSmeltingRecipe::new, 200));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<TagBlastingRecipe>> TAGGED_BLASTING = REGISTRY.register("tag_blasting", () -> TagCookingRecipeSerializer.create(TagBlastingRecipe::new, 100));
    public static final DeferredHolder<MapCodec<? extends ICondition>, MapCodec<TypeDisabledCondition>> TYPE_DISABLED_CONDITION = CONDITION_SERIALIZERS.register("type_disabled", () -> TypeDisabledCondition.CODEC);

    @SuppressWarnings("unchecked")
    private static <T extends BrewingRecipe> RecipeSerializer<BrewingRecipe> brewingSerializer(MapCodec<T> codec, StreamCodec<RegistryFriendlyByteBuf, T> streamCodec) {
        // getSerializer() of BrewingRecipe subclasses must return RecipeSerializer<BrewingRecipe>; the codecs only ever see their own type
        return (RecipeSerializer<BrewingRecipe>) (RecipeSerializer<?>) new RecipeSerializer<>(codec, streamCodec);
    }
}
