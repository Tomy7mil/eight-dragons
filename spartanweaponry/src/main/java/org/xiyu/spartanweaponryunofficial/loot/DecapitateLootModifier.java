package org.xiyu.spartanweaponryunofficial.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.storage.loot.predicates.AllOfCondition;
import java.util.Optional;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;
import org.xiyu.spartanweaponryunofficial.api.IWeaponTraitContainer;
import org.xiyu.spartanweaponryunofficial.api.WeaponTraits;
import org.xiyu.spartanweaponryunofficial.util.ItemStackDataHelper;

public class DecapitateLootModifier extends LootModifier {
    public static final MapCodec<DecapitateLootModifier> DECAPITATE_CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance).and(
            instance.group(BuiltInRegistries.ITEM.byNameCodec().fieldOf("skull").forGetter(modifier -> modifier.skull)).t1()
    ).apply(instance, DecapitateLootModifier::new));

    private final Item skull;

    public DecapitateLootModifier(LootItemCondition[] conditionsIn, Item skullItem) {
        this(combineConditions(conditionsIn), IGlobalLootModifier.DEFAULT_PRIORITY, skullItem);
    }

    public DecapitateLootModifier(LootItemCondition[] conditionsIn, int priority, Item skullItem) {
        this(combineConditions(conditionsIn), priority, skullItem);
    }

    public DecapitateLootModifier(Optional<Holder<LootItemCondition>> conditionIn, int priority, Item skullItem) {
        super(conditionIn, priority);
        this.skull = skullItem;
    }

    /**
     * Loot modifiers now take a single (optional) condition; several conditions are combined with "all of".
     */
    public static Optional<Holder<LootItemCondition>> combineConditions(LootItemCondition... conditions) {
        if (conditions == null || conditions.length == 0)
            return Optional.empty();
        if (conditions.length == 1)
            return Optional.of(Holder.direct(conditions[0]));
        return Optional.of(Holder.direct(AllOfCondition.allOf(HolderSet.direct(Holder::direct, conditions))));
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(@NotNull ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        Entity killer = context.getOptional(LootContextParams.ATTACKING_ENTITY);
        if (killer == null)
            return generatedLoot;
        if (killer instanceof LivingEntity living) {
            ItemStack weapon = living.getMainHandItem();
//			ItemStack weapon = context.get(LootContextParams.TOOL);

            // TODO: See if there is a way that this weapon (above) can be retrieved in a dual-wielding friendly way.
            if (context.getRandom().nextDouble() < WeaponTraits.DECAPITATE.get().getMagnitude() / 100.0f && weapon.getItem() instanceof IWeaponTraitContainer<?> container) {

                if (container.hasWeaponTraitWithType(WeaponTraits.TYPE_DECAPITATE)) {
                    ItemStack skullStack = new ItemStack(this.skull);
                    Entity thisEntity = context.getOptional(LootContextParams.THIS_ENTITY);
                    if (thisEntity instanceof Player player) {
                        // Add the player NBT data to the skull ItemStack
                        ItemStackDataHelper.updateTag(skullStack, tag -> tag.putString("SkullOwner", player.getName().getString()));
                    }
                    generatedLoot.add(skullStack);
                }
            }
        }
        return generatedLoot;
    }

/*	public static class Serializer extends GlobalLootModifierSerializer<DecapitateLootModifier>
	{
		
		@Override
		public DecapitateLootModifier read(Identifier location, JsonObject object,
				LootItemCondition[] lootConditions) 
		{
			Item skullItem = ForgeRegistries.ITEMS.getValue(Identifier.tryBuild(GsonHelper.getAsString(object, "skull")));
			return new DecapitateLootModifier(lootConditions, skullItem);
		}

		@Override
		public JsonObject write(DecapitateLootModifier instance)
		{
			JsonObject result = this.makeConditions(instance.conditions);
			result.addProperty("skull", ForgeRegistries.ITEMS.getKey(instance.skull).toString());
			return result;
		}
		
	}*/

    @Override
    public @NotNull MapCodec<? extends IGlobalLootModifier> codec() {
        return DECAPITATE_CODEC;
    }
}
