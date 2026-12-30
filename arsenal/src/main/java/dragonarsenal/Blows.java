package dragonarsenal;

import com.iafenvoy.iceandfire.element.DragonElement;
import dragongrimoires.ModContent;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What happens in a fight with these things: the rhythm of light clothes, the parry of a buckler, the mana of a ward, and the shelter of a dragon's skin. */
@EventBusSubscriber(modid = DragonArsenal.ID)
public final class Blows {
    /** every blow that lands makes the next one come faster, for as long as they follow one another */
    public static final double BEAT = 0.03;
    public static final int BEATS = 5, REST = 50;
    public static final double FALL = 0.30;
    /** a buckler raised so many ticks ago at most throws the blow back; what it brings, and for how long */
    public static final int PARRY = 8, SWIFT_TICKS = 50, DAZED = 40;
    public static final double SWIFT = 0.25;
    /** mana for each point that a ward stops */
    public static final float PRICE = 2;
    private static final Identifier RHYTHM = DragonArsenal.id("rhythm"), RIPOSTE = DragonArsenal.id("riposte"), LANDING = DragonArsenal.id("landing");
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static final class Pulse {
        int beats, beatsUntil, swiftUntil;
    }

    private static final Map<UUID, Pulse> PULSES = new HashMap<>();

    private Blows() {
    }

    /** @return how many pieces of light clothes somebody wears */
    public static int light(LivingEntity who) {
        int n = 0;
        for (EquipmentSlot slot : SLOTS) if (who.getItemBySlot(slot).getItem() instanceof LightItem) n++;
        return n;
    }

    private static void modify(LivingEntity who, Holder<Attribute> attribute, Identifier id, double amount) {
        AttributeInstance instance = who.getAttribute(attribute);
        if (instance == null) return;
        if (amount == 0) instance.removeModifier(id);
        else instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        if (!(event.getSource().getDirectEntity() instanceof ServerPlayer player) || event.getSource().getEntity() != player || event.getEntity() == player || event.getInflictedDamage() <= 0 || light(player) < SLOTS.length) return;
        Pulse pulse = PULSES.computeIfAbsent(player.getUUID(), _ -> new Pulse());
        // one blow that hits several counts once
        if (pulse.beatsUntil == player.tickCount + REST) return;
        pulse.beats = Math.min(BEATS, pulse.beats + 1);
        pulse.beatsUntil = player.tickCount + REST;
        modify(player, Attributes.ATTACK_SPEED, RHYTHM, pulse.beats * BEAT);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;
        if (player.tickCount % 10 == 0) modify(player, Attributes.FALL_DAMAGE_MULTIPLIER, LANDING, light(player) == SLOTS.length ? -FALL : 0);
        Pulse pulse = PULSES.get(player.getUUID());
        if (pulse == null) return;
        if (pulse.beats > 0 && (player.tickCount > pulse.beatsUntil || player.tickCount % 10 == 0 && light(player) < SLOTS.length)) {
            pulse.beats = 0;
            modify(player, Attributes.ATTACK_SPEED, RHYTHM, 0);
        }
        if (pulse.swiftUntil > 0 && player.tickCount > pulse.swiftUntil) {
            pulse.swiftUntil = 0;
            modify(player, Attributes.ATTACK_SPEED, RIPOSTE, 0);
        }
        if (pulse.beats == 0 && pulse.swiftUntil == 0) PULSES.remove(player.getUUID());
    }

    /** Whoever comes back from death or from somewhere else starts afresh: the ticks are counted from there. */
    @SubscribeEvent
    public static void onReturn(PlayerEvent.PlayerRespawnEvent event) {
        PULSES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        PULSES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onBlock(LivingShieldBlockEvent event) {
        LivingEntity who = event.getEntity();
        if (!event.getBlocked() || event.getBlockedDamage() <= 0 || !(who.level() instanceof ServerLevel level) || !(who.getUseItem().getItem() instanceof GuardItem item)) return;
        switch (item.guard.kind()) {
            case BUCKLER -> {
                if (who.getTicksUsingItem() > PARRY) return;
                event.setShieldDamage(0);
                level.playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.ITEM_BREAK, who.getSoundSource(), 0.35F, 1.7F);
                level.sendParticles(ParticleTypes.CRIT, who.getX() + who.getLookAngle().x * 0.7, who.getY(0.65), who.getZ() + who.getLookAngle().z * 0.7, 9, 0.2, 0.25, 0.2, 0.25);
                if (event.getDamageSource().getDirectEntity() instanceof LivingEntity foe && foe != who) {
                    foe.knockback(0.6, who.getX() - foe.getX(), who.getZ() - foe.getZ(), who.damageSources().mobAttack(who), event.getBlockedDamage());
                    foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, DAZED, 2), who);
                    foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DAZED, 0), who);
                }
                if (who instanceof ServerPlayer player) {
                    PULSES.computeIfAbsent(player.getUUID(), _ -> new Pulse()).swiftUntil = player.tickCount + SWIFT_TICKS;
                    modify(player, Attributes.ATTACK_SPEED, RIPOSTE, SWIFT);
                }
            }
            case WARD -> {
                if (!(who instanceof ServerPlayer player) || player.isCreative()) return;
                float mana = player.getData(ModContent.MANA), price = event.getBlockedDamage() * PRICE;
                if (mana < price) return;
                player.setData(ModContent.MANA, mana - price);
                event.setShieldDamage(0);
                level.sendParticles(ParticleTypes.ENCHANT, who.getX(), who.getY(0.6), who.getZ(), 10, 0.4, 0.4, 0.4, 0.4);
            }
            default -> {
            }
        }
    }

    /** The skin and the steel of a dragon know the breath that they have grown up with. */
    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        DragonElement attack = DragonElement.of(event.getSource());
        if (attack == null) return;
        float shelter = 0;
        for (ItemStack held : new ItemStack[]{event.getEntity().getMainHandItem(), event.getEntity().getOffhandItem()})
            if (held.getItem() instanceof GuardItem item && item.guard.element() == attack) shelter = Math.max(shelter, item.guard.grade().shelter);
        if (shelter > 0) event.setAmount(event.getAmount() * (1 - shelter));
    }
}
