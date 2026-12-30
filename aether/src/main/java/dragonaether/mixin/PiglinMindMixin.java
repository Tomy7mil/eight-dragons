package dragonaether.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dragonaether.DragonAether;
import dragonaether.mob.Cowling;
import dragonaether.mob.Kin;
import dragonaether.mob.Silver;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import com.iafenvoy.iceandfire.registry.IafItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** A cowling has the mind of a piglin. While one of them thinks, silver is what gold is to the others: what they love, what they trade for, and what they respect on somebody. */
@Mixin(PiglinAi.class)
public abstract class PiglinMindMixin {
    @Unique
    private static final ResourceKey<LootTable> DRAGON_AETHER$BARTER = ResourceKey.create(Registries.LOOT_TABLE, DragonAether.id("gameplay/cowling_bartering"));

    @Inject(method = "isLovedItem", at = @At("HEAD"), cancellable = true)
    private static void dragonAether$loves(ItemStack stack, CallbackInfoReturnable<Boolean> back) {
        if (Kin.now()) back.setReturnValue(stack.is(Silver.LOVED));
    }

    @Inject(method = "isBarterCurrency", at = @At("HEAD"), cancellable = true)
    private static void dragonAether$trades(ItemStack stack, CallbackInfoReturnable<Boolean> back) {
        if (Kin.now()) back.setReturnValue(stack.is(Silver.CURRENCY));
    }

    @Inject(method = "isWearingSafeArmor", at = @At("HEAD"), cancellable = true)
    private static void dragonAether$respects(LivingEntity who, CallbackInfoReturnable<Boolean> back) {
        if (Kin.now()) back.setReturnValue(Silver.worn(who));
    }

    @Inject(method = "isFood", at = @At("HEAD"), cancellable = true)
    private static void dragonAether$eats(ItemStack stack, CallbackInfoReturnable<Boolean> back) {
        if (Kin.now()) back.setReturnValue(stack.is(Silver.FOOD));
    }

    /** They take a heap of silver nuggets as a whole, and leave gold ones alone. */
    @WrapOperation(method = {"pickUpItem", "wantsToPickup"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private static boolean dragonAether$small(ItemStack stack, Object what, Operation<Boolean> same) {
        return same.call(stack, Kin.now() && what == Items.GOLD_NUGGET ? IafItems.SILVER_NUGGET.get() : what);
    }

    @WrapOperation(method = "wantsToPickup", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean dragonAether$leaves(ItemStack stack, TagKey<Item> what, Operation<Boolean> same) {
        return same.call(stack, Kin.now() && what == ItemTags.PIGLIN_REPELLENTS ? Silver.WARM : what);
    }

    @ModifyArg(method = "getBarterResponseItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/ReloadableServerRegistries$Holder;getLootTable(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/world/level/storage/loot/LootTable;"))
    private static ResourceKey<LootTable> dragonAether$gives(ResourceKey<LootTable> gold, @Local(argsOnly = true) Piglin who) {
        return who instanceof Cowling ? DRAGON_AETHER$BARTER : gold;
    }

    @Inject(method = "getBarterResponseItems", at = @At("RETURN"))
    private static void dragonAether$traded(Piglin who, CallbackInfoReturnable<List<ItemStack>> back) {
        if (who instanceof Cowling cowling) cowling.traded();
    }

    /** An aurochs is a hoglin to them, and their dead are dead piglins. */
    @WrapOperation(method = {"wantsToDance", "wasHurtBy", "wantsToStopFleeing", "setAngerTarget"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;is(Ljava/lang/Object;)Z"))
    private static boolean dragonAether$kin(LivingEntity who, Object kind, Operation<Boolean> same) {
        return same.call(who, kind) || Kin.stands(who, kind);
    }

    @WrapOperation(method = "isZombified", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;is(Ljava/lang/Object;)Z"))
    private static boolean dragonAether$dead(Entity who, Object kind, Operation<Boolean> same) {
        return same.call(who, kind) || Kin.stands(who, kind);
    }

    /** Those of the Aether do not care about gold that is taken; for silver see {@link Silver#taken}. */
    @ModifyExpressionValue(method = "angerNearbyPiglins", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private static List<Piglin> dragonAether$only(List<Piglin> all, ServerLevel level, Player player, boolean seen) {
        return all.stream().filter(p -> !(p instanceof Cowling)).toList();
    }
}
