package com.iafenvoy.iceandfire.element;

import com.iafenvoy.iceandfire.IceAndFire;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;

/** Applies the wheel of elements to all damage and explains it on the weapons. */
@EventBusSubscriber(modid = IceAndFire.MOD_ID)
public final class ElementEvents {
    private ElementEvents() {
    }

    private static float factor(LivingEntity target, DamageSource source) {
        DragonElement defender = DragonElement.of(target);
        if (defender == null) return 1.0F;
        DragonElement attacker = DragonElement.of(source);
        return attacker == null ? 1.0F : attacker.against(defender);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        float factor = factor(event.getEntity(), event.getSource());
        if (factor != 1.0F) event.setAmount(event.getAmount() * factor);
    }

    /** Sparks when the attack is strong, smoke when it is weak. */
    @SubscribeEvent
    public static void afterDamage(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (event.getInflictedDamage() <= 0 || !(target.level() instanceof ServerLevel level)) return;
        float factor = factor(target, event.getSource());
        if (factor == 1.0F) return;
        double width = target.getBbWidth() * 0.4;
        boolean strong = factor > 1;
        level.sendParticles(strong ? ParticleTypes.ENCHANTED_HIT : ParticleTypes.SMOKE, target.getX(), target.getY(0.6), target.getZ(),
                strong ? 14 : 8, width, target.getBbHeight() * 0.25, width, strong ? 0.4 : 0.02);
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        DragonElement element = DragonElement.of(event.getItemStack());
        if (element == null) return;
        MutableComponent line = element.displayName();
        List<DragonElement> strengths = element.strengths(), weaknesses = element.weaknesses();
        if (!strengths.isEmpty()) line.append(Component.literal("  ▲ ").withStyle(ChatFormatting.GREEN)).append(join(strengths));
        if (!weaknesses.isEmpty()) line.append(Component.literal("  ▼ ").withStyle(ChatFormatting.DARK_GRAY)).append(join(weaknesses));
        if (element.neutral()) line.append(Component.literal("  ◆ ").withStyle(ChatFormatting.LIGHT_PURPLE)).append(Component.translatable("element.iceandfire.neutral").withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(Math.min(1, event.getToolTip().size()), line);
    }

    public static MutableComponent join(List<DragonElement> elements) {
        MutableComponent text = Component.empty();
        for (int i = 0; i < elements.size(); i++) {
            if (i > 0) text.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            text.append(elements.get(i).displayName());
        }
        return text;
    }
}
