package dragonmotion.combat;

import dragonmotion.DragonMotion;
import dragonmotion.Settings;
import dragonmotion.mixin.ChargeAccessor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Rules of fighting with a weapon in each hand. The weapon of the other hand takes the place of the main one for the time of its attack,
 * so its damage, wear, traits, enchantments and effects are the real ones, with no copy of the rules of the game or of other mods.
 * Whose turn it is only the client of the player knows: see {@link dragonmotion.client.Combat}.
 */
@EventBusSubscriber(modid = DragonMotion.ID)
public final class Dual {
    private static final Identifier RHYTHM = DragonMotion.id("dual_rhythm"), BALANCE = DragonMotion.id("dual_balance");
    /** The rest after a strike with both weapons is so much longer. */
    public static final float BOTH = 1.5F;
    /** A strike that left with its full strength may arrive a little sooner after the last one than it left: the net is not even. */
    private static final float FULL = 0.7F;
    private static final int NOBODY = Integer.MIN_VALUE;
    private static final Map<UUID, Turn> TURNS = new HashMap<>();
    /** Who strikes with the other hand at this moment, on the server and on the client: both may run in one game. */
    private static final Player[] STRIKING = new Player[2];

    /** What the server knows of the last strikes of a player. */
    private static final class Turn {
        /** the strike that began last: with the other hand or with both, its strength, and when */
        boolean off, both;
        float charge;
        int at;
        /** the second blow of a strike with both hands is still to come */
        boolean second;
        /** strikes since the last one with both */
        int single;
        /** who was hit last, and by which hand */
        int target = NOBODY;
        boolean by;
    }

    private Dual() {
    }

