package dragonarsenal;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What the clothes of an archer do, for whoever wears them: players and people alike. */
@EventBusSubscriber(modid = DragonArsenal.ID)
public final class Bows {
    /** with the four of them: one of so many arrows comes back, and the share of the pace that is kept with a drawn string */
    public static final int SPARED = 5;
    public static final float STRIDE = 0.6F;
    private static final String SEEN = DragonArsenal.ID + ":seen";
    private static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, DragonArsenal.ID);
    public static final DeferredHolder<Attribute, Attribute> POWER = one("arrow_damage"), DRAW = one("draw_speed");

    private Bows() {
    }

    private static DeferredHolder<Attribute, Attribute> one(String name) {
        return ATTRIBUTES.register(name, () -> new RangedAttribute("attribute.name." + DragonArsenal.ID + "." + name, 1, 0, 16).setSyncable(true));
    }

    static void register(IEventBus bus) {
        ATTRIBUTES.register(bus);
        bus.addListener(EntityAttributeModificationEvent.class, event -> event.getTypes().forEach(type -> {
            event.add(type, POWER);
            event.add(type, DRAW);
        }));
    }

    /** @return how many pieces of an archer somebody wears */
    public static int worn(LivingEntity who) {
        int n = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) if (who.getItemBySlot(slot).getItem() instanceof ArcherItem) n++;
        return n;
    }

    public static boolean whole(LivingEntity who) {
        return worn(who) == 4;
    }

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow) || !(event.getSource().getEntity() instanceof LivingEntity archer) || archer.getAttribute(POWER) == null) return;
        event.setAmount((float) (event.getAmount() * archer.getAttributeValue(POWER)));
    }

    /** Drawing faster is skipping some of the ticks that it takes; client and server do the same. */
    @SubscribeEvent
    public static void onDraw(LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof Player player) || !(event.getItem().getItem() instanceof ProjectileWeaponItem) || event.getDuration() < 2) return;
        double more = player.getAttributeValue(DRAW) - 1;
        // an extra tick now and then, spread evenly
        int extra = more <= 0 ? 0 : (int) ((long) (player.tickCount * more) - (long) ((player.tickCount - 1) * more));
        if (extra > 0) event.setDuration(Math.max(1, event.getDuration() - extra));
    }

    /** An arrow that comes back is in the quiver again, and not where it hit. */
    @SubscribeEvent
    public static void onShot(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || event.getLevel().isClientSide() || !(event.getEntity() instanceof AbstractArrow arrow) || !(arrow.getOwner() instanceof ServerPlayer player) || !arrow.addTag(SEEN)) return;
        if (arrow.pickup != AbstractArrow.Pickup.ALLOWED || player.isCreative() || !whole(player) || player.getRandom().nextInt(SPARED) != 0) return;
        ItemStack back = arrow.getPickupItemStackOrigin().copyWithCount(1);
        if (back.isEmpty()) return;
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        // not now: the bow is still taking the arrow out of where it was
        player.level().getServer().schedule(new net.minecraft.server.TickTask(player.level().getServer().getTickCount() + 1, () -> player.getInventory().placeItemBackInInventory(back, Prediction.SERVER_ONLY)));
    }
}
