package dragonmotion.combat;

import dragonmotion.DragonMotion;
import dragonmotion.anim.WeaponKind;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** What is held with both hands leaves none for anything else, whatever mod it is from: the rule is the same one that the body is drawn by. */
@EventBusSubscriber(modid = DragonMotion.ID)
public final class TwoHands {
    private TwoHands() {
    }

    /** Whether the other hand is on the shaft too. */
    public static boolean busy(Player player) {
        return Kinds.of(player.getMainHandItem()).twoHanded();
    }

    private static boolean blocked(PlayerInteractEvent event) {
        if (event.getHand() != InteractionHand.OFF_HAND || !busy(event.getEntity())) return false;
        // oil is for the weapon itself
        return !BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).getPath().equals("weapon_oil");
    }

    private static void tell(Player player, ItemStack off) {
        if (player instanceof ServerPlayer server && Kinds.of(off) == WeaponKind.SHIELD)
            server.sendOverlayMessage(Component.translatable("gui.dragon_motion.two_hands", player.getMainHandItem().getHoverName()).withColor(0xE8C878));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!blocked(event)) return;
        tell(event.getEntity(), event.getItemStack());
        event.setCancellationResult(InteractionResult.PASS);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!blocked(event)) return;
        event.setCancellationResult(InteractionResult.PASS);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntity(PlayerInteractEvent.EntityInteract event) {
        if (!blocked(event)) return;
        event.setCancellationResult(InteractionResult.PASS);
        event.setCanceled(true);
    }

    /** The weapon was taken while the shield was up. */
    @SubscribeEvent
    public static void onUsing(LivingEntityUseItemEvent.Tick event) {
        if (event.getEntity() instanceof Player player && player.getUsedItemHand() == InteractionHand.OFF_HAND && busy(player)) event.setCanceled(true);
    }
}