    private static double speed(ItemStack stack) {
        double[] sum = {0};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_SPEED) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) sum[0] += modifier.amount();
        });
        return sum[0];
    }

    private static void set(AttributeInstance attribute, Identifier id, double amount, AttributeModifier.Operation operation) {
        AttributeModifier now = attribute.getModifier(id);
        if (amount == 0) attribute.removeModifier(id);
        else if (now == null || now.amount() != amount) attribute.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
    }

    /** Both hands together strike more often, and the pause after a strike is the one of the weapon that made it. The client knows it at once and does not wait for the server. */
    public static void rhythm(Player player, boolean off, boolean both) {
        AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (speed == null) return;
        boolean dual = Kinds.dual(player);
        double other = dual && (off || both) ? speed(player.getOffhandItem()) - speed(player.getMainHandItem()) : 0;
        set(speed, RHYTHM, dual ? (1 + Settings.DUAL_SPEED.get()) / (both ? BOTH : 1) - 1 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(speed, BALANCE, both ? Math.min(other, 0) : other, AttributeModifier.Operation.ADD_VALUE);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Turn turn = TURNS.get(player.getUUID());
        rhythm(player, turn != null && turn.off, turn != null && turn.both);
    }

    @SubscribeEvent
    public static void onTags(net.neoforged.neoforge.event.TagsUpdatedEvent event) {
        Kinds.forget();
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        TURNS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        TURNS.clear();
    }

    private static void charge(Player player, float strength) {
        ((ChargeAccessor) player).dragonMotion$charge(Mth.ceil(strength * player.getCurrentItemAttackStrengthDelay()));
    }

    /** A player begins a strike with two weapons: the blows themselves come right after. */
    static void begin(ServerPlayer player, int step, boolean off) {
        if (player.isSpectator() || !Kinds.dual(player)) return;
        Turn turn = TURNS.computeIfAbsent(player.getUUID(), _ -> new Turn());
        float strength = player.getAttackStrengthScale(0.5F);
        turn.charge = strength >= FULL ? 1 : strength;
        turn.both = !off && dragonmotion.anim.WeaponKind.both(step) && turn.single >= 2;
        turn.second = turn.both;
        turn.single = turn.both ? 0 : turn.single + 1;
        turn.off = off;
        turn.at = player.tickCount;
        rhythm(player, turn.off, turn.both);
        charge(player, turn.charge);
    }

    /** The blow of the other hand, with the same checks as for any other attack of a player. */
    static void attack(ServerPlayer player, int id) {
        if (!player.connection.hasClientLoaded() || player.isSpectator() || player.isUsingItem() || !Kinds.dual(player)) return;
        player.resetLastActionTime();
        Turn turn = TURNS.get(player.getUUID());
        Entity target = id < 0 ? null : player.level().getEntityOrPart(id);
        ItemStack off = player.getOffhandItem();
        // the second blow of a strike has the strength of the first
        int since = turn != null && turn.second ? player.tickCount - turn.at : -1;
        boolean second = since >= 0 && since < 16;
        if (second) charge(player, turn.charge);
        if (turn != null) turn.second = false;
        boolean can = target != null && target != player && !(target instanceof ItemEntity) && !(target instanceof ExperienceOrb) && !(target instanceof AbstractArrow arrow && !arrow.isAttackable())
                && player.level().getWorldBorder().isWithinBounds(target.blockPosition()) && off.isItemEnabled(player.level().enabledFeatures()) && !off.has(DataComponents.PIERCING_WEAPON)
                && player.isWithinAttackRange(off, target.getBoundingBox(), 3) && !player.cannotAttackWithItem(off, 5);
        if (can) strike(player, target);
        player.resetAttackStrengthTicker();
        if (second) since(player, since);
    }

    /** The rest is counted from the first blow of a strike. */
    public static void since(Player player, int ticks) {
        ((ChargeAccessor) player).dragonMotion$charge(ticks);
    }

    /** Hits with the weapon of the other hand. On the client it is only felt, as any attack there. */
    public static void strike(Player player, Entity target) {
        int side = player.level().isClientSide() ? 1 : 0;
        if (STRIKING[side] != null) return;
        ItemStack main = player.getMainHandItem(), off = player.getOffhandItem(), whole = off.copy();
        STRIKING[side] = player;
        swap(player, main, off);
        player.getInventory().setItem(Inventory.SLOT_OFFHAND, main);
        try {
            player.attack(target);
        } finally {
            STRIKING[side] = null;
            // a weapon may break in the attack, and the player may even die and drop everything: only what is still there goes back
            ItemStack used = player.getMainHandItem(), kept = player.getOffhandItem();
            swap(player, whole, kept);
            player.getInventory().setItem(Inventory.SLOT_OFFHAND, used);
        }
    }

    /** Whether what is in the main hand now is the weapon of the other one. */
    public static boolean lent(LivingEntity entity) {
        return STRIKING[entity.level().isClientSide() ? 1 : 0] == entity;
    }

    /** Puts a weapon in the main hand without the sounds and packets of changing it. The speed stays: the pause belongs to the last strike. */
    private static void swap(Player player, ItemStack old, ItemStack now) {
        old.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null && !attribute.is(Attributes.ATTACK_SPEED)) instance.removeModifier(modifier.id());
        });
        player.getInventory().setSelectedItem(now);
        now.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null && !attribute.is(Attributes.ATTACK_SPEED)) instance.addOrUpdateTransientModifier(modifier);
        });
    }

    /** The two hands strike faster than a hurt creature can be hurt again: what the other hand adds always counts, unless it was only a tap. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean off = STRIKING[0] == player;
        if (!off && !Kinds.dual(player)) return;
        Turn turn = TURNS.computeIfAbsent(player.getUUID(), _ -> new Turn());
        int id = event.getTarget().getId();
        if (turn.target == id && turn.by != off && event.getTarget() instanceof LivingEntity target && player.getAttackStrengthScale(0.5F) > 0.6F) target.damageCooldownTime = Math.min(target.damageCooldownTime, 10);
        turn.target = id;
        turn.by = off;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (STRIKING[0] != null && event.getSource().getEntity() == STRIKING[0] && event.getSource().isDirect()) event.setAmount((float) (event.getAmount() * Settings.OFF_DAMAGE.get()));
    }
}
