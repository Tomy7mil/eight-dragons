package org.xiyu.spartanweaponryunofficial.event;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.xiyu.spartanweaponryunofficial.init.ModItems;
import org.xiyu.spartanweaponryunofficial.ModSpartanWeaponry;
import org.xiyu.spartanweaponryunofficial.api.trait.TwoHandedWeaponTrait;

/** While a two-handed weapon is wielded the other hand is busy holding it, so whatever is in the off hand cannot be used. */
@EventBusSubscriber(modid = ModSpartanWeaponry.ID)
public final class TwoHandedEvents {
    private TwoHandedEvents() {
    }

    /** The off hand is unusable with a two-handed weapon in the main hand; a two-handed weapon cannot be used from the off hand. */
    public static boolean isOffHandBlocked(LivingEntity entity) {
        return TwoHandedWeaponTrait.isTwoHanded(entity.getMainHandItem()) || TwoHandedWeaponTrait.isTwoHanded(entity.getOffhandItem());
    }

    private static boolean blocked(Player player, InteractionHand hand) {
        return hand == InteractionHand.OFF_HAND && isOffHandBlocked(player);
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        // weapon oil is applied to the weapon in the other hand
        if (blocked(event.getEntity(), event.getHand()) && !event.getItemStack().is(ModItems.WEAPON_OIL.get())) {
            event.setCancellationResult(InteractionResult.PASS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        if (blocked(event.getEntity(), event.getHand())) {
            event.setCancellationResult(InteractionResult.PASS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseOnEntity(PlayerInteractEvent.EntityInteract event) {
        if (blocked(event.getEntity(), event.getHand())) {
            event.setCancellationResult(InteractionResult.PASS);
            event.setCanceled(true);
        }
    }

    /** Covers swapping to a two-handed weapon while already raising a shield or eating with the off hand. */
    @SubscribeEvent
    public static void onUsing(LivingEntityUseItemEvent.Tick event) {
        if (event.getEntity() instanceof Player player && player.getUsedItemHand() == InteractionHand.OFF_HAND && isOffHandBlocked(player))
            event.setCanceled(true);
    }
}
